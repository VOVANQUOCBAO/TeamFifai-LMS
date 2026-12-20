// Kiểm thử quản lý danh mục tuần 15: phân loại, nhan đề, bản sách, bạn đọc.
// HTTP thật + PostgreSQL thật; mọi dữ liệu thử có tiền tố T15 và được dọn sau khi chạy.
const assert = require('node:assert/strict');
const { once } = require('node:events');
const { randomBytes } = require('node:crypto');
const { before, after, test } = require('node:test');
const jwt = require('jsonwebtoken');
const { demoAccounts } = require('../../../contracts/demo-ids.json');

assert.ok(process.env.TEST_DATABASE_URL, 'Cần đặt TEST_DATABASE_URL cho PostgreSQL demo đã seed.');
process.env.DATABASE_URL = process.env.TEST_DATABASE_URL;
process.env.DATABASE_SSL = process.env.TEST_DATABASE_SSL ?? 'false';
process.env.JWT_SECRET = randomBytes(32).toString('hex');
const app = require('../../src/app');
const { pool } = require('../../src/db');

const tokens = Object.fromEntries(demoAccounts.map(({ vaiTro, userId }) => [
  vaiTro, jwt.sign({ vaiTro }, process.env.JWT_SECRET, { subject: userId, expiresIn: '1h' }),
]));
const matKhau = randomBytes(9).toString('hex');
let server;
let base;

async function cleanup() {
  await pool.query(`
    DELETE FROM nhat_ky_thu_vien WHERE ban_sach_id IN (SELECT id FROM ban_sach WHERE ma_ca_biet LIKE 'T15%')
      OR ban_doc_id IN (SELECT id FROM ban_doc WHERE ma_the LIKE 'T15%');
    DELETE FROM dat_truoc WHERE ban_doc_id IN (SELECT id FROM ban_doc WHERE ma_the LIKE 'T15%');
    DELETE FROM phieu_muon WHERE ban_sach_id IN (SELECT id FROM ban_sach WHERE ma_ca_biet LIKE 'T15%');
    DELETE FROM ban_sach WHERE ma_ca_biet LIKE 'T15%';
    DELETE FROM sach WHERE nhan_de LIKE 'T15%';
    DELETE FROM ban_doc WHERE ma_the LIKE 'T15%';
    DELETE FROM nguoi_dung WHERE email LIKE 't15%';
    DELETE FROM phan_loai WHERE ma LIKE 'T15%';
  `);
}

before(async () => {
  await cleanup();
  server = app.listen(0, '127.0.0.1');
  await once(server, 'listening');
  base = `http://127.0.0.1:${server.address().port}/api/v1`;
});
after(async () => {
  await cleanup();
  await new Promise((resolve) => server.close(resolve));
  await pool.end();
});

async function call(method, path, body, token = tokens.ADMIN) {
  const response = await fetch(base + path, {
    method,
    headers: {
      ...(token && { Authorization: `Bearer ${token}` }),
      ...(body !== undefined && { 'Content-Type': 'application/json' }),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const json = await response.json();
  return { status: response.status, data: json.data, meta: json.meta, code: json.error?.code };
}
const is = (actual, status, code) => assert.deepEqual([actual.status, actual.code], [status, code]);

let category;
let book;
let copy;
let reader;

test('phân loại: ADMIN thêm, sửa; trùng mã 409; bạn đọc xem được', async () => {
  const created = await call('POST', '/phan-loai', { ma: ' t15a ', ten: 'Thử nghiệm' });
  assert.equal(created.status, 201);
  assert.deepEqual({ ...created.data, id: null }, { id: null, ma: 'T15A', ten: 'Thử nghiệm', soNhanDe: 0 });
  category = created.data;
  is(await call('POST', '/phan-loai', { ma: 'T15A', ten: 'Khác' }), 409, 'MA_PHAN_LOAI_DA_TON_TAI');
  is(await call('POST', '/phan-loai', { ma: 'T15B' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  assert.equal((await call('PATCH', `/phan-loai/${category.id}`, { ten: 'Đổi tên' })).data.ten, 'Đổi tên');
  const list = await call('GET', '/phan-loai', undefined, tokens.BAN_DOC);
  assert.ok(list.data.some((c) => c.id === category.id));
});

test('sách: thêm rồi bạn đọc thấy ngay, lọc theo phân loại, sửa, trùng ISBN', async () => {
  const body = { nhanDe: 'T15 Lập trình di động', tacGia: 'Nhóm TeamFifai', phanLoaiId: category.id, namXb: 2026, isbn: '978-999-0000015' };
  const created = await call('POST', '/sach', body, tokens.THU_THU);
  assert.equal(created.status, 201);
  book = created.data;
  assert.equal(book.soBanRanh, 0);
  assert.deepEqual(book.banSach, []);
  const seen = await call('GET', `/sach?tuKhoa=${encodeURIComponent('T15 Lập trình')}&phanLoai=${category.id}`, undefined, tokens.BAN_DOC);
  assert.deepEqual(seen.data.map((b) => b.id), [book.id]);
  is(await call('POST', '/sach', { ...body, nhanDe: 'T15 khác' }), 409, 'ISBN_DA_TON_TAI');
  is(await call('POST', '/sach', { ...body, nhanDe: '  ' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  is(await call('POST', '/sach', { ...body, isbn: 'abc' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  is(await call('POST', '/sach', { ...body, anhBia: 'x' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  is(await call('POST', '/sach', { ...body, phanLoaiId: book.id }), 404, 'KHONG_TIM_THAY');
  const edited = await call('PATCH', `/sach/${book.id}`, { nxb: 'NXB Trẻ', namXb: null });
  assert.deepEqual([edited.data.nxb, edited.data.namXb, edited.data.nhanDe], ['NXB Trẻ', null, body.nhanDe]);
});

test('bản sách: thêm, trùng mã, đổi kệ và tình trạng', async () => {
  const created = await call('POST', `/sach/${book.id}/ban-sach`, { maCaBiet: 't15-001', viTriKe: 'A9-01' }, tokens.THU_THU);
  assert.equal(created.status, 201);
  copy = created.data;
  assert.deepEqual([copy.maCaBiet, copy.tinhTrang, copy.trangThai], ['T15-001', 'TOT', 'RANH']);
  is(await call('POST', `/sach/${book.id}/ban-sach`, { maCaBiet: 'T15-001', viTriKe: 'A9' }), 409, 'MA_CA_BIET_DA_TON_TAI');
  const broken = await call('PATCH', `/ban-sach/${copy.id}`, { tinhTrang: 'HONG', viTriKe: 'KHO' });
  assert.deepEqual([broken.data.trangThai, broken.data.viTriKe], ['HONG', 'KHO']);
  assert.equal((await call('GET', `/sach/${book.id}`)).data.soBanRanh, 0);
  assert.equal((await call('PATCH', `/ban-sach/${copy.id}`, { tinhTrang: 'TOT' })).data.trangThai, 'RANH');
});

test('bạn đọc: tạo kèm tài khoản đăng nhập được, trùng mã/email, khóa thẻ chặn mượn', async () => {
  const body = { maThe: 'T15-BD1', hoTen: 'Bạn Đọc Thử', lopKhoa: 'CNTT', hanThe: '2099-12-31', email: 'T15.bd1@thuviendemo.test', matKhau };
  const created = await call('POST', '/ban-doc', body);
  assert.equal(created.status, 201);
  reader = created.data;
  assert.deepEqual([reader.maThe, reader.gioiHanMuon, reader.trangThai, reader.soDangMuon], ['T15-BD1', 3, 'BINH_THUONG', 0]);
  assert.equal(JSON.stringify(created).includes('mat_khau'), false);
  const login = await call('POST', '/auth/dang-nhap', { email: body.email, matKhau }, null);
  assert.equal(login.data.nguoiDung.vaiTro, 'BAN_DOC');
  reader.token = login.data.token;
  is(await call('POST', '/ban-doc', { ...body, email: 't15.bd2@thuviendemo.test' }), 409, 'MA_THE_DA_TON_TAI');
  is(await call('POST', '/ban-doc', { ...body, maThe: 'T15-BD2' }), 409, 'EMAIL_DA_TON_TAI');
  is(await call('POST', '/ban-doc', { ...body, hanThe: '2026-02-30' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  is(await call('POST', '/ban-doc', { ...body, matKhau: 'ngan' }), 400, 'DU_LIEU_KHONG_HOP_LE');
  assert.equal((await call('PATCH', `/ban-doc/${reader.id}`, { trangThai: 'KHOA', hoTen: 'Tên Mới' })).data.hoTen, 'Tên Mới');
  is(await call('POST', '/phieu-muon', { banDocId: reader.id, banSachId: copy.id }), 409, 'BAN_DOC_BI_KHOA');
  assert.equal((await call('PATCH', `/ban-doc/${reader.id}`, { trangThai: 'BINH_THUONG' })).data.trangThai, 'BINH_THUONG');
});

test('lưu thông chặn đổi tình trạng và chặn xóa; bản mới được giữ cho người đầu hàng', async () => {
  assert.equal((await call('POST', '/phieu-muon', { banDocId: reader.id, banSachId: copy.id })).status, 201);
  is(await call('PATCH', `/ban-sach/${copy.id}`, { tinhTrang: 'MAT' }), 409, 'BAN_SACH_DANG_LUU_THONG');
  assert.equal((await call('PATCH', `/ban-sach/${copy.id}`, { viTriKe: 'B1-01' })).data.trangThai, 'DANG_MUON');
  is(await call('DELETE', `/ban-sach/${copy.id}`), 409, 'DANG_DUOC_SU_DUNG');
  is(await call('DELETE', `/sach/${book.id}`), 409, 'DANG_DUOC_SU_DUNG');
  assert.equal((await call('GET', `/sach/${book.id}`)).data.banSach.length, 1);
  is(await call('DELETE', `/ban-doc/${reader.id}`), 409, 'DANG_DUOC_SU_DUNG');
  is(await call('DELETE', `/phan-loai/${category.id}`), 409, 'DANG_DUOC_SU_DUNG');

  const other = await call('POST', '/ban-doc', { maThe: 'T15-BD3', hoTen: 'Người Chờ', lopKhoa: 'CNTT', hanThe: '2099-12-31', email: 't15.bd3@thuviendemo.test', matKhau });
  const login = await call('POST', '/auth/dang-nhap', { email: 't15.bd3@thuviendemo.test', matKhau }, null);
  assert.equal((await call('POST', '/dat-truoc', { sachId: book.id }, login.data.token)).status, 201);
  const added = await call('POST', `/sach/${book.id}/ban-sach`, { maCaBiet: 'T15-002', viTriKe: 'A9-02' });
  assert.equal(added.data.trangThai, 'GIU_CHO');
  const mine = await call('GET', '/dat-truoc/cua-toi', undefined, login.data.token);
  assert.deepEqual([mine.data[0].trangThai, mine.data[0].banSachId, other.status], ['DANG_GIU', added.data.id, 201]);
});

test('xóa được dữ liệu chưa phát sinh; xóa hai lần trả 404', async () => {
  const temp = await call('POST', '/sach', { nhanDe: 'T15 tạm', tacGia: 'A', phanLoaiId: category.id });
  await call('POST', `/sach/${temp.data.id}/ban-sach`, { maCaBiet: 'T15-009', viTriKe: 'A9' });
  is(await call('DELETE', `/sach/${temp.data.id}`), 200, undefined);
  is(await call('DELETE', `/sach/${temp.data.id}`), 404, 'KHONG_TIM_THAY');
  const person = await call('POST', '/ban-doc', { maThe: 'T15-BD4', hoTen: 'Tạm', lopKhoa: 'A', hanThe: '2099-12-31', email: 't15.bd4@thuviendemo.test', matKhau });
  is(await call('DELETE', `/ban-doc/${person.data.id}`), 200, undefined);
  is(await call('POST', '/auth/dang-nhap', { email: 't15.bd4@thuviendemo.test', matKhau }, null), 401, 'SAI_THONG_TIN_DANG_NHAP');
});

test('phân quyền ở máy chủ: không token 401, sai vai trò 403', async () => {
  const id = book.id;
  for (const [method, path] of [
    ['POST', '/sach'], ['PATCH', `/sach/${id}`], ['DELETE', `/sach/${id}`], ['POST', `/sach/${id}/ban-sach`],
    ['PATCH', `/ban-sach/${id}`], ['DELETE', `/ban-sach/${id}`], ['POST', '/phan-loai'], ['PATCH', `/phan-loai/${id}`],
    ['DELETE', `/phan-loai/${id}`], ['POST', '/ban-doc'], ['PATCH', `/ban-doc/${id}`], ['DELETE', `/ban-doc/${id}`],
  ]) {
    const body = method === 'DELETE' ? undefined : {};
    is(await call(method, path, body, null), 401, 'TOKEN_KHONG_HOP_LE');
    is(await call(method, path, body, tokens.BAN_DOC), 403, 'KHONG_CO_QUYEN');
  }
  for (const path of [`/sach/${id}`, `/ban-sach/${id}`, `/phan-loai/${id}`, `/ban-doc/${id}`]) {
    is(await call('DELETE', path, undefined, tokens.THU_THU), 403, 'KHONG_CO_QUYEN');
  }
});
