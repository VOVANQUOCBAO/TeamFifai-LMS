-- Truy vấn đối chiếu cho bộ demo. Chạy từng khối trong Supabase SQL Editor.

-- case: counts
SELECT json_build_object(
  'nhanDe', (SELECT count(*) FROM sach),
  'banSach', (SELECT count(*) FROM ban_sach),
  'banDoc', (SELECT count(*) FROM ban_doc),
  'phanLoai', (SELECT count(*) FROM phan_loai),
  'banMoiHong', (SELECT count(*) FROM ban_sach WHERE id::text LIKE '5a%' AND trang_thai = 'HONG'),
  'theMoiHetHan', (SELECT count(*) FROM ban_doc WHERE id::text LIKE '6a%'
    AND han_the < (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date),
  'theMoiKhoa', (SELECT count(*) FROM ban_doc WHERE id::text LIKE '6a%' AND trang_thai = 'KHOA')
) AS expected;

-- case: sach-hot
-- So sánh GET /api/v1/bao-cao/sach-hot với tham số mặc định.
WITH ranked AS (
  SELECT s.id AS "sachId", s.nhan_de AS "nhanDe", s.tac_gia AS "tacGia",
         sum((SELECT count(*) FROM phieu_muon p
              WHERE p.ban_sach_id = b.id
                AND (p.muon_luc AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                  BETWEEN (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date - 89
                      AND (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date))::integer AS "soLuotMuon"
  FROM sach s JOIN ban_sach b ON b.sach_id = s.id
  GROUP BY s.id
)
SELECT json_build_object('data', COALESCE((
  SELECT json_agg(r) FROM (SELECT * FROM ranked WHERE "soLuotMuon" > 0
    ORDER BY "soLuotMuon" DESC, "sachId" LIMIT 10) r
), '[]')) AS expected;

-- case: qua-han
-- So sánh GET /api/v1/bao-cao/qua-han với tham số mặc định.
WITH per_loan AS (
  SELECT p.id, p.han_tra, p.trang_thai, p.tra_luc, s.nhan_de, r.ma_the, r.ho_ten,
         (COALESCE(p.tra_luc, now()) AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
           - (p.han_tra AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS days_late
  FROM phieu_muon p
  JOIN ban_doc r ON r.id = p.ban_doc_id
  JOIN ban_sach b ON b.id = p.ban_sach_id
  JOIN sach s ON s.id = b.sach_id
), stats AS (
  SELECT count(*) AS total, count(CASE WHEN days_late > 0 THEN 1 END) AS late,
         count(CASE WHEN trang_thai = 'DANG_MUON' AND tra_luc IS NULL THEN 1 END) AS open
  FROM per_loan
)
SELECT json_build_object('data', json_build_object(
  'tongPhieu', total, 'soQuaHan', late,
  'tyLeQuaHan', CASE WHEN total = 0 THEN 0 ELSE round(late::numeric / total, 4) END,
  'soDangMuon', open,
  'dsQuaHan', COALESCE((
    SELECT json_agg(json_build_object(
      'phieuMuonId', id, 'nhanDe', nhan_de, 'maThe', ma_the, 'hoTen', ho_ten,
      'hanTra', to_char(han_tra AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
      'soNgayQuaHan', days_late,
      'tienPhatDuKien', CASE WHEN days_late <= 3 THEN days_late * 2000
                           WHEN days_late <= 10 THEN 6000 + (days_late - 3) * 3000
                           ELSE 27000 + (days_late - 10) * 5000 END
    ) ORDER BY days_late DESC, han_tra, id)
    FROM (SELECT * FROM per_loan WHERE days_late > 0 ORDER BY days_late DESC, han_tra, id LIMIT 20) d
  ), '[]')
)) AS expected FROM stats;

-- case: chua-muon
-- So sánh GET /api/v1/bao-cao/chua-muon?page=1&pageSize=2.
WITH never_borrowed AS (
  SELECT s.id AS "sachId", s.nhan_de AS "nhanDe", s.tac_gia AS "tacGia", count(b.id) AS "soBan"
  FROM sach s LEFT JOIN ban_sach b ON b.sach_id = s.id
  LEFT JOIN phieu_muon p ON p.ban_sach_id = b.id
  GROUP BY s.id HAVING count(p.id) = 0
)
SELECT json_build_object(
  'data', COALESCE((SELECT json_agg(n) FROM (SELECT * FROM never_borrowed ORDER BY "sachId" LIMIT 2) n), '[]'),
  'meta', json_build_object('page', 1, 'pageSize', 2, 'total', (SELECT count(*) FROM never_borrowed))
) AS expected;

-- case: tien-phat
-- So sánh GET /api/v1/bao-cao/tien-phat với tham số mặc định.
WITH fines AS (
  SELECT f.so_tien, f.da_thu,
         date_trunc('month', COALESCE(p.tra_luc, p.han_tra) AT TIME ZONE 'Asia/Ho_Chi_Minh') AS month_start
  FROM phat f JOIN phieu_muon p ON p.id = f.phieu_muon_id
), monthly AS (
  SELECT month_start, sum(so_tien) AS amount
  FROM fines GROUP BY month_start ORDER BY month_start DESC LIMIT 24
)
SELECT json_build_object('data', json_build_object(
  'tongPhat', COALESCE(sum(so_tien), 0),
  'daThu', COALESCE(sum(CASE WHEN da_thu THEN so_tien ELSE 0 END), 0),
  'chuaThu', COALESCE(sum(CASE WHEN da_thu THEN 0 ELSE so_tien END), 0),
  'soPhat', count(*),
  'theoThang', COALESCE((
    SELECT json_agg(json_build_object('thang', to_char(month_start, 'YYYY-MM'), 'soTien', amount)
      ORDER BY month_start) FROM monthly
  ), '[]')
)) AS expected FROM fines;
