// Phân loại sách: mọi vai trò được xem (để lọc), chỉ ADMIN được thêm, sửa, xóa.
const express = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler } = require('../../shared/http');
const { readBody, text, pick, updateRow, guarded } = require('../../shared/fields');
const { notFound, parseId } = require('../loans/common');

const router = express.Router();
const admin = [xacThuc, choPhep('ADMIN')];

const SELECT = `
  SELECT l.id, l.ma, l.ten, (SELECT count(*)::int FROM sach s WHERE s.phan_loai_id = l.id) AS "soNhanDe"
  FROM phan_loai l
`;
const FIELDS = { ma: ['ma', (v) => text(v, 20).toUpperCase()], ten: ['ten', (v) => text(v, 100)] };
const find = async (id) => (await pool.query(`${SELECT} WHERE l.id = $1`, [id])).rows[0];

router.get('/phan-loai', xacThuc, choPhep('ADMIN', 'THU_THU', 'BAN_DOC'), asyncHandler(async (req, res) => {
  const { rows } = await pool.query(`${SELECT} ORDER BY l.ten, l.id`);
  res.json({ data: rows });
}));

router.post('/phan-loai', ...admin, express.json(), asyncHandler(async (req, res) => {
  const body = readBody(req.body, Object.keys(FIELDS));
  const values = [FIELDS.ma[1](body.ma), FIELDS.ten[1](body.ten)];
  const { rows: [row] } = await guarded(() => pool.query(
    'INSERT INTO phan_loai (ma, ten) VALUES ($1, $2) RETURNING id', values,
  ));
  res.status(201).json({ data: await find(row.id) });
}));

router.patch('/phan-loai/:id', ...admin, express.json(), asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const pairs = pick(readBody(req.body, Object.keys(FIELDS)), FIELDS);
  if (!await guarded(() => updateRow(pool, 'phan_loai', id, pairs))) throw notFound('Không tìm thấy phân loại.');
  res.json({ data: await find(id) });
}));

router.delete('/phan-loai/:id', ...admin, asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const { rowCount } = await guarded(
    () => pool.query('DELETE FROM phan_loai WHERE id = $1', [id]),
    'Phân loại đang có sách nên không xóa được.',
  );
  if (!rowCount) throw notFound('Không tìm thấy phân loại.');
  res.json({ data: { id } });
}));

module.exports = router;
