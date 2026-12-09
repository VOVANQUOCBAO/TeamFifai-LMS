// Tích hợp tuần 13 (Người 2): công thức phạt chỉ còn một nguồn ở fines/tinh-phat.js.
// Giữ nguyên chữ ký cũ tinhPhat(soNgay) → số tiền để báo cáo của Người 1 không phải đổi.
const { tinhPhat: tinhPhatChiTiet } = require('../fines/tinh-phat');

function tinhPhat(soNgay) {
  return tinhPhatChiTiet(soNgay).soTien;
}

module.exports = { tinhPhat };
