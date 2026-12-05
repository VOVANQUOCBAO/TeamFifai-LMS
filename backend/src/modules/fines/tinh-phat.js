// Nguồn duy nhất của công thức phạt bậc thang lũy tiến (policies.json v1.1.0 · fineTiers).
// Ngày quá hạn thứ n tính theo bậc chứa n: 12 ngày = 3×2.000 + 7×3.000 + 2×5.000 = 37.000đ.

/** Bậc mặc định, trùng dữ liệu bảng bieu_phat trong seed.sql. */
const DEFAULT_TIERS = Object.freeze([
  Object.freeze({ tu: 1, den: 3, tienMoiNgay: 2000 }),
  Object.freeze({ tu: 4, den: 10, tienMoiNgay: 3000 }),
  Object.freeze({ tu: 11, den: null, tienMoiNgay: 5000 }),
]);

/**
 * Tính tiền phạt cho `soNgay` ngày quá hạn.
 * @returns {{ soTien: number, chiTiet: { tu: number, den: number, soNgay: number, tien: number }[] }}
 */
function tinhPhat(soNgay, tiers = DEFAULT_TIERS) {
  const days = Number.isInteger(soNgay) && soNgay > 0 ? soNgay : 0;
  const chiTiet = [];
  let soTien = 0;
  for (const tier of [...tiers].sort((a, b) => a.tu - b.tu)) {
    if (days < tier.tu) break;
    const last = tier.den == null ? days : Math.min(days, tier.den);
    const count = last - tier.tu + 1;
    if (count <= 0) continue;
    const tien = count * tier.tienMoiNgay;
    chiTiet.push({ tu: tier.tu, den: last, soNgay: count, tien });
    soTien += tien;
  }
  return { soTien, chiTiet };
}

/** Đọc biểu phạt từ bảng bieu_phat; bảng trống thì dùng bậc mặc định. */
async function docBieuPhat(db) {
  const { rows } = await db.query(`
    SELECT so_ngay_tu AS tu, so_ngay_den AS den, tien_moi_ngay AS "tienMoiNgay"
    FROM bieu_phat ORDER BY so_ngay_tu
  `);
  return rows.length ? rows : DEFAULT_TIERS;
}

module.exports = { DEFAULT_TIERS, tinhPhat, docBieuPhat };
