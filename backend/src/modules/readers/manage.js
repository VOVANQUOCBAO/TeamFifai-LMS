// Quản lý bạn đọc (chỉ ADMIN): mỗi bạn đọc có một tài khoản BAN_DOC để đăng nhập app Flutter.
const express = require('express');
const bcrypt = require('bcrypt');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const { readBody, text, integer, oneOf, date, pick, updateRow, guarded } = require('../../shared/fields');
const { notFound, parseId, inTransaction } = require('../loans/common');
const { findReader } = require('./routes');

const router = express.Router();
const admin = [xacThuc, choPhep('ADMIN')];
const noReader = () => notFound('Không tìm thấy bạn đọc.');

const READER = {
  maThe: ['ma_the', (v) => text(v, 30).toUpperCase()],
  hoTen: ['ho_ten', (v) => text(v, 100)],
  lopKhoa: ['lop_khoa', (v) => text(v, 100)],
  hanThe: ['han_the', date],
  gioiHanMuon: ['gioi_han_muon', (v) => integer(v, 1, 20)],
  trangThai: ['trang_thai', (v) => oneOf(v, ['BINH_THUONG', 'KHOA'])],
};

function email(value) {
  const result = text(value, 254).toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(result)) throw invalidData();
  return result;
}

/** bcrypt chỉ dùng 72 byte đầu nên mật khẩu dài hơn bị từ chối thay vì bị cắt. */
function password(value) {
  if (typeof value !== 'string' || value.length < 8 || Buffer.byteLength(value, 'utf8') > 72) throw invalidData();
  return value;
}

router.post('/ban-doc', ...admin, express.json(), asyncHandler(async (req, res) => {
  const body = readBody(req.body, [...Object.keys(READER), 'email', 'matKhau']);
  for (const key of ['maThe', 'hoTen', 'lopKhoa', 'hanThe']) if (body[key] === undefined) throw invalidData();
  const pairs = pick({ gioiHanMuon: 3, trangThai: 'BINH_THUONG', ...body }, READER);
  const account = email(body.email);
  const hash = await bcrypt.hash(password(body.matKhau), 10);
  const id = await guarded(() => inTransaction(pool, async (client) => {
    const { rows: [user] } = await client.query(`
      INSERT INTO nguoi_dung (email, mat_khau_hash, ho_ten, vai_tro, trang_thai)
      VALUES ($1, $2, $3, 'BAN_DOC', 'HOAT_DONG') RETURNING id
    `, [account, hash, text(body.hoTen, 100)]);
    const { rows: [reader] } = await client.query(`
      INSERT INTO ban_doc (nguoi_dung_id, ${pairs.map(([column]) => column).join(', ')})
      VALUES ($1, ${pairs.map((_, i) => `$${i + 2}`).join(', ')}) RETURNING id
    `, [user.id, ...pairs.map(([, value]) => value)]);
    return reader.id;
  }));
  res.status(201).json({ data: await findReader(id) });
}));

router.patch('/ban-doc/:id', ...admin, express.json(), asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const body = readBody(req.body, Object.keys(READER));
  const pairs = pick(body, READER);
  await guarded(() => inTransaction(pool, async (client) => {
    if (!await updateRow(client, 'ban_doc', id, pairs)) throw noReader();
    if (body.hoTen !== undefined) {
      await client.query(`
        UPDATE nguoi_dung SET ho_ten = b.ho_ten FROM ban_doc b WHERE b.id = $1 AND nguoi_dung.id = b.nguoi_dung_id
      `, [id]);
    }
  }));
  res.json({ data: await findReader(id) });
}));

router.delete('/ban-doc/:id', ...admin, asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  await guarded(() => inTransaction(pool, async (client) => {
    const { rows: [reader] } = await client.query(
      'DELETE FROM ban_doc WHERE id = $1 RETURNING nguoi_dung_id', [id],
    );
    if (!reader) throw noReader();
    await client.query('DELETE FROM nguoi_dung WHERE id = $1', [reader.nguoi_dung_id]);
  }), 'Bạn đọc đã có lịch sử mượn hoặc đặt trước nên không xóa được. Hãy khóa thẻ thay vì xóa.');
  res.json({ data: { id } });
}));

module.exports = router;
