// Nghiệp vụ hàng đợi đặt trước dùng chung cho trả sách, hủy lượt, phát sách và job 48 giờ.
//   dat_truoc: DANG_CHO → DANG_GIU → DA_NHAN | HET_HAN ; DANG_CHO/DANG_GIU → DA_HUY
//   ban_sach : RANH → GIU_CHO → DANG_MUON | RANH (hết giữ / hủy)
const { pool } = require('../../db');
const { isoUtc, inTransaction, writeLog } = require('../loans/common');

const HOLD_HOURS = 48; // policies.json v1.1.0 · holdHours (yêu cầu của đề)

/** Cột của một lượt đặt; cần alias d (dat_truoc), s (sach), r (ban_doc), b (ban_sach, LEFT JOIN). */
const RESERVATION_COLUMNS = `
  d.id, d.sach_id AS "sachId", s.nhan_de AS "nhanDe", s.tac_gia AS "tacGia",
  d.ban_doc_id AS "banDocId", r.ma_the AS "maThe", r.ho_ten AS "hoTen",
  CASE WHEN d.trang_thai = 'DANG_CHO' THEN (
    SELECT count(*)::int + 1 FROM dat_truoc q
    WHERE q.sach_id = d.sach_id AND q.trang_thai = 'DANG_CHO' AND (q.dat_luc, q.id) < (d.dat_luc, d.id)
  ) ELSE 0 END AS "thuTu",
  d.trang_thai AS "trangThai", ${isoUtc('d.dat_luc')} AS "datLuc", ${isoUtc('d.giu_den_luc')} AS "giuDenLuc",
  d.ban_sach_id AS "banSachId", b.ma_ca_biet AS "maCaBiet", b.vi_tri_ke AS "viTriKe",
  d.trang_thai IN ('DANG_CHO', 'DANG_GIU') AS "coTheHuy"
`;

const RESERVATION_FROM = `
  FROM dat_truoc d
  JOIN sach s ON s.id = d.sach_id
  JOIN ban_doc r ON r.id = d.ban_doc_id
  LEFT JOIN ban_sach b ON b.id = d.ban_sach_id
`;

async function getReservation(db, id) {
  const { rows: [row] } = await db.query(`SELECT ${RESERVATION_COLUMNS} ${RESERVATION_FROM} WHERE d.id = $1`, [id]);
  return row ?? null;
}

/**
 * Giữ một bản cụ thể cho người đứng đầu hàng đợi của nhan đề (nếu có).
 * Người gọi đã khóa `sach` và `ban_sach` tương ứng. Trả về lượt vừa được giữ hoặc null.
 */
async function giuBanChoNguoiDauHang(client, { sachId, banSachId, actorId }) {
  const { rows: [head] } = await client.query(`
    SELECT id, ban_doc_id FROM dat_truoc
    WHERE sach_id = $1 AND trang_thai = 'DANG_CHO'
    ORDER BY dat_luc, id LIMIT 1
    FOR UPDATE
  `, [sachId]);
  if (!head) return null;
  const { rows: [held] } = await client.query(`
    UPDATE dat_truoc SET trang_thai = 'DANG_GIU', ban_sach_id = $2,
           giu_den_luc = date_trunc('second', now()) + $3 * INTERVAL '1 hour'
    WHERE id = $1
    RETURNING id, ban_doc_id, ${isoUtc('giu_den_luc')} AS "giuDenLuc"
  `, [head.id, banSachId, HOLD_HOURS]);
  await client.query(`UPDATE ban_sach SET trang_thai = 'GIU_CHO' WHERE id = $1`, [banSachId]);
  await writeLog(client, { loai: 'GIU_CHO_DAT_TRUOC', banDocId: head.ban_doc_id, banSachId, actorId });
  return held;
}

/**
 * Nhường các bản đang RANH của nhan đề cho những người DANG_CHO kế tiếp.
 * Người gọi đã khóa `sach`. Trả về số lượt vừa được giữ.
 */
async function giuChoNguoiKeTiep(client, sachId, actorId) {
  let count = 0;
  for (;;) {
    const { rows: [copy] } = await client.query(`
      SELECT id FROM ban_sach
      WHERE sach_id = $1 AND tinh_trang = 'TOT' AND trang_thai = 'RANH'
      ORDER BY ma_ca_biet LIMIT 1
      FOR UPDATE
    `, [sachId]);
    if (!copy) return count;
    const held = await giuBanChoNguoiDauHang(client, { sachId, banSachId: copy.id, actorId });
    if (!held) return count;
    count += 1;
  }
}

/** Trả bản đang GIU_CHO về RANH (hoặc HONG nếu bản không còn tốt). */
async function giaiPhongBan(client, banSachId) {
  await client.query(`
    UPDATE ban_sach SET trang_thai = CASE WHEN tinh_trang = 'TOT' THEN 'RANH' ELSE 'HONG' END
    WHERE id = $1 AND trang_thai = 'GIU_CHO'
  `, [banSachId]);
}

/** Tài khoản ghi nhật ký cho thao tác tự động (job, dọn hết hạn): quản trị viên đầu tiên. */
async function systemActor(db) {
  const { rows: [admin] } = await db.query(`
    SELECT id FROM nguoi_dung WHERE vai_tro = 'ADMIN' AND trang_thai = 'HOAT_DONG' ORDER BY id LIMIT 1
  `);
  if (!admin) throw new Error('Cần ít nhất một tài khoản ADMIN để ghi nhật ký hệ thống.');
  return admin.id;
}

/**
 * Dọn các lượt DANG_GIU đã quá `giu_den_luc`: lượt → HET_HAN, bản → RANH rồi nhường người kế tiếp.
 * Mỗi nhan đề một transaction nhỏ, khóa `sach` trước. Idempotent: chạy lại ngay trả hetGiu = 0.
 */
async function donHetHan(db = pool) {
  const { rows: titles } = await db.query(`
    SELECT DISTINCT sach_id FROM dat_truoc
    WHERE trang_thai = 'DANG_GIU' AND giu_den_luc < now()
    ORDER BY sach_id
  `);
  const result = { hetGiu: 0, giuChoMoi: 0 };
  if (!titles.length) return result;
  const actorId = await systemActor(db);
  for (const { sach_id: sachId } of titles) {
    await inTransaction(db, async (client) => {
      await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [sachId]);
      const { rows: expired } = await client.query(`
        SELECT id, ban_doc_id, ban_sach_id FROM dat_truoc
        WHERE sach_id = $1 AND trang_thai = 'DANG_GIU' AND giu_den_luc < now()
        ORDER BY giu_den_luc, id
        FOR UPDATE
      `, [sachId]);
      for (const row of expired) {
        await client.query(`UPDATE dat_truoc SET trang_thai = 'HET_HAN' WHERE id = $1`, [row.id]);
        await client.query('SELECT id FROM ban_sach WHERE id = $1 FOR UPDATE', [row.ban_sach_id]);
        await giaiPhongBan(client, row.ban_sach_id);
        await writeLog(client, {
          loai: 'HET_HAN_GIU_CHO', banDocId: row.ban_doc_id, banSachId: row.ban_sach_id, actorId,
        });
      }
      result.hetGiu += expired.length;
      result.giuChoMoi += await giuChoNguoiKeTiep(client, sachId, actorId);
    });
  }
  return result;
}

module.exports = {
  HOLD_HOURS, RESERVATION_COLUMNS, RESERVATION_FROM, getReservation,
  giuBanChoNguoiDauHang, giuChoNguoiKeTiep, giaiPhongBan, systemActor, donHetHan,
};
