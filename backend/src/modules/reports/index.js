const { Router } = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const { listOptions } = require('../../shared/validation');
const { tinhPhat } = require('./fine');

const router = Router();
const staff = [xacThuc, choPhep('ADMIN', 'THU_THU')];

function parseDate(value) {
  if (value === undefined) return null;
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)
      || value.startsWith('0000-')) throw invalidData();
  const instant = new Date(value);
  if (!Number.isFinite(instant.getTime()) || instant.toISOString().slice(0, 10) !== value) {
    throw invalidData();
  }
  return value;
}

function dateRange({ tu, den }) {
  const from = parseDate(tu);
  const to = parseDate(den);
  if (from && to && from > to) throw invalidData();
  return [from, to];
}

router.get('/bao-cao/sach-hot', ...staff, asyncHandler(async (req, res) => {
  const range = dateRange(req.query);
  const limit = Number(req.query.gioiHan ?? 10);
  if (req.query.gioiHan !== undefined
      && (typeof req.query.gioiHan !== 'string' || !/^\d+$/.test(req.query.gioiHan)
        || limit < 1 || limit > 50)) throw invalidData();
  const { rows } = await pool.query(`
    WITH bounds AS (
      SELECT COALESCE($2::date, (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date) AS until_day
    )
    SELECT s.id AS "sachId", s.nhan_de AS "nhanDe", s.tac_gia AS "tacGia",
           count(*)::integer AS "soLuotMuon"
    FROM phieu_muon p JOIN ban_sach b ON b.id = p.ban_sach_id
    JOIN sach s ON s.id = b.sach_id
    CROSS JOIN bounds
    WHERE p.muon_luc >= (COALESCE($1::date, until_day - 89)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
      AND p.muon_luc < ((until_day + 1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh')
    GROUP BY s.id
    ORDER BY count(*) DESC, s.id
    LIMIT $3
  `, [...range, limit]);
  res.json({ data: rows });
}));

router.get('/bao-cao/qua-han', ...staff, asyncHandler(async (req, res) => {
  const { rows: [result] } = await pool.query(`
    WITH loans AS (
      SELECT p.*,
             greatest(0, (COALESCE(p.tra_luc, now()) AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                         - (p.han_tra AT TIME ZONE 'Asia/Ho_Chi_Minh')::date) AS overdue_days
      FROM phieu_muon p
      WHERE ($1::date IS NULL OR p.muon_luc >= ($1::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh'))
        AND ($2::date IS NULL OR p.muon_luc < (($2::date + 1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh'))
    ), details AS (
      SELECT p.id AS "phieuMuonId", s.nhan_de AS "nhanDe", r.ma_the AS "maThe",
             r.ho_ten AS "hoTen", p.han_tra AS "hanTra", p.overdue_days AS "soNgayQuaHan"
      FROM loans p JOIN ban_sach b ON b.id = p.ban_sach_id
      JOIN sach s ON s.id = b.sach_id JOIN ban_doc r ON r.id = p.ban_doc_id
      WHERE p.overdue_days > 0
      ORDER BY p.overdue_days DESC, p.han_tra, p.id
      LIMIT 20
    )
    SELECT count(*)::integer AS "tongPhieu",
           count(*) FILTER (WHERE overdue_days > 0)::integer AS "soQuaHan",
           COALESCE(round(count(*) FILTER (WHERE overdue_days > 0)::numeric
                          / NULLIF(count(*), 0), 4), 0)::float8 AS "tyLeQuaHan",
           count(*) FILTER (WHERE trang_thai = 'DANG_MUON' AND tra_luc IS NULL)::integer AS "soDangMuon",
           (SELECT COALESCE(json_agg(details ORDER BY "soNgayQuaHan" DESC, "hanTra", "phieuMuonId"),
                            '[]'::json) FROM details) AS "dsQuaHan"
    FROM loans
  `, dateRange(req.query));
  result.dsQuaHan = result.dsQuaHan.map((loan) => ({
    ...loan,
    hanTra: new Date(loan.hanTra).toISOString().replace(/\.\d{3}Z$/, 'Z'), // quy ước chung: UTC không mili-giây
    tienPhatDuKien: tinhPhat(loan.soNgayQuaHan),
  }));
  res.json({ data: result });
}));

router.get('/bao-cao/chua-muon', ...staff, asyncHandler(async (req, res) => {
  const { page, pageSize, offset } = listOptions(req.query);
  const { rows: [result] } = await pool.query(`
    WITH unread AS (
      SELECT s.id, s.nhan_de, s.tac_gia FROM sach s
      WHERE NOT EXISTS (
        SELECT 1 FROM ban_sach b JOIN phieu_muon p ON p.ban_sach_id = b.id
        WHERE b.sach_id = s.id
      )
    ), paged AS (
      SELECT id AS "sachId", nhan_de AS "nhanDe", tac_gia AS "tacGia",
             (SELECT count(*) FROM ban_sach b WHERE b.sach_id = unread.id) AS "soBan"
      FROM unread ORDER BY id LIMIT $1 OFFSET $2
    )
    SELECT COALESCE(json_agg(paged ORDER BY "sachId"), '[]'::json) AS data,
           (SELECT count(*)::integer FROM unread) AS total
    FROM paged
  `, [pageSize, offset]);
  res.json({ data: result.data, meta: { page, pageSize, total: result.total } });
}));

router.get('/bao-cao/tien-phat', ...staff, asyncHandler(async (req, res) => {
  const { rows: [result] } = await pool.query(`
    WITH dated AS (
      SELECT f.so_tien, f.da_thu,
             (COALESCE(p.tra_luc, p.han_tra) AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS fine_day
      FROM phat f JOIN phieu_muon p ON p.id = f.phieu_muon_id
    ), filtered AS (
      SELECT * FROM dated
      WHERE ($1::date IS NULL OR fine_day >= $1) AND ($2::date IS NULL OR fine_day <= $2)
    ), months AS (
      SELECT to_char(fine_day, 'YYYY-MM') AS thang, sum(so_tien) AS "soTien"
      FROM filtered GROUP BY 1 ORDER BY 1 DESC LIMIT 24
    )
    SELECT COALESCE(sum(so_tien), 0) AS "tongPhat",
           COALESCE(sum(so_tien) FILTER (WHERE da_thu), 0) AS "daThu",
           COALESCE(sum(so_tien) FILTER (WHERE NOT da_thu), 0) AS "chuaThu",
           count(*)::integer AS "soPhat",
           (SELECT COALESCE(json_agg(months ORDER BY thang), '[]'::json) FROM months) AS "theoThang"
    FROM filtered
  `, dateRange(req.query));
  const { tongPhat, daThu, chuaThu, ...counts } = result;
  res.json({ data: { tongPhat: Number(tongPhat), daThu: Number(daThu), chuaThu: Number(chuaThu), ...counts } });
}));

module.exports = router;
