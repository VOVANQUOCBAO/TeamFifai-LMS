// Kiểm thử nghiệp vụ lưu thông tuần 13 (Người 2): trả + phạt bậc thang, gia hạn, đặt trước,
// giữ 48 giờ, phát sách, thu phạt, job. HTTP thật qua loopback + PostgreSQL thật (TEST_DATABASE_URL).
// Mỗi ca tự tạo dữ liệu riêng với UUID tiền tố ee… và dọn sạch sau khi chạy, không đụng dữ liệu seed.
const assert = require('node:assert/strict');
const { once } = require('node:events');
const { randomBytes } = require('node:crypto');
const { before, after, afterEach, test } = require('node:test');
const jwt = require('jsonwebtoken');
const { demoAccounts } = require('../../../contracts/demo-ids.json');
const policies = require('../../../contracts/policies.json');

assert.ok(process.env.TEST_DATABASE_URL, 'Cần đặt TEST_DATABASE_URL cho PostgreSQL demo đã seed.');
process.env.DATABASE_URL = process.env.TEST_DATABASE_URL;
process.env.DATABASE_SSL = process.env.TEST_DATABASE_SSL ?? 'false';
process.env.JWT_SECRET = randomBytes(32).toString('hex');
process.env.JOB_SECRET = randomBytes(24).toString('hex');
const app = require('../../src/app');
const { pool } = require('../../src/db');
const loans = require('../../src/modules/loans');
const { HOLD_HOURS } = require('../../src/modules/reservations/service');
const { tinhPhat, DEFAULT_TIERS } = require('../../src/modules/fines/tinh-phat');

const api = '/api/v1';
const sign = (sub, vaiTro) => jwt.sign({ vaiTro }, process.env.JWT_SECRET, { subject: sub, expiresIn: '1h' });
const staff = Object.fromEntries(demoAccounts.map(({ vaiTro, userId }) => [vaiTro, sign(userId, vaiTro)]));
const LIBRARIAN_ID = demoAccounts.find((a) => a.vaiTro === 'THU_THU').userId;

// UUID thử nghiệm: ee1 tài khoản, ee2 bạn đọc, ee3 nhan đề, ee5 bản sách, ee6 phiếu, ee7 phạt.
const tid = (kind, n) => `ee${kind}00000-0000-4000-8000-${String(n).padStart(12, '0')}`;
let seq = 0;
const next = () => { seq += 1; return seq; };
// Mốc giờ = (hôm nay theo giờ Việt Nam + day) lúc hm giờ Việt Nam: số ngày quá hạn luôn xác định.
const vn = (day, hm = '10:00') => `((((now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + (${day})) + time '${hm}') AT TIME ZONE 'Asia/Ho_Chi_Minh')`;

let server;
let baseUrl;
before(async () => {
  server = app.listen(0, '127.0.0.1');
  await once(server, 'listening');
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});

async function cleanup() {
  await pool.query(`
    DELETE FROM nhat_ky_thu_vien WHERE ban_doc_id::text LIKE 'ee2%' OR ban_sach_id::text LIKE 'ee5%'
      OR phieu_muon_id IN (SELECT id FROM phieu_muon WHERE ban_sach_id::text LIKE 'ee5%');
    DELETE FROM phat WHERE phieu_muon_id IN (SELECT id FROM phieu_muon WHERE ban_sach_id::text LIKE 'ee5%');
    DELETE FROM dat_truoc WHERE sach_id::text LIKE 'ee3%';
    DELETE FROM phieu_muon WHERE ban_sach_id::text LIKE 'ee5%';
    DELETE FROM ban_sach WHERE id::text LIKE 'ee5%';
    DELETE FROM sach WHERE id::text LIKE 'ee3%';
    DELETE FROM ban_doc WHERE id::text LIKE 'ee2%';
    DELETE FROM nguoi_dung WHERE id::text LIKE 'ee1%';
  `);
}
afterEach(cleanup);
after(async () => {
  try {
    await cleanup();
    if (server) await new Promise((resolve, reject) => server.close((e) => (e ? reject(e) : resolve())));
  } finally {
    await pool.end();
  }
});

async function request(path, { token, body, method = 'GET', headers = {} } = {}) {
  const response = await fetch(baseUrl + path, {
    method,
    headers: {
      ...(token && { Authorization: `Bearer ${token}` }),
      ...(body !== undefined && { 'Content-Type': 'application/json' }),
      ...headers,
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  return { status: response.status, body: text ? JSON.parse(text) : null };
}

async function expectError(promise, status, code) {
  const actual = await promise;
  assert.equal(actual.status, status, JSON.stringify(actual.body));
  assert.equal(actual.body.error.code, code);
  assert.equal(typeof actual.body.error.message, 'string');
  return actual;
}

// ---- Dữ liệu thử ----
async function makeReader({ hanTheDays = 365 } = {}) {
  const n = next();
  const userId = tid(1, n);
  const readerId = tid(2, n);
  await pool.query(`
    INSERT INTO nguoi_dung (id, email, mat_khau_hash, ho_ten, vai_tro, trang_thai)
    VALUES ($1, $2, '$2b$10$abcdefghijklmnopqrstuuS6Zh1wJ4fZcPq6CGx7Q9GJv7Qq3HKy', $3, 'BAN_DOC', 'HOAT_DONG')
  `, [userId, `circ${n}@kiemthu.test`, `Bạn đọc thử ${n}`]);
  await pool.query(`
    INSERT INTO ban_doc (id, nguoi_dung_id, ma_the, ho_ten, lop_khoa, han_the, trang_thai)
    VALUES ($1, $2, $3, $4, 'Lớp thử', (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + $5::int, 'BINH_THUONG')
  `, [readerId, userId, `KT${String(n).padStart(4, '0')}`, `Bạn đọc thử ${n}`, hanTheDays]);
  return { userId, readerId, token: sign(userId, 'BAN_DOC') };
}

async function makeTitle(copies = 1) {
  const n = next();
  const sachId = tid(3, n);
  await pool.query(`
    INSERT INTO sach (id, nhan_de, tac_gia, phan_loai_id)
    VALUES ($1, $2, 'Tác giả thử', '40000000-0000-4000-8000-000000000001')
  `, [sachId, `Nhan đề thử ${n}`]);
  const copyIds = [];
  for (let i = 0; i < copies; i += 1) {
    const m = next();
    copyIds.push(tid(5, m));
    await pool.query(`
      INSERT INTO ban_sach (id, sach_id, ma_ca_biet, vi_tri_ke, tinh_trang, trang_thai)
      VALUES ($1, $2, $3, 'KT-01', 'TOT', 'RANH')
    `, [tid(5, m), sachId, `KT${String(m).padStart(5, '0')}`]);
  }
  return { sachId, copyIds };
}

/** Phiếu đang mượn có hạn trả cách hôm nay `dueDay` ngày (âm = đã quá hạn). */
async function makeLoan(reader, copyId, { dueDay = 7, renewals = 0 } = {}) {
  const id = tid(6, next());
  await pool.query(`
    INSERT INTO phieu_muon (id, ban_doc_id, ban_sach_id, muon_luc, han_tra, so_lan_gia_han, trang_thai)
    VALUES ($1, $2, $3, ${vn(`${dueDay} - 14`, '09:00')}, ${vn(dueDay, '09:00')}, $4, 'DANG_MUON')
  `, [id, reader.readerId, copyId, renewals]);
  await pool.query(`UPDATE ban_sach SET trang_thai = 'DANG_MUON' WHERE id = $1`, [copyId]);
  return id;
}

async function unpaidFine(reader) {
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = tid(6, next());
  await pool.query(`
    INSERT INTO phieu_muon (id, ban_doc_id, ban_sach_id, muon_luc, han_tra, tra_luc, trang_thai)
    VALUES ($1, $2, $3, ${vn(-30)}, ${vn(-16)}, ${vn(-12)}, 'DA_TRA')
  `, [loanId, reader.readerId, copy]);
  const fineId = tid(7, next());
  await pool.query(`INSERT INTO phat (id, phieu_muon_id, so_ngay_qua_han, so_tien) VALUES ($1, $2, 4, 9000)`,
    [fineId, loanId]);
  return fineId;
}

const returnLoan = (id, body = {}) => request(`${api}/phieu-muon/${id}/tra`, {
  method: 'PATCH', token: staff.THU_THU, body,
});
const reserve = (reader, sachId) => request(`${api}/dat-truoc`, {
  method: 'POST', token: reader.token, body: { sachId },
});
const one = async (sql, params) => (await pool.query(sql, params)).rows[0];

// ---- Ca kiểm thử ----

test('policies v1.1.0 khớp hằng số trong code', () => {
  assert.equal(policies.contractVersion, '1.1.0');
  assert.equal(loans.LOAN_DURATION_HOURS, policies.loanDurationHours);
  assert.equal(loans.MAX_RENEWALS, policies.maxRenewals);
  assert.equal(loans.RENEW_EXTRA_DAYS, policies.renewExtraDays);
  assert.equal(HOLD_HOURS, policies.holdHours);
  assert.deepEqual(DEFAULT_TIERS.map((t) => ({ ...t })), policies.fineTiers);
});

test('1 · trả đúng hạn: không phạt, bản về RANH, có nhật ký TRA_SACH', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy, { dueDay: 0 }); // hạn là hôm nay → 0 ngày quá hạn
  const res = await returnLoan(loanId);
  assert.equal(res.status, 200, JSON.stringify(res.body));
  const { phieu, phat, giuCho } = res.body.data;
  assert.equal(phieu.trangThai, 'DA_TRA');
  assert.match(phieu.traLuc, /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/);
  assert.equal(phieu.soNgayQuaHan, 0);
  assert.equal(phieu.tienPhat, 0);
  assert.equal(phat, null);
  assert.equal(giuCho, null);
  const state = await one(`
    SELECT b.trang_thai, (SELECT count(*)::int FROM nhat_ky_thu_vien n WHERE n.phieu_muon_id = $1
      AND n.loai_su_kien = 'TRA_SACH' AND n.nguoi_thuc_hien = $3) AS logs
    FROM ban_sach b WHERE b.id = $2
  `, [loanId, copy, LIBRARIAN_ID]);
  assert.deepEqual(state, { trang_thai: 'RANH', logs: 1 });
});

test('2 · trả quá hạn tính phạt bậc thang lũy tiến theo bảng bieu_phat', async () => {
  const expected = { 1: 2000, 3: 6000, 4: 9000, 10: 27000, 11: 32000, 12: 37000 };
  const reader = await makeReader();
  const { copyIds } = await makeTitle(6);
  for (const [i, [days, amount]] of Object.entries(expected).entries()) {
    const loanId = await makeLoan(reader, copyIds[i], { dueDay: -Number(days) });
    const res = await returnLoan(loanId);
    assert.equal(res.status, 200, JSON.stringify(res.body));
    const { phat, phieu } = res.body.data;
    assert.equal(phat.soNgayQuaHan, Number(days));
    assert.equal(phat.soTien, amount, `${days} ngày`);
    assert.equal(phat.daThu, false);
    assert.equal(phieu.tienPhat, amount);
    assert.equal(phat.chiTiet.reduce((sum, tier) => sum + tier.tien, 0), amount);
    assert.equal(tinhPhat(Number(days)).soTien, amount);
  }
  const rows = await one(`SELECT count(*)::int AS n, sum(so_tien)::int AS total FROM phat f
    JOIN phieu_muon p ON p.id = f.phieu_muon_id WHERE p.ban_doc_id = $1`, [reader.readerId]);
  assert.deepEqual(rows, { n: 6, total: 113000 });
});

test('3 · trả lại phiếu đã trả → 409 PHIEU_DA_TRA; phiếu không tồn tại → 404', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy);
  assert.equal((await returnLoan(loanId)).status, 200);
  await expectError(returnLoan(loanId), 409, 'PHIEU_DA_TRA');
  await expectError(returnLoan(tid(6, 999999)), 404, 'KHONG_TIM_THAY');
});

test('4 · trả khi có người chờ: bản GIU_CHO, lượt DANG_GIU, giữ đúng 48 giờ', async () => {
  const [borrower, waiting] = [await makeReader(), await makeReader()];
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(borrower, copy, { dueDay: -2 });
  const reservation = await reserve(waiting, sachId);
  assert.equal(reservation.status, 201, JSON.stringify(reservation.body));
  assert.equal(reservation.body.data.thuTu, 1);
  assert.equal(reservation.body.data.trangThai, 'DANG_CHO');

  const res = await returnLoan(loanId);
  assert.equal(res.status, 200, JSON.stringify(res.body));
  const { phieu, phat, giuCho } = res.body.data;
  assert.equal(phat.soTien, 6000 - 2000); // 2 ngày × 2.000
  assert.equal(giuCho.datTruocId, reservation.body.data.id);
  assert.equal(giuCho.banDocId, waiting.readerId);
  assert.equal(Date.parse(giuCho.giuDenLuc) - Date.parse(phieu.traLuc), HOLD_HOURS * 3600e3);

  const state = await one(`
    SELECT b.trang_thai AS ban, d.trang_thai AS dat, d.ban_sach_id,
      (SELECT count(*)::int FROM nhat_ky_thu_vien n WHERE n.ban_doc_id = $2
        AND n.loai_su_kien = 'GIU_CHO_DAT_TRUOC') AS logs
    FROM ban_sach b, dat_truoc d WHERE b.id = $1 AND d.id = $3
  `, [copy, waiting.readerId, reservation.body.data.id]);
  assert.deepEqual(state, { ban: 'GIU_CHO', dat: 'DANG_GIU', ban_sach_id: copy, logs: 1 });

  const mine = await request(`${api}/dat-truoc/cua-toi`, { token: waiting.token });
  assert.equal(mine.status, 200);
  assert.equal(mine.body.data[0].trangThai, 'DANG_GIU');
  assert.equal(mine.body.data[0].maCaBiet.startsWith('KT'), true);
  assert.equal(mine.body.data[0].coTheHuy, true);
  // Bản đang giữ cho người đặt không thể cho người khác mượn qua POST /phieu-muon
  // (người vừa trả trễ đang nợ phạt nên dùng một bạn đọc sạch khác).
  const outsider = await makeReader();
  await expectError(request(`${api}/phieu-muon`, {
    method: 'POST', token: staff.THU_THU, body: { banDocId: outsider.readerId, banSachId: copy },
  }), 409, 'BAN_SACH_KHONG_SAN_SANG');
});

test('5 · hai yêu cầu trả cùng một phiếu chạy đồng thời: đúng 1 thành công, 1 dòng phạt', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy, { dueDay: -4 });
  const results = await Promise.all([returnLoan(loanId), returnLoan(loanId)]);
  assert.deepEqual(results.map((r) => r.status).sort(), [200, 409]);
  assert.equal(results.find((r) => r.status === 409).body.error.code, 'PHIEU_DA_TRA');
  const fines = await one('SELECT count(*)::int AS n, max(so_tien) AS amount FROM phat WHERE phieu_muon_id = $1',
    [loanId]);
  assert.deepEqual(fines, { n: 1, amount: 9000 });
});

test('6 · gia hạn hợp lệ: hạn trả +7 ngày, so_lan_gia_han = 1 (bạn đọc tự gia hạn)', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy, { dueDay: 3 });
  const before = await one('SELECT han_tra FROM phieu_muon WHERE id = $1', [loanId]);
  const res = await request(`${api}/phieu-muon/${loanId}/gia-han`, { method: 'PATCH', token: reader.token, body: {} });
  assert.equal(res.status, 200, JSON.stringify(res.body));
  assert.equal(res.body.data.soLanGiaHan, 1);
  assert.equal(Date.parse(res.body.data.hanTra) - before.han_tra.getTime(), policies.renewExtraDays * 86400e3);
  const log = await one(`SELECT count(*)::int AS n FROM nhat_ky_thu_vien WHERE phieu_muon_id = $1
    AND loai_su_kien = 'GIA_HAN'`, [loanId]);
  assert.equal(log.n, 1);
  // Lần hai bị từ chối (biến thể 1 của ca 7).
  await expectError(request(`${api}/phieu-muon/${loanId}/gia-han`, { method: 'PATCH', token: staff.THU_THU, body: {} }),
    409, 'GIA_HAN_KHONG_DUOC');
});

test('7 · gia hạn bị từ chối khi quá hạn, khi có người đặt trước, khi thẻ hết hạn trước hạn mới', async () => {
  const renew = (id) => request(`${api}/phieu-muon/${id}/gia-han`, { method: 'PATCH', token: staff.THU_THU, body: {} });
  const reader = await makeReader();
  const { copyIds: [a] } = await makeTitle(1);
  const overdue = await makeLoan(reader, a, { dueDay: -1 });
  const r1 = await expectError(renew(overdue), 409, 'GIA_HAN_KHONG_DUOC');
  assert.match(r1.body.error.message, /quá hạn/);

  const { sachId, copyIds: [b] } = await makeTitle(1);
  const reserved = await makeLoan(reader, b, { dueDay: 5 });
  assert.equal((await reserve(await makeReader(), sachId)).status, 201);
  const r2 = await expectError(renew(reserved), 409, 'GIA_HAN_KHONG_DUOC');
  assert.match(r2.body.error.message, /đặt trước/);

  const shortCard = await makeReader({ hanTheDays: 6 });
  const { copyIds: [c] } = await makeTitle(1);
  const limited = await makeLoan(shortCard, c, { dueDay: 3 });
  const r3 = await expectError(renew(limited), 409, 'GIA_HAN_KHONG_DUOC');
  assert.match(r3.body.error.message, /Thẻ/);
  const unchanged = await one('SELECT so_lan_gia_han FROM phieu_muon WHERE id = ANY($1::uuid[]) LIMIT 1',
    [[overdue, reserved, limited]]);
  assert.equal(unchanged.so_lan_gia_han, 0);
});

test('8 · hai bạn đọc đặt trước cùng nhan đề hết bản cùng lúc: vị trí 1 và 2, không trùng', async () => {
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  await makeLoan(await makeReader(), copy);
  const [x, y] = [await makeReader(), await makeReader()];
  const results = await Promise.all([reserve(x, sachId), reserve(y, sachId)]);
  assert.deepEqual(results.map((r) => r.status), [201, 201]);
  assert.deepEqual(results.map((r) => r.body.data.thuTu).sort(), [1, 2]);
  const queue = await request(`${api}/dat-truoc?sachId=${sachId}`, { token: staff.THU_THU });
  assert.equal(queue.status, 200);
  assert.deepEqual(queue.body.data.map((r) => r.thuTu), [1, 2]);
  assert.deepEqual(queue.body.meta, { page: 1, pageSize: 20, total: 2 });
  assert.ok(queue.body.data.every((r) => r.trangThai === 'DANG_CHO' && r.maThe && r.hoTen));
});

test('9 · đặt trước khi còn bản rảnh / đặt trùng / thẻ hết hạn → 409 đúng mã', async () => {
  const { sachId: free } = await makeTitle(1);
  const reader = await makeReader();
  await expectError(reserve(reader, free), 409, 'SACH_CON_BAN_RANH');

  const { sachId, copyIds: [copy] } = await makeTitle(1);
  await makeLoan(await makeReader(), copy);
  assert.equal((await reserve(reader, sachId)).status, 201);
  await expectError(reserve(reader, sachId), 409, 'DA_CO_DAT_TRUOC');
  await expectError(reserve(await makeReader({ hanTheDays: -1 }), sachId), 409, 'THE_HET_HAN');
  await expectError(reserve(reader, tid(3, 999999)), 404, 'KHONG_TIM_THAY');
});

test('10 · hủy lượt DANG_GIU: bản được nhường ngay cho người kế tiếp', async () => {
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(await makeReader(), copy);
  const [first, second] = [await makeReader(), await makeReader()];
  const r1 = (await reserve(first, sachId)).body.data;
  const r2 = (await reserve(second, sachId)).body.data;
  assert.deepEqual([r1.thuTu, r2.thuTu], [1, 2]);
  assert.equal((await returnLoan(loanId)).body.data.giuCho.datTruocId, r1.id);

  // Bạn đọc khác không hủy được lượt của người khác.
  await expectError(request(`${api}/dat-truoc/${r1.id}`, { method: 'DELETE', token: second.token, body: {} }),
    403, 'KHONG_CO_QUYEN');
  const cancel = await request(`${api}/dat-truoc/${r1.id}`, { method: 'DELETE', token: first.token, body: {} });
  assert.equal(cancel.status, 200, JSON.stringify(cancel.body));
  assert.equal(cancel.body.data.trangThai, 'DA_HUY');
  assert.equal(cancel.body.data.coTheHuy, false);
  const state = await one(`SELECT b.trang_thai AS ban, d.trang_thai AS dat, d.ban_sach_id, d.giu_den_luc > now() AS con_giu
    FROM dat_truoc d JOIN ban_sach b ON b.id = d.ban_sach_id WHERE d.id = $1`, [r2.id]);
  assert.deepEqual(state, { ban: 'GIU_CHO', dat: 'DANG_GIU', ban_sach_id: copy, con_giu: true });
  await expectError(request(`${api}/dat-truoc/${r1.id}`, { method: 'DELETE', token: first.token, body: {} }),
    409, 'DAT_TRUOC_DA_HUY');
});

test('11–12 · phát sách: lượt DANG_CHO → 409; lượt DANG_GIU → phiếu mới, bản DANG_MUON, lượt DA_NHAN', async () => {
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(await makeReader(), copy);
  const [first, second] = [await makeReader(), await makeReader()];
  const r1 = (await reserve(first, sachId)).body.data;
  const r2 = (await reserve(second, sachId)).body.data;
  const issue = (id) => request(`${api}/dat-truoc/${id}/nhan`, { method: 'POST', token: staff.THU_THU, body: {} });
  await expectError(issue(r1.id), 409, 'DAT_TRUOC_CHUA_GIU');
  await returnLoan(loanId);
  await expectError(issue(r2.id), 409, 'DAT_TRUOC_CHUA_GIU');

  const res = await issue(r1.id);
  assert.equal(res.status, 201, JSON.stringify(res.body));
  const { phieuMuon, datTruoc } = res.body.data;
  assert.equal(datTruoc.trangThai, 'DA_NHAN');
  assert.equal(phieuMuon.banDocId, first.readerId);
  assert.equal(phieuMuon.banSachId, copy);
  assert.equal(phieuMuon.trangThai, 'DANG_MUON');
  assert.equal(Date.parse(phieuMuon.hanTra) - Date.parse(phieuMuon.muonLuc), policies.loanDurationHours * 3600e3);
  const ban = await one('SELECT trang_thai FROM ban_sach WHERE id = $1', [copy]);
  assert.equal(ban.trang_thai, 'DANG_MUON');
  await expectError(issue(r1.id), 409, 'DAT_TRUOC_DA_HUY');
  const mine = await request(`${api}/ban-doc/toi/dang-muon`, { token: first.token });
  assert.deepEqual(mine.body.data.map((l) => l.id), [phieuMuon.id]);
});

test('13 · phát sách cho người đang nợ phạt → 409 CON_NO_PHAT, lượt vẫn DANG_GIU', async () => {
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(await makeReader(), copy);
  const reader = await makeReader();
  const r = (await reserve(reader, sachId)).body.data;
  await returnLoan(loanId);
  await unpaidFine(reader);
  await expectError(request(`${api}/dat-truoc/${r.id}/nhan`, { method: 'POST', token: staff.THU_THU, body: {} }),
    409, 'CON_NO_PHAT');
  const state = await one(`SELECT d.trang_thai AS dat, b.trang_thai AS ban FROM dat_truoc d
    JOIN ban_sach b ON b.id = d.ban_sach_id WHERE d.id = $1`, [r.id]);
  assert.deepEqual(state, { dat: 'DANG_GIU', ban: 'GIU_CHO' });
});

test('14 · job hết giữ 48 giờ: chưa hết hạn → 0; quá hạn → HET_HAN và giữ cho người kế; chạy lại → 0', async () => {
  const job = (secret = process.env.JOB_SECRET) => request(`${api}/internal/jobs/thu-vien`, {
    method: 'POST', headers: secret === null ? {} : { 'x-job-secret': secret },
  });
  await expectError(job(null), 401, 'JOB_SECRET_KHONG_HOP_LE');
  await expectError(job('sai-secret-0123456789'), 401, 'JOB_SECRET_KHONG_HOP_LE');
  await expectError(request(`${api}/internal/jobs/thu-vien`, { method: 'POST', token: staff.ADMIN }),
    401, 'JOB_SECRET_KHONG_HOP_LE');
  assert.equal((await job()).status, 200); // dọn các lượt seed cũ (nếu có) trước khi đo

  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(await makeReader(), copy);
  const [first, second] = [await makeReader(), await makeReader()];
  const r1 = (await reserve(first, sachId)).body.data;
  const r2 = (await reserve(second, sachId)).body.data;
  await returnLoan(loanId);
  const idle = await job();
  assert.equal(idle.status, 200);
  assert.equal(idle.body.data.hetGiu, 0);
  assert.match(idle.body.data.luc, /Z$/);

  await pool.query(`UPDATE dat_truoc SET giu_den_luc = now() - INTERVAL '1 minute' WHERE id = $1`, [r1.id]);
  const run = await job();
  assert.equal(run.status, 200);
  assert.ok(run.body.data.hetGiu >= 1);
  assert.ok(run.body.data.giuChoMoi >= 1);
  const states = await pool.query('SELECT id, trang_thai, ban_sach_id FROM dat_truoc WHERE id = ANY($1::uuid[])',
    [[r1.id, r2.id]]);
  const byId = Object.fromEntries(states.rows.map((row) => [row.id, row]));
  assert.equal(byId[r1.id].trang_thai, 'HET_HAN');
  assert.equal(byId[r2.id].trang_thai, 'DANG_GIU');
  assert.equal(byId[r2.id].ban_sach_id, copy);
  assert.equal((await one('SELECT trang_thai FROM ban_sach WHERE id = $1', [copy])).trang_thai, 'GIU_CHO');
  assert.equal((await job()).body.data.hetGiu, 0);
  await expectError(request(`${api}/dat-truoc/${r1.id}/nhan`, { method: 'POST', token: staff.THU_THU, body: {} }),
    409, 'DAT_TRUOC_HET_HAN');
});

test('15 · thu phạt: lần đầu 200, lần hai 409 PHAT_DA_THU; bạn đọc thấy nợ của mình', async () => {
  const reader = await makeReader();
  const fineId = await unpaidFine(reader);
  const mine = await request(`${api}/ban-doc/toi/phat`, { token: reader.token });
  assert.equal(mine.status, 200);
  assert.deepEqual(mine.body.data.map((f) => [f.id, f.soTien, f.daThu]), [[fineId, 9000, false]]);
  const list = await request(`${api}/phat?daThu=false&banDocId=${reader.readerId}`, { token: staff.THU_THU });
  assert.deepEqual(list.body.data.map((f) => f.id), [fineId]);
  assert.equal(list.body.data[0].maThe.startsWith('KT'), true);

  const pay = () => request(`${api}/phat/${fineId}/thu`, { method: 'PATCH', token: staff.THU_THU, body: {} });
  const paid = await pay();
  assert.equal(paid.status, 200, JSON.stringify(paid.body));
  assert.equal(paid.body.data.daThu, true);
  assert.match(paid.body.data.thuLuc, /Z$/);
  await expectError(pay(), 409, 'PHAT_DA_THU');
  const history = await request(`${api}/ban-doc/toi/lich-su`, { token: reader.token });
  assert.equal(history.status, 200);
  assert.equal(history.body.data[0].tienPhat, 9000);
  assert.equal(history.body.data[0].trangThai, 'DA_TRA');
});

test('16 · BAN_DOC gọi API quản trị → 403; gia hạn phiếu của người khác → 403', async () => {
  const [owner, other] = [await makeReader(), await makeReader()];
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(owner, copy);
  const calls = [
    ['GET', '/phieu-muon'], ['PATCH', `/phieu-muon/${loanId}/tra`], ['GET', '/dat-truoc'],
    ['POST', `/dat-truoc/${tid(9, 1)}/nhan`], ['GET', '/phat'], ['PATCH', `/phat/${tid(7, 1)}/thu`],
    ['GET', '/bao-cao/sach-hot'],
  ];
  for (const [method, path] of calls) {
    await expectError(request(api + path, { method, token: owner.token, body: method === 'GET' ? undefined : {} }),
      403, 'KHONG_CO_QUYEN');
  }
  await expectError(request(`${api}/dat-truoc/cua-toi`, { token: staff.THU_THU }), 403, 'KHONG_CO_QUYEN');
  await expectError(request(`${api}/phieu-muon/${loanId}/gia-han`, { method: 'PATCH', token: other.token, body: {} }),
    403, 'KHONG_CO_QUYEN');
});

test('17 · thiếu token / token sai → 401; body có trường lạ hoặc tham số sai → 400', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy);
  await expectError(request(`${api}/phieu-muon`), 401, 'TOKEN_KHONG_HOP_LE');
  await expectError(request(`${api}/dat-truoc/cua-toi`, { token: 'abc' }), 401, 'TOKEN_KHONG_HOP_LE');
  await expectError(returnLoan(loanId, { phat: 0 }), 400, 'DU_LIEU_KHONG_HOP_LE');
  await expectError(returnLoan(loanId, { tinhTrang: 'MOI' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  await expectError(returnLoan('abc'), 400, 'DU_LIEU_KHONG_HOP_LE');
  await expectError(request(`${api}/dat-truoc`, { method: 'POST', token: reader.token, body: { sachId: 'x' } }),
    400, 'DU_LIEU_KHONG_HOP_LE');
  await expectError(request(`${api}/phieu-muon?trangThai=SAI`, { token: staff.THU_THU }), 400, 'DU_LIEU_KHONG_HOP_LE');
  await expectError(request(`${api}/phat?daThu=co`, { token: staff.THU_THU }), 400, 'DU_LIEU_KHONG_HOP_LE');
});

test('trả bản bị hỏng: bản HONG, không giữ cho người đặt', async () => {
  const { sachId, copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(await makeReader(), copy);
  const waiting = await makeReader();
  const r = (await reserve(waiting, sachId)).body.data;
  const res = await returnLoan(loanId, { tinhTrang: 'HONG' });
  assert.equal(res.status, 200);
  assert.equal(res.body.data.giuCho, null);
  assert.deepEqual(await one('SELECT tinh_trang, trang_thai FROM ban_sach WHERE id = $1', [copy]),
    { tinh_trang: 'HONG', trang_thai: 'HONG' });
  assert.equal((await one('SELECT trang_thai FROM dat_truoc WHERE id = $1', [r.id])).trang_thai, 'DANG_CHO');
});

test('danh sách phiếu cho thủ thư: lọc QUA_HAN, tìm theo mã thẻ, tiền phạt tạm tính', async () => {
  const reader = await makeReader();
  const { copyIds: [a, b] } = await makeTitle(2);
  const late = await makeLoan(reader, a, { dueDay: -12 });
  await makeLoan(reader, b, { dueDay: 5 });
  const code = (await one('SELECT ma_the FROM ban_doc WHERE id = $1', [reader.readerId])).ma_the;
  const all = await request(`${api}/phieu-muon?tuKhoa=${code}`, { token: staff.THU_THU });
  assert.equal(all.status, 200);
  assert.equal(all.body.meta.total, 2);
  assert.equal(all.body.data[0].id, late); // hạn sớm nhất lên đầu
  assert.equal(all.body.data[0].soNgayQuaHan, 12);
  assert.equal(all.body.data[0].tienPhat, 37000);
  assert.equal(all.body.data[0].maThe, code);
  const overdue = await request(`${api}/phieu-muon?trangThai=QUA_HAN&banDocId=${reader.readerId}`,
    { token: staff.ADMIN });
  assert.deepEqual(overdue.body.data.map((l) => l.id), [late]);
  const seeded = await request(`${api}/phieu-muon?trangThai=DANG_MUON&pageSize=1`, { token: staff.THU_THU });
  assert.ok(seeded.body.meta.total >= 2);
});

test('hạn trả là hôm nay: chưa tính quá hạn theo ngày Việt Nam, vẫn gia hạn được', async () => {
  const reader = await makeReader();
  const { copyIds: [copy] } = await makeTitle(1);
  const loanId = await makeLoan(reader, copy, { dueDay: 0 }); // 09:00 hôm nay (giờ VN)
  const overdue = await request(`${api}/phieu-muon?trangThai=QUA_HAN&banDocId=${reader.readerId}`,
    { token: staff.THU_THU });
  assert.deepEqual(overdue.body.data, []);
  const renewed = await request(`${api}/phieu-muon/${loanId}/gia-han`, { method: 'PATCH', token: reader.token, body: {} });
  assert.equal(renewed.status, 200, JSON.stringify(renewed.body));
  assert.equal(renewed.body.data.soNgayQuaHan, 0);
});
