// Sinh seed lưu thông tuần 13: 400 phiếu mượn, phạt bậc thang, 40 lượt đặt trước.
// Chạy: node database/seeds/circulation/gen-circulation.js → ghi 01-luu-thong.sql cùng thư mục.
// Cần seed gốc (seed.sql) + seed nền tảng của Người 1 (database/seeds/platform) đã nạp trước.
//
// Quy ước dữ liệu (docs/planning/week-13/02_Nguoi2_BackendNghiepVu_Tuan13.md mục 7.1):
//   · UUID riêng: 7a… phiếu mượn, 8a… phạt, 9a… đặt trước. Không đụng 7 phiếu + 2 phạt của seed.sql.
//   · Mọi mốc thời gian là "ngày Việt Nam tương đối hôm nay + giờ cố định", nên số ngày quá hạn
//     (và tiền phạt tính sẵn bằng fines/tinh-phat.js) luôn đúng bất kể giờ chạy seed.
//   · Idempotent: ON CONFLICT DO NOTHING; trạng thái bản sách suy ra từ phiếu/lượt đặt còn mở.
const { writeFileSync } = require('node:fs');
const path = require('node:path');
const { tinhPhat } = require('../../../src/modules/fines/tinh-phat');

const pad = (value, size) => String(value).padStart(size, '0');
const uuid = (prefix, n) => `${prefix}000000-0000-4000-8000-${pad(n, 12)}`;
const quote = (value) => "'" + String(value).replaceAll("'", "''") + "'";

// PRNG cố định để lần sinh nào cũng ra cùng một tệp.
let state = 4211;
function random() {
  state = (state + 0x6D2B79F5) | 0;
  let t = Math.imul(state ^ (state >>> 15), 1 | state);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}
const randInt = (min, max) => min + Math.floor(random() * (max - min + 1));
const pick = (list) => list[Math.floor(random() * list.length)];

/** Mốc thời gian = (hôm nay theo giờ Việt Nam + `day` ngày) lúc `hm` giờ Việt Nam. */
const vn = (day, hm) => `((((now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + (${day})) + time '${hm}') AT TIME ZONE 'Asia/Ho_Chi_Minh')`;
const hm = () => `${pad(randInt(7, 17), 2)}:${pad(randInt(0, 5) * 10, 2)}`;

// ---- Mô hình lại dữ liệu nền tảng của Người 1 (platform/gen.js) ----
// Nhan đề 3a…021..300; bản 5a…041..700, bản thứ i thuộc nhan đề i % 280 + 21; mã chia hết 50 là bản hỏng.
const titles = new Map();
for (let code = 41; code <= 700; code += 1) {
  const title = (code - 41) % 280 + 21;
  if (!titles.has(title)) titles.set(title, []);
  titles.get(title).push({ code, id: uuid('5a', code), good: code % 50 !== 0, busy: [], openFrom: null });
}
// Bạn đọc 6a…011..200; index % 10 = 0 là thẻ hết hạn, index % 40 = 0 bị khóa → chỉ dùng bạn đọc còn hiệu lực.
const readers = [];
for (let n = 11; n <= 200; n += 1) {
  const index = n - 11;
  if (index % 10 !== 0) readers.push({ n, id: uuid('6a', n), open: [], unpaid: false, queued: new Set() });
}

// ---- Chọn nhan đề hết bản rảnh (≈25) ----
const twoGoodCopies = [...titles.entries()]
  .filter(([t, copies]) => t >= 121 && copies.length === 2 && copies.every((c) => c.good))
  .map(([t]) => t);
const fullTitles = [];
for (let i = 0; fullTitles.length < 25; i += 7) fullTitles.push(twoGoodCopies[i % twoGoodCopies.length]);
if (new Set(fullTitles).size !== fullTitles.length) throw new Error('Nhan đề hết bản bị trùng.');
const holdTitles = fullTitles.slice(0, 6); // 6 lượt DANG_GIU
const queueTitles = fullTitles.slice(0, 12); // 30 lượt DANG_CHO trên 12 nhan đề
const demoTitle = fullTitles[24]; // nhan đề cho kịch bản demo: hết bản, chưa ai chờ, có 1 phiếu quá hạn 12 ngày

// ---- Phiếu đang mượn (70, trong đó 15 quá hạn) ----
const loans = [];
let loanNo = 0;
const reserveCopy = (copy, from, to) => copy.busy.push([from, to]);
const copyFree = (copy, from, to) => (copy.openFrom === null || to < copy.openFrom)
  && copy.busy.every(([a, b]) => to < a || from > b);

function openLoan(copy, title, overdueDays) {
  const reader = readers
    .filter((r) => r.open.length < 2 && !r.open.includes(title) && !r.queued.has(title))
    .sort((a, b) => a.open.length - b.open.length || a.n - b.n)[randInt(0, 6)];
  const renewed = overdueDays === 0 && random() < 0.2;
  const duration = renewed ? 21 : 14;
  const start = overdueDays > 0 ? -overdueDays - duration : randInt(renewed ? -20 : -13, renewed ? -8 : -1);
  const time = hm();
  loanNo += 1;
  loans.push({
    id: uuid('7a', loanNo), reader: reader.id, copy: copy.id, start, due: start + duration, time,
    renewed, returned: null,
  });
  copy.openFrom = start;
  reader.open.push(title);
}

const overduePlan = [12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 14, 18, 25];
let overdueIndex = 0;
const nextOverdue = () => (overdueIndex < overduePlan.length ? overduePlan[overdueIndex++] : 0);

// Nhan đề demo trước: bản đầu quá hạn 12 ngày (trả lúc demo = 37.000đ), bản sau còn hạn.
const [demoA, demoB] = titles.get(demoTitle);
openLoan(demoA, demoTitle, nextOverdue());
openLoan(demoB, demoTitle, 0);
for (const t of fullTitles) {
  if (t === demoTitle) continue;
  const [first, second] = titles.get(t);
  openLoan(first, t, overdueIndex < 8 ? nextOverdue() : 0);
  if (!holdTitles.includes(t)) openLoan(second, t, 0);
}
// Phần còn lại tới 70 phiếu: nhan đề có 3 bản, chỉ mượn 1 bản nên vẫn còn bản rảnh.
const threeCopyTitles = [...titles.entries()].filter(([t, c]) => c.length === 3 && t >= 30).map(([t]) => t);
for (let i = 0; loans.length < 70; i += 3) {
  const t = threeCopyTitles[i % threeCopyTitles.length];
  const copy = titles.get(t).find((c) => c.good && c.openFrom === null);
  if (copy) openLoan(copy, t, loans.length >= 70 - (overduePlan.length - overdueIndex) ? nextOverdue() : 0);
}

// ---- Đặt trước (40): 6 DANG_GIU, 30 DANG_CHO, 4 DA_HUY ----
const reservations = [];
let resNo = 0;
const holders = new Set();
function eligibleReader(title, exclude = new Set()) {
  const options = readers.filter((r) => !r.open.includes(title) && !r.queued.has(title)
    && !exclude.has(r.id) && !r.unpaid && r.open.length < 3);
  return options[randInt(0, options.length - 1)];
}
holdTitles.forEach((t, i) => {
  const reader = eligibleReader(t);
  reader.queued.add(t);
  holders.add(reader.id);
  resNo += 1;
  reservations.push({
    id: uuid('9a', resNo), title: t, reader: reader.id, status: 'DANG_GIU', day: -6 - i, time: '08:00',
    copy: titles.get(t)[1].id, holdHours: [40, 30, 20, 12, 6, 3][i],
  });
});
const queueSizes = [4, 4, 3, 3, 3, 3, 2, 2, 2, 2, 1, 1];
queueTitles.forEach((t, i) => {
  for (let k = 0; k < queueSizes[i]; k += 1) {
    const reader = eligibleReader(t);
    reader.queued.add(t);
    resNo += 1;
    reservations.push({
      id: uuid('9a', resNo), title: t, reader: reader.id, status: 'DANG_CHO',
      day: -5 + Math.floor(k / 2), time: `${pad(9 + k, 2)}:${pad(i * 3, 2)}`,
    });
  }
});
for (let k = 0; k < 4; k += 1) {
  const t = threeCopyTitles[k * 11];
  const reader = eligibleReader(t);
  resNo += 1;
  reservations.push({ id: uuid('9a', resNo), title: t, reader: reader.id, status: 'DA_HUY', day: -30 + k * 5, time: '14:30' });
}

// ---- Phiếu đã trả (330, khoảng 90 trả trễ có phạt) ----
// Nhan đề "hot" được mượn nhiều hơn để báo cáo sách mượn nhiều nhất có số liệu rõ.
const allTitles = [...titles.keys()];
const hotTitles = allTitles.filter((t) => t % 9 === 0).slice(0, 15);
const fines = [];
let lateLeft = 90;
let returnedCount = 0;
let guard = 0;
while (returnedCount < 330 && guard < 100000) {
  guard += 1;
  const t = random() < 0.35 ? pick(hotTitles) : pick(allTitles);
  const copy = pick(titles.get(t).filter((c) => c.good));
  if (!copy) continue;
  const renewed = random() < 0.15;
  const duration = renewed ? 21 : 14;
  const late = lateLeft > 0 && random() < 90 / 330 * 1.15;
  const overdue = late ? pick([1, 1, 2, 2, 3, 3, 4, 5, 6, 7, 8, 10, 12, 15, 20]) : 0;
  const latestStart = -1 - duration - overdue;
  if (latestStart < -90) continue;
  const start = randInt(-90, latestStart);
  const end = overdue ? start + duration + overdue : randInt(start + 1, start + duration);
  if (!copyFree(copy, start, end)) continue;
  reserveCopy(copy, start, end);
  const reader = pick(readers);
  loanNo += 1;
  const loan = {
    id: uuid('7a', loanNo), reader: reader.id, copy: copy.id, start, due: start + duration, time: hm(),
    renewed, returned: { day: end, time: hm() },
  };
  loans.push(loan);
  returnedCount += 1;
  if (overdue) {
    lateLeft -= 1;
    // Người đang giữ chỗ phải đủ điều kiện nhận sách (không nợ phạt) → khoản phạt của họ đã thu.
    const paid = holders.has(reader.id) || random() < 0.6;
    if (!paid) reader.unpaid = true;
    const payDay = Math.min(end + randInt(0, 3), -1);
    fines.push({
      id: uuid('8a', fines.length + 1), loan: loan.id, days: overdue, amount: tinhPhat(overdue).soTien,
      paid, paidAt: paid ? vn(payDay, '18:00') : null,
    });
  }
}
if (returnedCount < 330) throw new Error('Không đủ khoảng trống để sinh 330 phiếu đã trả.');

// ---- Kiểm tra bất biến trước khi ghi ----
const counts = {
  phieuMuon: loans.length,
  dangMuon: loans.filter((l) => !l.returned).length,
  quaHanDangMuon: loans.filter((l) => !l.returned && l.due < 0).length,
  daTra: loans.filter((l) => l.returned).length,
  traTre: fines.length,
  phat: fines.length,
  phatDaThu: fines.filter((f) => f.paid).length,
  datTruoc: reservations.length,
  dangCho: reservations.filter((r) => r.status === 'DANG_CHO').length,
  dangGiu: reservations.filter((r) => r.status === 'DANG_GIU').length,
  daHuy: reservations.filter((r) => r.status === 'DA_HUY').length,
  nhanDeHetBanRanh: fullTitles.length,
};
if (counts.phieuMuon !== 400 || counts.dangMuon !== 70 || counts.datTruoc !== 40) {
  throw new Error('Số lượng sinh ra lệch kế hoạch: ' + JSON.stringify(counts));
}
for (const r of readers) if (r.open.length > 3) throw new Error('Vượt giới hạn mượn: ' + r.id);

// ---- Ghi SQL ----
const loanRow = (l) => {
  const muon = vn(l.start, l.time);
  const han = vn(l.due, l.time);
  const tra = l.returned ? vn(l.returned.day, l.returned.time) : 'NULL';
  return `(${quote(l.id)}::uuid, ${quote(l.reader)}::uuid, ${quote(l.copy)}::uuid, ${muon}, ${han}, ${tra}, `
    + `${l.renewed ? 1 : 0}, ${quote(l.returned ? 'DA_TRA' : 'DANG_MUON')})`;
};
const fineRow = (f) => `(${quote(f.id)}::uuid, ${quote(f.loan)}::uuid, ${f.days}, ${f.amount}, ${f.paid}, ${f.paidAt ?? 'NULL::timestamptz'})`;
const titleId = (t) => uuid('3a', t);
const resRow = (r) => `(${quote(r.id)}::uuid, ${quote(titleId(r.title))}::uuid, ${quote(r.reader)}::uuid, `
  + `${r.copy ? quote(r.copy) + '::uuid' : 'NULL::uuid'}, ${vn(r.day, r.time)}, ${quote(r.status)}, `
  + `${r.status === 'DANG_GIU' ? `date_trunc('second', now()) + INTERVAL '${r.holdHours} hours'` : 'NULL::timestamptz'})`;

const sql = `-- Sinh bởi gen-circulation.js (Người 2, tuần 13). Không sửa tay: sửa script rồi chạy lại.
-- ${JSON.stringify(counts)}
-- Nhan đề demo (hết bản rảnh, chưa có hàng đợi): ${titleId(demoTitle)}
BEGIN;
SET LOCAL search_path = public, extensions;
SET LOCAL statement_timeout = '120s';
SELECT pg_advisory_xact_lock(4211, 21);

DO $$
BEGIN
  IF (SELECT count(*) FROM ban_sach WHERE id::text LIKE '5a000000-%') < 660
     OR (SELECT count(*) FROM ban_doc WHERE id::text LIKE '6a000000-%') < 190
     OR (SELECT count(*) FROM bieu_phat) = 0 THEN
    RAISE EXCEPTION 'Cần nạp seed.sql và seed platform (Người 1) trước seed lưu thông.';
  END IF;
END $$;

-- Phiếu đang mượn trước: chỉ mục phieu_muon_mo_ban_sach_uk bỏ qua bản đã có người mượn thật.
INSERT INTO phieu_muon (id, ban_doc_id, ban_sach_id, muon_luc, han_tra, tra_luc, so_lan_gia_han, trang_thai) VALUES
  ${loans.map(loanRow).join(',\n  ')}
ON CONFLICT DO NOTHING;

INSERT INTO phat (id, phieu_muon_id, so_ngay_qua_han, so_tien, da_thu, thu_luc) VALUES
  ${fines.map(fineRow).join(',\n  ')}
ON CONFLICT DO NOTHING;

-- Lượt DANG_GIU chỉ ghi khi bản đó không có phiếu đang mượn.
INSERT INTO dat_truoc (id, sach_id, ban_doc_id, ban_sach_id, dat_luc, trang_thai, giu_den_luc)
SELECT v.* FROM (VALUES
  ${reservations.map(resRow).join(',\n  ')}
) AS v(id, sach_id, ban_doc_id, ban_sach_id, dat_luc, trang_thai, giu_den_luc)
WHERE v.ban_sach_id IS NULL OR NOT EXISTS (
  SELECT 1 FROM phieu_muon p WHERE p.ban_sach_id = v.ban_sach_id AND p.trang_thai = 'DANG_MUON')
ON CONFLICT DO NOTHING;

-- Trạng thái bản sách suy ra từ phiếu và lượt đặt còn mở của seed này.
UPDATE ban_sach b SET trang_thai = 'DANG_MUON'
FROM phieu_muon p
WHERE p.ban_sach_id = b.id AND p.id::text LIKE '7a000000-%' AND p.trang_thai = 'DANG_MUON'
  AND b.trang_thai = 'RANH';
UPDATE ban_sach b SET trang_thai = 'GIU_CHO'
FROM dat_truoc d
WHERE d.ban_sach_id = b.id AND d.id::text LIKE '9a000000-%' AND d.trang_thai = 'DANG_GIU'
  AND b.trang_thai = 'RANH';
COMMIT;
`;
writeFileSync(path.join(__dirname, '01-luu-thong.sql'), sql, 'utf8');
console.log(JSON.stringify({ ...counts, nhanDeDemo: titleId(demoTitle) }, null, 2));
