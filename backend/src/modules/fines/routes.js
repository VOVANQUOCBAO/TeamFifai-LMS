// Khoản phạt: thủ thư xem/thu, bạn đọc xem nợ của mình. Không xóa, không sửa số tiền.
const express = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const { listOptions, uuidPattern } = require('../../shared/validation');
const {
  conflict, notFound, isoUtc, parseBody, parseId, writeLog, readerOf, inTransaction,
} = require('../loans/common');

const router = express.Router();
const staff = [xacThuc, choPhep('ADMIN', 'THU_THU')];

const FINE_COLUMNS = `
  f.id, f.phieu_muon_id AS "phieuMuonId", p.ban_doc_id AS "banDocId", r.ma_the AS "maThe",
  r.ho_ten AS "hoTen", s.nhan_de AS "nhanDe", b.ma_ca_biet AS "maCaBiet",
  f.so_ngay_qua_han AS "soNgayQuaHan", f.so_tien AS "soTien", f.da_thu AS "daThu",
  ${isoUtc('f.thu_luc')} AS "thuLuc", ${isoUtc('p.han_tra')} AS "hanTra", ${isoUtc('p.tra_luc')} AS "traLuc"
`;
const FINE_FROM = `
  FROM phat f
  JOIN phieu_muon p ON p.id = f.phieu_muon_id
  JOIN ban_sach b ON b.id = p.ban_sach_id
  JOIN sach s ON s.id = b.sach_id
  JOIN ban_doc r ON r.id = p.ban_doc_id
`;
const ORDER = 'ORDER BY f.da_thu, p.tra_luc DESC NULLS LAST, f.id';

async function listFines(where, params, { page, pageSize, offset }) {
  const n = params.length;
  const [{ rows: [count] }, { rows }] = await Promise.all([
    pool.query(`SELECT count(*)::int AS total ${FINE_FROM} ${where}`, params),
    pool.query(`SELECT ${FINE_COLUMNS} ${FINE_FROM} ${where} ${ORDER} LIMIT $${n + 1} OFFSET $${n + 2}`,
      [...params, pageSize, offset]),
  ]);
  return { data: rows, meta: { page, pageSize, total: count.total } };
}

function parseBool(value) {
  if (value === undefined) return null;
  if (value === 'true') return true;
  if (value === 'false') return false;
  throw invalidData();
}

router.get('/phat', ...staff, asyncHandler(async (req, res) => {
  const options = listOptions(req.query);
  const daThu = parseBool(req.query.daThu);
  const { banDocId } = req.query;
  if (banDocId !== undefined && (typeof banDocId !== 'string' || !uuidPattern.test(banDocId))) {
    throw invalidData();
  }
  const where = `
    WHERE ($1::boolean IS NULL OR f.da_thu = $1)
      AND ($2::uuid IS NULL OR p.ban_doc_id = $2)
      AND ($3::text IS NULL OR strpos(lower(r.ma_the), lower($3)) > 0
           OR strpos(lower(r.ho_ten), lower($3)) > 0 OR strpos(lower(s.nhan_de), lower($3)) > 0)
  `;
  res.json(await listFines(where, [daThu, banDocId ?? null, options.keyword], options));
}));

router.patch('/phat/:id/thu', ...staff, express.json(), asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  parseBody(req.body);
  await inTransaction(pool, async (client) => {
    const { rows: [fine] } = await client.query(`
      SELECT f.da_thu, p.id AS phieu_muon_id, p.ban_doc_id, p.ban_sach_id
      FROM phat f JOIN phieu_muon p ON p.id = f.phieu_muon_id
      WHERE f.id = $1 FOR UPDATE OF f
    `, [id]);
    if (!fine) throw notFound('Không tìm thấy khoản phạt.');
    if (fine.da_thu) throw conflict('PHAT_DA_THU', 'Khoản phạt này đã được thu trước đó.');
    await client.query(
      `UPDATE phat SET da_thu = true, thu_luc = date_trunc('second', now()) WHERE id = $1`, [id],
    );
    await writeLog(client, {
      loai: 'THU_PHAT', banDocId: fine.ban_doc_id, banSachId: fine.ban_sach_id,
      phieuMuonId: fine.phieu_muon_id, actorId: req.nguoiDung.id,
    });
  });
  const { rows: [fine] } = await pool.query(`SELECT ${FINE_COLUMNS} ${FINE_FROM} WHERE f.id = $1`, [id]);
  res.json({ data: fine });
}));

router.get('/ban-doc/toi/phat', xacThuc, choPhep('BAN_DOC'), asyncHandler(async (req, res) => {
  const options = listOptions(req.query);
  if (req.query.tuKhoa !== undefined) throw invalidData();
  const readerId = await readerOf(pool, req.nguoiDung.id);
  res.json(await listFines('WHERE p.ban_doc_id = $1', [readerId], options));
}));

module.exports = router;
