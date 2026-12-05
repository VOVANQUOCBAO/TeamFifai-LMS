const express = require('express');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { asyncHandler, invalidData } = require('../../shared/http');
const { listOptions, uuidPattern } = require('../../shared/validation');
const { tinhPhat, docBieuPhat } = require('../fines/tinh-phat');
const { giuBanChoNguoiDauHang } = require('../reservations/service');
const {
  conflict, notFound, forbidden, isoUtc, overdueDays, LOAN_COLUMNS, LOAN_FROM,
  toLoan, getLoan, parseBody, parseId, writeLog, readerOf, inTransaction,
} = require('./common');

// Theo contracts/policies.json v1.1.0. Kiểm tra khớp trong test tích hợp.
const LOAN_DURATION_HOURS = 336;
const MAX_RENEWALS = 1;
const RENEW_EXTRA_DAYS = 7;
const OPEN_LOAN_UNIQUE = 'phieu_muon_mo_ban_sach_uk';

const router = express.Router();
const staff = [xacThuc, choPhep('ADMIN', 'THU_THU')];

const copyUnavailable = () => conflict(
  'BAN_SACH_KHONG_SAN_SANG', 'Bản sách không ở trạng thái sẵn sàng cho mượn.',
);
const cannotRenew = (message) => conflict('GIA_HAN_KHONG_DUOC', message);

function parseCreateLoan(body) {
  if (!body || typeof body !== 'object' || Array.isArray(body)) throw invalidData();
  const keys = Object.keys(body).sort();
  if (keys.length !== 2 || keys[0] !== 'banDocId' || keys[1] !== 'banSachId') throw invalidData();
  const { banDocId, banSachId } = body;
  for (const value of [banDocId, banSachId]) {
    if (typeof value !== 'string' || !uuidPattern.test(value)) throw invalidData();
  }
  return { banDocId: banDocId.toLowerCase(), banSachId: banSachId.toLowerCase() };
}

/**
 * Tạo phiếu mượn trong transaction của người gọi. Nguồn duy nhất cho điều kiện mượn,
 * hạn 336 giờ, trạng thái bản và nhật ký; dùng cho POST /phieu-muon và phát sách đặt trước.
 * `chapNhanGiuCho`: cho phép bản đang GIU_CHO (người gọi đã kiểm lượt đặt trước tương ứng).
 */
async function taoPhieuMuon(client, { banDocId, banSachId }, staffId, { chapNhanGiuCho = false } = {}) {
  // Khóa theo thứ tự cố định: bạn đọc trước, bản sách sau.
  const { rows: [reader] } = await client.query(`
    SELECT bd.id, bd.trang_thai, bd.gioi_han_muon, u.trang_thai AS tai_khoan,
           bd.han_the >= (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS the_con_han
    FROM ban_doc bd JOIN nguoi_dung u ON u.id = bd.nguoi_dung_id
    WHERE bd.id = $1
    FOR UPDATE OF bd
  `, [banDocId]);
  if (!reader) throw notFound();

  const { rows: [copy] } = await client.query(`
    SELECT b.id, b.trang_thai, b.tinh_trang
    FROM ban_sach b WHERE b.id = $1
    FOR UPDATE
  `, [banSachId]);
  if (!copy) throw notFound();

  if (reader.trang_thai === 'KHOA' || reader.tai_khoan === 'KHOA') {
    throw conflict('BAN_DOC_BI_KHOA', 'Bạn đọc đang bị khóa.');
  }
  if (!reader.the_con_han) throw conflict('THE_HET_HAN', 'Thẻ bạn đọc đã hết hạn.');

  const { rows: [usage] } = await client.query(`
    SELECT
      (SELECT count(*)::int FROM phieu_muon
        WHERE ban_doc_id = $1 AND trang_thai = 'DANG_MUON' AND tra_luc IS NULL) AS dang_muon,
      (SELECT COALESCE(sum(f.so_tien), 0)::bigint FROM phat f
        JOIN phieu_muon p ON p.id = f.phieu_muon_id
        WHERE p.ban_doc_id = $1 AND f.da_thu = false) AS no_phat
  `, [banDocId]);
  if (Number(usage.no_phat) > 0) throw conflict('CON_NO_PHAT', 'Bạn đọc còn nợ phạt chưa thanh toán.');
  if (usage.dang_muon >= reader.gioi_han_muon) {
    throw conflict('VUOT_GIOI_HAN_MUON', 'Bạn đọc đã đạt giới hạn số cuốn đang mượn.');
  }
  const allowed = chapNhanGiuCho ? ['RANH', 'GIU_CHO'] : ['RANH'];
  if (!allowed.includes(copy.trang_thai) || copy.tinh_trang !== 'TOT') throw copyUnavailable();

  const { rows: [loan] } = await client.query(`
    INSERT INTO phieu_muon (ban_doc_id, ban_sach_id, muon_luc, han_tra, trang_thai)
    VALUES ($1, $2, date_trunc('second', now()),
            date_trunc('second', now()) + $3 * INTERVAL '1 hour', 'DANG_MUON')
    RETURNING id
  `, [banDocId, banSachId, LOAN_DURATION_HOURS]);

  await client.query(`UPDATE ban_sach SET trang_thai = 'DANG_MUON' WHERE id = $1`, [banSachId]);
  await writeLog(client, {
    loai: 'CHO_MUON', banDocId, banSachId, phieuMuonId: loan.id, actorId: staffId,
  });
  return getLoan(client, loan.id, await docBieuPhat(client));
}

async function withUniqueGuard(work) {
  try {
    return await work();
  } catch (error) {
    // Hai yêu cầu đồng thời cùng một bản: ràng buộc DB là lưới an toàn cuối cùng.
    if (error.code === '23505' && error.constraint === OPEN_LOAN_UNIQUE) throw copyUnavailable();
    throw error;
  }
}

router.post('/phieu-muon', ...staff, express.json(), asyncHandler(async (req, res) => {
  const input = parseCreateLoan(req.body);
  const loan = await withUniqueGuard(() => inTransaction(pool, (client) => (
    taoPhieuMuon(client, input, req.nguoiDung.id)
  )));
  res.status(201).json({ data: loan });
}));

const LOAN_FILTERS = ['DANG_MUON', 'DA_TRA', 'QUA_HAN'];

router.get('/phieu-muon', ...staff, asyncHandler(async (req, res) => {
  const { page, pageSize, offset, keyword } = listOptions(req.query);
  const { trangThai, banDocId } = req.query;
  if (trangThai !== undefined && !LOAN_FILTERS.includes(trangThai)) throw invalidData();
  if (banDocId !== undefined && (typeof banDocId !== 'string' || !uuidPattern.test(banDocId))) {
    throw invalidData();
  }
  const where = `
    WHERE ($1::text IS NULL
           OR ($1 = 'QUA_HAN' AND p.trang_thai = 'DANG_MUON' AND ${overdueDays('now()', 'p.han_tra')} > 0)
           OR p.trang_thai = $1)
      AND ($2::text IS NULL OR strpos(lower(r.ma_the), lower($2)) > 0
           OR strpos(lower(r.ho_ten), lower($2)) > 0 OR strpos(lower(b.ma_ca_biet), lower($2)) > 0
           OR strpos(lower(s.nhan_de), lower($2)) > 0)
      AND ($3::uuid IS NULL OR p.ban_doc_id = $3)
  `;
  const params = [trangThai ?? null, keyword, banDocId ?? null];
  const [{ rows: [count] }, { rows }, tiers] = await Promise.all([
    pool.query(`SELECT count(*)::int AS total ${LOAN_FROM} ${where}`, params),
    pool.query(`
      SELECT ${LOAN_COLUMNS} ${LOAN_FROM} ${where}
      ORDER BY p.trang_thai = 'DA_TRA', CASE WHEN p.trang_thai = 'DANG_MUON' THEN p.han_tra END,
               p.tra_luc DESC NULLS LAST, p.id
      LIMIT $4 OFFSET $5
    `, [...params, pageSize, offset]),
    docBieuPhat(pool),
  ]);
  res.json({
    data: rows.map((row) => toLoan(row, tiers, { staff: true })),
    meta: { page, pageSize, total: count.total },
  });
}));

const CONDITIONS = ['TOT', 'HONG', 'MAT'];

router.patch('/phieu-muon/:id/tra', ...staff, express.json(), asyncHandler(async (req, res) => {
  const loanId = parseId(req.params.id);
  const { tinhTrang } = parseBody(req.body, ['tinhTrang']);
  if (tinhTrang !== undefined && !CONDITIONS.includes(tinhTrang)) throw invalidData();

  const result = await inTransaction(pool, async (client) => {
    const { rows: [ref] } = await client.query(`
      SELECT p.ban_doc_id, p.ban_sach_id, b.sach_id
      FROM phieu_muon p JOIN ban_sach b ON b.id = p.ban_sach_id WHERE p.id = $1
    `, [loanId]);
    if (!ref) throw notFound('Không tìm thấy phiếu mượn.');
    await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [ref.sach_id]);
    await client.query('SELECT id FROM ban_doc WHERE id = $1 FOR UPDATE', [ref.ban_doc_id]);
    const { rows: [loan] } = await client.query(
      'SELECT trang_thai FROM phieu_muon WHERE id = $1 FOR UPDATE', [loanId],
    );
    if (loan.trang_thai === 'DA_TRA') throw conflict('PHIEU_DA_TRA', 'Phiếu này đã được trả trước đó.');
    const { rows: [copy] } = await client.query(
      'SELECT tinh_trang FROM ban_sach WHERE id = $1 FOR UPDATE', [ref.ban_sach_id],
    );

    const { rows: [returned] } = await client.query(`
      UPDATE phieu_muon SET tra_luc = date_trunc('second', now()), trang_thai = 'DA_TRA'
      WHERE id = $1
      RETURNING ${overdueDays('tra_luc', 'han_tra')} AS so_ngay
    `, [loanId]);

    let phat = null;
    if (returned.so_ngay > 0) {
      const { soTien, chiTiet } = tinhPhat(returned.so_ngay, await docBieuPhat(client));
      const { rows: [fine] } = await client.query(`
        INSERT INTO phat (phieu_muon_id, so_ngay_qua_han, so_tien, da_thu)
        VALUES ($1, $2, $3, false)
        RETURNING id, so_ngay_qua_han AS "soNgayQuaHan", so_tien AS "soTien", da_thu AS "daThu",
                  ${isoUtc('thu_luc')} AS "thuLuc"
      `, [loanId, returned.so_ngay, soTien]);
      phat = { ...fine, chiTiet };
    }

    const condition = tinhTrang ?? copy.tinh_trang;
    let giuCho = null;
    if (condition === 'TOT') {
      await client.query(`UPDATE ban_sach SET tinh_trang = 'TOT', trang_thai = 'RANH' WHERE id = $1`,
        [ref.ban_sach_id]);
      // Điểm nhấn của đề: bản vừa trả được giữ 48 giờ cho người đứng đầu hàng đợi của nhan đề.
      const held = await giuBanChoNguoiDauHang(client, {
        sachId: ref.sach_id, banSachId: ref.ban_sach_id, actorId: req.nguoiDung.id,
      });
      if (held) {
        const { rows: [who] } = await client.query(
          'SELECT ma_the, ho_ten FROM ban_doc WHERE id = $1', [held.ban_doc_id],
        );
        giuCho = {
          datTruocId: held.id, banDocId: held.ban_doc_id, maThe: who.ma_the, hoTen: who.ho_ten,
          giuDenLuc: held.giuDenLuc,
        };
      }
    } else {
      await client.query(`UPDATE ban_sach SET tinh_trang = $2, trang_thai = 'HONG' WHERE id = $1`,
        [ref.ban_sach_id, condition]);
    }
    await writeLog(client, {
      loai: 'TRA_SACH', banDocId: ref.ban_doc_id, banSachId: ref.ban_sach_id,
      phieuMuonId: loanId, actorId: req.nguoiDung.id,
    });
    const phieu = await getLoan(client, loanId, await docBieuPhat(client), { staff: true });
    return { phieu, phat, giuCho };
  });
  res.json({ data: result });
}));

router.patch('/phieu-muon/:id/gia-han', xacThuc, choPhep('ADMIN', 'THU_THU', 'BAN_DOC'), express.json(),
  asyncHandler(async (req, res) => {
    const loanId = parseId(req.params.id);
    parseBody(req.body);
    const ownReaderId = req.nguoiDung.vaiTro === 'BAN_DOC' ? await readerOf(pool, req.nguoiDung.id) : null;

    const loan = await inTransaction(pool, async (client) => {
      const { rows: [ref] } = await client.query(`
        SELECT p.ban_doc_id, b.sach_id
        FROM phieu_muon p JOIN ban_sach b ON b.id = p.ban_sach_id WHERE p.id = $1
      `, [loanId]);
      if (!ref) throw notFound('Không tìm thấy phiếu mượn.');
      // Bạn đọc chỉ được gia hạn phiếu của chính mình.
      if (ownReaderId && ref.ban_doc_id !== ownReaderId) throw forbidden();

      await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [ref.sach_id]);
      const { rows: [reader] } = await client.query(`
        SELECT bd.trang_thai FROM ban_doc bd WHERE bd.id = $1 FOR UPDATE
      `, [ref.ban_doc_id]);
      const { rows: [state] } = await client.query(`
        SELECT trang_thai, so_lan_gia_han, ${overdueDays('now()', 'han_tra')} > 0 AS qua_han,
               ((han_tra + $2 * INTERVAL '1 day') AT TIME ZONE 'Asia/Ho_Chi_Minh')::date >
                 (SELECT han_the FROM ban_doc WHERE id = $4) AS vuot_han_the,
               EXISTS (SELECT 1 FROM dat_truoc d WHERE d.sach_id = $3
                       AND d.trang_thai IN ('DANG_CHO', 'DANG_GIU')) AS co_dat_truoc
        FROM phieu_muon WHERE id = $1 FOR UPDATE
      `, [loanId, RENEW_EXTRA_DAYS, ref.sach_id, ref.ban_doc_id]);

      // Kiểm lại sau khi đã khóa: trạng thái có thể đổi giữa hai lần đọc.
      if (state.trang_thai === 'DA_TRA') throw cannotRenew('Phiếu đã được trả, không thể gia hạn.');
      if (reader.trang_thai === 'KHOA') throw conflict('BAN_DOC_BI_KHOA', 'Bạn đọc đang bị khóa.');
      if (state.qua_han) throw cannotRenew('Phiếu đã quá hạn, vui lòng trả sách tại thư viện.');
      if (state.so_lan_gia_han >= MAX_RENEWALS) {
        throw cannotRenew(`Phiếu đã gia hạn tối đa ${MAX_RENEWALS} lần.`);
      }
      if (state.co_dat_truoc) throw cannotRenew('Sách đang có bạn đọc khác đặt trước, không thể gia hạn.');
      if (state.vuot_han_the) {
        throw cannotRenew('Thẻ bạn đọc hết hạn trước hạn trả mới, không thể gia hạn.');
      }

      await client.query(`
        UPDATE phieu_muon SET han_tra = han_tra + $2 * INTERVAL '1 day', so_lan_gia_han = so_lan_gia_han + 1
        WHERE id = $1
      `, [loanId, RENEW_EXTRA_DAYS]);
      const { rows: [copy] } = await client.query('SELECT ban_sach_id FROM phieu_muon WHERE id = $1', [loanId]);
      await writeLog(client, {
        loai: 'GIA_HAN', banDocId: ref.ban_doc_id, banSachId: copy.ban_sach_id,
        phieuMuonId: loanId, actorId: req.nguoiDung.id,
      });
      return getLoan(client, loanId, await docBieuPhat(client));
    });
    res.json({ data: loan });
  }));

async function readerLoans(req, res, { openOnly }) {
  const { page, pageSize, offset } = listOptions(req.query);
  if (req.query.tuKhoa !== undefined) throw invalidData();
  // Định danh lấy từ JWT, không nhận banDocId từ app.
  const readerId = await readerOf(pool, req.nguoiDung.id);
  const where = `WHERE p.ban_doc_id = $1 ${openOnly ? `AND p.trang_thai = 'DANG_MUON' AND p.tra_luc IS NULL` : ''}`;
  const [{ rows: [count] }, { rows }, tiers] = await Promise.all([
    pool.query(`SELECT count(*)::int AS total FROM phieu_muon p ${where}`, [readerId]),
    pool.query(`
      SELECT ${LOAN_COLUMNS} ${LOAN_FROM} ${where}
      ORDER BY p.muon_luc DESC, p.id LIMIT $2 OFFSET $3
    `, [readerId, pageSize, offset]),
    docBieuPhat(pool),
  ]);
  res.json({ data: rows.map((row) => toLoan(row, tiers)), meta: { page, pageSize, total: count.total } });
}

router.get('/ban-doc/toi/dang-muon', xacThuc, choPhep('BAN_DOC'),
  asyncHandler((req, res) => readerLoans(req, res, { openOnly: true })));

router.get('/ban-doc/toi/lich-su', xacThuc, choPhep('BAN_DOC'),
  asyncHandler((req, res) => readerLoans(req, res, { openOnly: false })));

module.exports = router;
module.exports.LOAN_DURATION_HOURS = LOAN_DURATION_HOURS;
module.exports.MAX_RENEWALS = MAX_RENEWALS;
module.exports.RENEW_EXTRA_DAYS = RENEW_EXTRA_DAYS;
module.exports.taoPhieuMuon = taoPhieuMuon;
module.exports.withUniqueGuard = withUniqueGuard;
