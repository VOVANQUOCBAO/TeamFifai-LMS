// Quản lý nhan đề (sach) và từng bản sách theo mã cá biệt (ban_sach).
// ADMIN và THU_THU thêm, sửa; chỉ ADMIN xóa. Trạng thái mượn/giữ do module loans và reservations quyết định.
const express = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const {
  readBody, text, optionalText, integer, oneOf, pick, updateRow, guarded,
} = require('../../shared/fields');
const { conflict, notFound, parseId, inTransaction } = require('../loans/common');
const { giuChoNguoiKeTiep } = require('../reservations/service');
const { findBook } = require('./routes');

const router = express.Router();
const staff = [xacThuc, choPhep('ADMIN', 'THU_THU')];
const admin = [xacThuc, choPhep('ADMIN')];
const noBook = () => notFound('Không tìm thấy sách.');
const noCopy = () => notFound('Không tìm thấy bản sách.');

function isbn(value) {
  const result = optionalText(value, 20);
  if (result !== null && !/^[0-9Xx-]{10,20}$/.test(result)) throw invalidData();
  return result;
}

const BOOK = {
  nhanDe: ['nhan_de', (v) => text(v)],
  tacGia: ['tac_gia', (v) => text(v)],
  phanLoaiId: ['phan_loai_id', parseId],
  nxb: ['nxb', (v) => optionalText(v)],
  namXb: ['nam_xb', (v) => (v === null || v === '' ? null : integer(v, 1000, new Date().getFullYear() + 1))],
  isbn: ['isbn', isbn],
};
const COPY = {
  maCaBiet: ['ma_ca_biet', (v) => text(v, 30).toUpperCase()],
  viTriKe: ['vi_tri_ke', (v) => text(v, 30)],
  tinhTrang: ['tinh_trang', (v) => oneOf(v, ['TOT', 'HONG', 'MAT'])],
};

const COPY_SELECT = `
  SELECT id, sach_id AS "sachId", ma_ca_biet AS "maCaBiet", vi_tri_ke AS "viTriKe",
         tinh_trang AS "tinhTrang", trang_thai AS "trangThai"
  FROM ban_sach WHERE id = $1
`;

/** phan_loai_id không tồn tại là dữ liệu sai của người gửi, không phải lỗi máy chủ. */
async function requireCategory(id) {
  const { rowCount } = await pool.query('SELECT 1 FROM phan_loai WHERE id = $1', [id]);
  if (!rowCount) throw notFound('Không tìm thấy phân loại.');
}

router.post('/sach', ...staff, express.json(), asyncHandler(async (req, res) => {
  const body = readBody(req.body, Object.keys(BOOK));
  for (const key of ['nhanDe', 'tacGia', 'phanLoaiId']) if (body[key] === undefined) throw invalidData();
  const pairs = pick(body, BOOK);
  await requireCategory(body.phanLoaiId);
  const { rows: [row] } = await guarded(() => pool.query(`
    INSERT INTO sach (${pairs.map(([column]) => column).join(', ')})
    VALUES (${pairs.map((_, i) => `$${i + 1}`).join(', ')}) RETURNING id
  `, pairs.map(([, value]) => value)));
  res.status(201).json({ data: await findBook(row.id) });
}));

router.patch('/sach/:id', ...staff, express.json(), asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const body = readBody(req.body, Object.keys(BOOK));
  const pairs = pick(body, BOOK);
  if (body.phanLoaiId !== undefined) await requireCategory(body.phanLoaiId);
  if (!await guarded(() => updateRow(pool, 'sach', id, pairs))) throw noBook();
  res.json({ data: await findBook(id) });
}));

// Chỉ xóa được nhan đề chưa từng phát sinh mượn/đặt; khóa ngoại của PostgreSQL bảo vệ lịch sử.
router.delete('/sach/:id', ...admin, asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  await guarded(() => inTransaction(pool, async (client) => {
    const { rowCount } = await client.query('SELECT 1 FROM sach WHERE id = $1 FOR UPDATE', [id]);
    if (!rowCount) throw noBook();
    await client.query('DELETE FROM ban_sach WHERE sach_id = $1', [id]);
    await client.query('DELETE FROM sach WHERE id = $1', [id]);
  }), 'Sách đã có lịch sử mượn hoặc đặt trước nên không xóa được.');
  res.json({ data: { id } });
}));

router.post('/sach/:id/ban-sach', ...staff, express.json(), asyncHandler(async (req, res) => {
  const sachId = parseId(req.params.id);
  const body = readBody(req.body, Object.keys(COPY));
  const maCaBiet = COPY.maCaBiet[1](body.maCaBiet);
  const viTriKe = COPY.viTriKe[1](body.viTriKe);
  const tinhTrang = COPY.tinhTrang[1](body.tinhTrang ?? 'TOT');
  const copy = await guarded(() => inTransaction(pool, async (client) => {
    const { rowCount } = await client.query('SELECT 1 FROM sach WHERE id = $1 FOR UPDATE', [sachId]);
    if (!rowCount) throw noBook();
    const { rows: [row] } = await client.query(`
      INSERT INTO ban_sach (sach_id, ma_ca_biet, vi_tri_ke, tinh_trang, trang_thai)
      VALUES ($1, $2, $3, $4, $5) RETURNING id
    `, [sachId, maCaBiet, viTriKe, tinhTrang, tinhTrang === 'TOT' ? 'RANH' : 'HONG']);
    // Nhan đề đang có người chờ thì bản mới cũng được giữ 48 giờ cho người đầu hàng.
    await giuChoNguoiKeTiep(client, sachId, req.nguoiDung.id);
    return (await client.query(COPY_SELECT, [row.id])).rows[0];
  }));
  res.status(201).json({ data: copy });
}));

router.patch('/ban-sach/:id', ...staff, express.json(), asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const body = readBody(req.body, Object.keys(COPY));
  const pairs = pick(body, COPY);
  const copy = await guarded(() => inTransaction(pool, async (client) => {
    const { rows: [ref] } = await client.query('SELECT sach_id FROM ban_sach WHERE id = $1', [id]);
    if (!ref) throw noCopy();
    await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [ref.sach_id]);
    const { rows: [current] } = await client.query(
      'SELECT tinh_trang, trang_thai FROM ban_sach WHERE id = $1 FOR UPDATE', [id],
    );
    if (!current) throw noCopy();
    if (body.tinhTrang !== undefined && body.tinhTrang !== current.tinh_trang) {
      if (['DANG_MUON', 'GIU_CHO'].includes(current.trang_thai)) {
        throw conflict('BAN_SACH_DANG_LUU_THONG', 'Bản đang được mượn hoặc giữ chỗ nên chưa đổi được tình trạng.');
      }
      pairs.push(['trang_thai', body.tinhTrang === 'TOT' ? 'RANH' : 'HONG']);
    }
    await updateRow(client, 'ban_sach', id, pairs);
    await giuChoNguoiKeTiep(client, ref.sach_id, req.nguoiDung.id);
    return (await client.query(COPY_SELECT, [id])).rows[0];
  }));
  res.json({ data: copy });
}));

router.delete('/ban-sach/:id', ...admin, asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const { rowCount } = await guarded(
    () => pool.query('DELETE FROM ban_sach WHERE id = $1', [id]),
    'Bản sách đã có lịch sử mượn nên không xóa được. Hãy đổi tình trạng sang Hỏng hoặc Mất.',
  );
  if (!rowCount) throw noCopy();
  res.json({ data: { id } });
}));

module.exports = router;
