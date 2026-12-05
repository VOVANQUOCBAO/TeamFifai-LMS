// Phần dùng chung cho lưu thông (mượn, trả, gia hạn, đặt trước, phạt).
// Thứ tự khóa trong MỌI transaction: sach → ban_doc → dat_truoc → phieu_muon → ban_sach.
const { ApiError, invalidData } = require('../../shared/http');
const { uuidPattern } = require('../../shared/validation');
const { tinhPhat } = require('../fines/tinh-phat');

const VN = `'Asia/Ho_Chi_Minh'`;

const conflict = (code, message) => new ApiError(409, code, message);
const notFound = (message = 'Không tìm thấy tài nguyên.') => new ApiError(404, 'KHONG_TIM_THAY', message);
const forbidden = () => new ApiError(403, 'KHONG_CO_QUYEN', 'Bạn không có quyền thực hiện thao tác này.');

// Mốc thời gian dạng UTC ISO 8601 không phần nghìn giây, giống fixture hợp đồng.
const isoUtc = (column) => `to_char(${column} AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')`;

// Số ngày quá hạn theo ngày Việt Nam: trả trong đúng ngày hạn = 0 (policies.overdueDayRule).
const overdueDays = (until, due) => `greatest(0, (${until} AT TIME ZONE ${VN})::date - (${due} AT TIME ZONE ${VN})::date)`;

/** Cột của một phiếu mượn; cần alias p (phieu_muon), b (ban_sach), s (sach), r (ban_doc), f (phat). */
const LOAN_COLUMNS = `
  p.id, p.ban_doc_id AS "banDocId", p.ban_sach_id AS "banSachId", b.sach_id AS "sachId",
  s.nhan_de AS "nhanDe", b.ma_ca_biet AS "maCaBiet",
  ${isoUtc('p.muon_luc')} AS "muonLuc", ${isoUtc('p.han_tra')} AS "hanTra",
  ${isoUtc('p.tra_luc')} AS "traLuc", p.so_lan_gia_han AS "soLanGiaHan",
  ${overdueDays('COALESCE(p.tra_luc, now())', 'p.han_tra')} AS "soNgayQuaHan",
  p.trang_thai AS "trangThai",
  f.so_tien AS "_phatDaGhi", r.ma_the AS "_maThe", r.ho_ten AS "_hoTen", b.vi_tri_ke AS "_viTriKe"
`;

const LOAN_FROM = `
  FROM phieu_muon p
  JOIN ban_sach b ON b.id = p.ban_sach_id
  JOIN sach s ON s.id = b.sach_id
  JOIN ban_doc r ON r.id = p.ban_doc_id
  LEFT JOIN phat f ON f.phieu_muon_id = p.id
`;

/**
 * Chuẩn hóa một dòng phiếu. `tienPhat`: phiếu đã trả lấy khoản phạt đã ghi,
 * phiếu đang mượn quá hạn lấy số tạm tính tới hôm nay theo biểu phạt.
 * `staff` thêm mã thẻ, họ tên, vị trí kệ cho màn quản trị.
 */
function toLoan(row, tiers, { staff = false } = {}) {
  const { _phatDaGhi, _maThe, _hoTen, _viTriKe, ...loan } = row;
  loan.tienPhat = loan.trangThai === 'DA_TRA'
    ? (_phatDaGhi ?? 0)
    : tinhPhat(loan.soNgayQuaHan, tiers).soTien;
  if (staff) Object.assign(loan, { maThe: _maThe, hoTen: _hoTen, viTriKe: _viTriKe });
  return loan;
}

async function getLoan(db, loanId, tiers, options) {
  const { rows: [row] } = await db.query(`SELECT ${LOAN_COLUMNS} ${LOAN_FROM} WHERE p.id = $1`, [loanId]);
  return row ? toLoan(row, tiers, options) : null;
}

/** Body của lệnh ghi chỉ được chứa các khóa cho phép (mặc định: `{}`). */
function parseBody(body, allowed = []) {
  if (body === undefined || body === null) return {};
  if (typeof body !== 'object' || Array.isArray(body)) throw invalidData();
  for (const key of Object.keys(body)) if (!allowed.includes(key)) throw invalidData();
  return body;
}

function parseId(value) {
  if (typeof value !== 'string' || !uuidPattern.test(value)) throw invalidData();
  return value.toLowerCase();
}

async function writeLog(db, { loai, banDocId = null, banSachId = null, phieuMuonId = null, actorId }) {
  await db.query(`
    INSERT INTO nhat_ky_thu_vien
      (loai_su_kien, ban_doc_id, ban_sach_id, phieu_muon_id, thoi_diem, nguoi_thuc_hien)
    VALUES ($1, $2, $3, $4, date_trunc('second', now()), $5)
  `, [loai, banDocId, banSachId, phieuMuonId, actorId]);
}

/** Hồ sơ bạn đọc của người đang đăng nhập (định danh lấy từ JWT, không nhận id từ app). */
async function readerOf(db, userId) {
  const { rows: [reader] } = await db.query('SELECT id FROM ban_doc WHERE nguoi_dung_id = $1', [userId]);
  if (!reader) throw notFound('Tài khoản chưa có hồ sơ bạn đọc.');
  return reader.id;
}

/** Chạy `work(client)` trong một transaction; luôn trả kết nối về pool. */
async function inTransaction(pool, work) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await work(client);
    await client.query('COMMIT');
    return result;
  } catch (error) {
    await client.query('ROLLBACK').catch(() => {});
    throw error;
  } finally {
    client.release();
  }
}

module.exports = {
  VN, conflict, notFound, forbidden, isoUtc, overdueDays, LOAN_COLUMNS, LOAN_FROM,
  toLoan, getLoan, parseBody, parseId, writeLog, readerOf, inTransaction,
};
