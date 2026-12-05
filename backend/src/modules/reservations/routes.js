// Đặt trước THEO NHAN ĐỀ (sach), hàng đợi FIFO theo (dat_luc, id), giữ bản 48 giờ, phát sách.
const express = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const { listOptions, uuidPattern } = require('../../shared/validation');
const {
  conflict, notFound, forbidden, parseBody, parseId, writeLog, readerOf, inTransaction,
} = require('../loans/common');
const { taoPhieuMuon, withUniqueGuard } = require('../loans');
const {
  RESERVATION_COLUMNS, RESERVATION_FROM, getReservation, giaiPhongBan, giuChoNguoiKeTiep, donHetHan,
} = require('./service');

const router = express.Router();
const staffRoles = ['ADMIN', 'THU_THU'];
const ACTIVE = ['DANG_CHO', 'DANG_GIU'];
const STATUSES = ['DANG_CHO', 'DANG_GIU', 'DA_NHAN', 'DA_HUY', 'HET_HAN'];

const finished = () => conflict(
  'DAT_TRUOC_DA_HUY', 'Lượt đặt trước đã kết thúc (đã hủy hoặc đã nhận sách).',
);

/** Danh sách lượt đặt: lượt đang giữ trước, rồi đang chờ, rồi lịch sử. */
const ORDER = `
  ORDER BY CASE d.trang_thai WHEN 'DANG_GIU' THEN 0 WHEN 'DANG_CHO' THEN 1 ELSE 2 END,
           CASE WHEN d.trang_thai IN ('DANG_CHO', 'DANG_GIU') THEN d.dat_luc END,
           d.dat_luc DESC, d.id
`;

async function listReservations(where, params, { page, pageSize, offset }) {
  const n = params.length;
  const [{ rows: [count] }, { rows }] = await Promise.all([
    pool.query(`SELECT count(*)::int AS total ${RESERVATION_FROM} ${where}`, params),
    pool.query(`
      SELECT ${RESERVATION_COLUMNS} ${RESERVATION_FROM} ${where} ${ORDER}
      LIMIT $${n + 1} OFFSET $${n + 2}
    `, [...params, pageSize, offset]),
  ]);
  return { data: rows, meta: { page, pageSize, total: count.total } };
}

router.post('/dat-truoc', xacThuc, choPhep('BAN_DOC'), express.json(), asyncHandler(async (req, res) => {
  const { sachId } = parseBody(req.body, ['sachId']);
  if (typeof sachId !== 'string' || !uuidPattern.test(sachId)) throw invalidData();
  const readerId = await readerOf(pool, req.nguoiDung.id);

  const id = await inTransaction(pool, async (client) => {
    // Khóa nhan đề: mọi thao tác trên hàng đợi của nhan đề này xếp hàng tại đây.
    const { rows: [book] } = await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [sachId]);
    if (!book) throw notFound('Không tìm thấy sách.');
    const { rows: [reader] } = await client.query(`
      SELECT bd.trang_thai, u.trang_thai AS tai_khoan,
             bd.han_the >= (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS the_con_han
      FROM ban_doc bd JOIN nguoi_dung u ON u.id = bd.nguoi_dung_id
      WHERE bd.id = $1 FOR UPDATE OF bd
    `, [readerId]);

    const { rows: [state] } = await client.query(`
      SELECT
        (SELECT count(*)::int FROM ban_sach
          WHERE sach_id = $1 AND tinh_trang = 'TOT' AND trang_thai = 'RANH') AS ban_ranh,
        EXISTS (SELECT 1 FROM dat_truoc WHERE sach_id = $1 AND ban_doc_id = $2
                AND trang_thai IN ('DANG_CHO', 'DANG_GIU')) AS da_dat
    `, [sachId, readerId]);
    if (state.ban_ranh > 0) {
      throw conflict('SACH_CON_BAN_RANH', 'Sách còn bản rảnh, bạn có thể đến thư viện mượn ngay, không cần đặt trước.');
    }
    if (reader.trang_thai === 'KHOA' || reader.tai_khoan === 'KHOA') {
      throw conflict('BAN_DOC_BI_KHOA', 'Bạn đọc đang bị khóa.');
    }
    if (!reader.the_con_han) throw conflict('THE_HET_HAN', 'Thẻ bạn đọc đã hết hạn.');
    if (state.da_dat) throw conflict('DA_CO_DAT_TRUOC', 'Bạn đã có một lượt đặt trước cho nhan đề này.');

    // clock_timestamp(): lấy giờ SAU khi đã có khóa, nên thứ tự hàng đợi đúng thứ tự vào hàng.
    const { rows: [created] } = await client.query(`
      INSERT INTO dat_truoc (sach_id, ban_doc_id, dat_luc, trang_thai)
      VALUES ($1, $2, clock_timestamp(), 'DANG_CHO')
      RETURNING id
    `, [sachId, readerId]);
    await writeLog(client, { loai: 'DAT_TRUOC', banDocId: readerId, actorId: req.nguoiDung.id });
    return created.id;
  });
  res.status(201).json({ data: await getReservation(pool, id) });
}));

router.get('/dat-truoc/cua-toi', xacThuc, choPhep('BAN_DOC'), asyncHandler(async (req, res) => {
  const options = listOptions(req.query);
  if (req.query.tuKhoa !== undefined) throw invalidData();
  const readerId = await readerOf(pool, req.nguoiDung.id);
  await donHetHan(); // lazy sweep: vị trí và trạng thái luôn đúng dù job chưa kịp chạy
  res.json(await listReservations('WHERE d.ban_doc_id = $1', [readerId], options));
}));

router.get('/dat-truoc', xacThuc, choPhep(...staffRoles), asyncHandler(async (req, res) => {
  const options = listOptions(req.query);
  const { sachId, trangThai } = req.query;
  if (sachId !== undefined && (typeof sachId !== 'string' || !uuidPattern.test(sachId))) throw invalidData();
  if (trangThai !== undefined && !STATUSES.includes(trangThai)) throw invalidData();
  await donHetHan();
  const where = `
    WHERE ($1::uuid IS NULL OR d.sach_id = $1)
      AND (($2::text IS NULL AND d.trang_thai IN ('DANG_CHO', 'DANG_GIU')) OR d.trang_thai = $2)
      AND ($3::text IS NULL OR strpos(lower(s.nhan_de), lower($3)) > 0
           OR strpos(lower(r.ma_the), lower($3)) > 0 OR strpos(lower(r.ho_ten), lower($3)) > 0)
  `;
  res.json(await listReservations(where, [sachId ?? null, trangThai ?? null, options.keyword], options));
}));

router.delete('/dat-truoc/:id', xacThuc, choPhep(...staffRoles, 'BAN_DOC'), express.json(),
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    parseBody(req.body);
    const ownReaderId = req.nguoiDung.vaiTro === 'BAN_DOC' ? await readerOf(pool, req.nguoiDung.id) : null;

    await inTransaction(pool, async (client) => {
      const { rows: [ref] } = await client.query(
        'SELECT sach_id, ban_doc_id FROM dat_truoc WHERE id = $1', [id],
      );
      if (!ref) throw notFound('Không tìm thấy lượt đặt trước.');
      if (ownReaderId && ref.ban_doc_id !== ownReaderId) throw forbidden();
      await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [ref.sach_id]);
      const { rows: [current] } = await client.query(
        'SELECT trang_thai, ban_sach_id FROM dat_truoc WHERE id = $1 FOR UPDATE', [id],
      );
      if (!ACTIVE.includes(current.trang_thai)) throw finished();

      await client.query(`UPDATE dat_truoc SET trang_thai = 'DA_HUY' WHERE id = $1`, [id]);
      await writeLog(client, {
        loai: 'HUY_DAT_TRUOC', banDocId: ref.ban_doc_id, banSachId: current.ban_sach_id,
        actorId: req.nguoiDung.id,
      });
      if (current.trang_thai === 'DANG_GIU') {
        // Bản đang giữ được nhường ngay cho người kế tiếp, không để trống.
        await client.query('SELECT id FROM ban_sach WHERE id = $1 FOR UPDATE', [current.ban_sach_id]);
        await giaiPhongBan(client, current.ban_sach_id);
        await giuChoNguoiKeTiep(client, ref.sach_id, req.nguoiDung.id);
      }
    });
    res.json({ data: await getReservation(pool, id) });
  }));

router.post('/dat-truoc/:id/nhan', xacThuc, choPhep(...staffRoles), express.json(),
  asyncHandler(async (req, res) => {
    const id = parseId(req.params.id);
    parseBody(req.body);
    await donHetHan();

    const phieuMuon = await withUniqueGuard(() => inTransaction(pool, async (client) => {
      const { rows: [ref] } = await client.query(
        'SELECT sach_id, ban_doc_id FROM dat_truoc WHERE id = $1', [id],
      );
      if (!ref) throw notFound('Không tìm thấy lượt đặt trước.');
      await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [ref.sach_id]);
      await client.query('SELECT id FROM ban_doc WHERE id = $1 FOR UPDATE', [ref.ban_doc_id]);
      const { rows: [current] } = await client.query(`
        SELECT trang_thai, ban_sach_id, giu_den_luc < now() AS het_gio
        FROM dat_truoc WHERE id = $1 FOR UPDATE
      `, [id]);
      if (current.trang_thai === 'DANG_CHO') {
        throw conflict('DAT_TRUOC_CHUA_GIU', 'Chưa tới lượt: chưa có bản sách nào được giữ cho bạn đọc này.');
      }
      if (current.trang_thai === 'HET_HAN' || (current.trang_thai === 'DANG_GIU' && current.het_gio)) {
        throw conflict('DAT_TRUOC_HET_HAN', 'Lượt giữ sách đã quá 48 giờ và đã hết hạn.');
      }
      if (current.trang_thai !== 'DANG_GIU') throw finished();

      // Kiểm lại điều kiện mượn tại quầy bằng đúng hàm của POST /phieu-muon. Lỗi → rollback,
      // lượt vẫn DANG_GIU để thủ thư có thể hủy và nhường người kế tiếp.
      const loan = await taoPhieuMuon(client, {
        banDocId: ref.ban_doc_id, banSachId: current.ban_sach_id,
      }, req.nguoiDung.id, { chapNhanGiuCho: true });
      await client.query(`UPDATE dat_truoc SET trang_thai = 'DA_NHAN' WHERE id = $1`, [id]);
      await writeLog(client, {
        loai: 'PHAT_SACH_DAT_TRUOC', banDocId: ref.ban_doc_id, banSachId: current.ban_sach_id,
        phieuMuonId: loan.id, actorId: req.nguoiDung.id,
      });
      return loan;
    }));
    res.status(201).json({ data: { phieuMuon, datTruoc: await getReservation(pool, id) } });
  }));

module.exports = router;
