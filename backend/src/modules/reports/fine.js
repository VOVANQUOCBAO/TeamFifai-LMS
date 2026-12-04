function tinhPhat(soNgay) {
  const days = Math.max(soNgay, 0);
  return Math.min(days, 3) * 2000
    + Math.max(0, Math.min(days - 3, 7)) * 3000
    + Math.max(0, days - 10) * 5000;
}

module.exports = { tinhPhat };
