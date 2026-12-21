// Kiểm tra dữ liệu form quản lý danh mục và chuyển lỗi ràng buộc của PostgreSQL thành 409 dễ hiểu.
const { ApiError, invalidData } = require('./http');

/** Body phải là object, có ít nhất một khóa và chỉ chứa khóa cho phép. */
function readBody(body, allowed) {
  if (!body || typeof body !== 'object' || Array.isArray(body)) throw invalidData();
  const keys = Object.keys(body);
  if (!keys.length || keys.some((key) => !allowed.includes(key))) throw invalidData();
  return body;
}

/** Chuỗi bắt buộc: bỏ khoảng trắng hai đầu, không rỗng, không có ký tự điều khiển. */
function text(value, max = 200) {
  if (typeof value !== 'string') throw invalidData();
  const trimmed = value.trim();
  if (!trimmed || trimmed.length > max || /[\u0000-\u001f]/.test(trimmed)) throw invalidData();
  return trimmed;
}

/** Chuỗi tùy chọn: null hoặc rỗng nghĩa là xóa giá trị. */
function optionalText(value, max = 200) {
  if (value === null || (typeof value === 'string' && !value.trim())) return null;
  return text(value, max);
}

function integer(value, min, max) {
  if (!Number.isInteger(value) || value < min || value > max) throw invalidData();
  return value;
}

function oneOf(value, choices) {
  if (!choices.includes(value)) throw invalidData();
  return value;
}

/** Ngày YYYY-MM-DD có thật trên lịch. */
function date(value) {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)) throw invalidData();
  const parsed = new Date(`${value}T00:00:00Z`);
  if (Number.isNaN(parsed.getTime()) || parsed.toISOString().slice(0, 10) !== value) throw invalidData();
  return value;
}

/**
 * Đọc các trường có trong body theo bảng `{ khoaJson: [cot_sql, hamKiemTra] }`.
 * Trả mảng [cột, giá trị]; tên cột lấy từ bảng khai báo trong mã, không lấy từ người dùng.
 */
function pick(body, fields) {
  return Object.entries(fields)
    .filter(([key]) => body[key] !== undefined)
    .map(([key, [column, check]]) => [column, check(body[key])]);
}

/** Cập nhật một dòng theo id bằng tham số $1, $2...; trả false nếu không có dòng đó. */
async function updateRow(db, table, id, pairs) {
  if (!pairs.length) return true;
  const sets = pairs.map(([column], i) => `${column} = $${i + 2}`).join(', ');
  const { rowCount } = await db.query(
    `UPDATE ${table} SET ${sets} WHERE id = $1`, [id, ...pairs.map(([, value]) => value)],
  );
  return rowCount > 0;
}

const DUPLICATES = {
  phan_loai_ma_key: ['MA_PHAN_LOAI_DA_TON_TAI', 'Mã phân loại đã tồn tại.'],
  sach_isbn_key: ['ISBN_DA_TON_TAI', 'ISBN này đã thuộc về một nhan đề khác.'],
  ban_sach_ma_ca_biet_key: ['MA_CA_BIET_DA_TON_TAI', 'Mã cá biệt đã tồn tại.'],
  ban_doc_ma_the_key: ['MA_THE_DA_TON_TAI', 'Mã thẻ đã tồn tại.'],
  nguoi_dung_email_key: ['EMAIL_DA_TON_TAI', 'Email đã được sử dụng.'],
};

/** Chạy lệnh ghi; trùng UNIQUE → 409 theo trường, vướng khóa ngoại → `inUse`. */
async function guarded(work, inUse) {
  try {
    return await work();
  } catch (error) {
    if (error.code === '23505' && DUPLICATES[error.constraint]) {
      throw new ApiError(409, ...DUPLICATES[error.constraint]);
    }
    if (error.code === '23503' && inUse) throw new ApiError(409, 'DANG_DUOC_SU_DUNG', inUse);
    throw error;
  }
}

module.exports = { readBody, text, optionalText, integer, oneOf, date, pick, updateRow, guarded };
