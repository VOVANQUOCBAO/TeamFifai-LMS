// Job hệ thống: dọn lượt giữ quá 48 giờ. GitHub Actions gọi mỗi 10 phút (.github/workflows/job-thu-vien.yml).
// Xác thực bằng header x-job-secret so với biến môi trường JOB_SECRET, không dùng JWT, không log secret.
const { createHash, timingSafeEqual } = require('node:crypto');
const express = require('express');
const { ApiError, asyncHandler } = require('../../shared/http');
const { parseBody } = require('../loans/common');
const { donHetHan } = require('../reservations/service');

const router = express.Router();

const digest = (value) => createHash('sha256').update(value, 'utf8').digest();

function secretMatches(given) {
  const expected = process.env.JOB_SECRET;
  if (!expected || expected.length < 16 || typeof given !== 'string' || !given) return false;
  return timingSafeEqual(digest(given), digest(expected));
}

router.post('/internal/jobs/thu-vien', express.json(), asyncHandler(async (req, res) => {
  if (!secretMatches(req.get('x-job-secret'))) {
    throw new ApiError(401, 'JOB_SECRET_KHONG_HOP_LE', 'Thiếu hoặc sai x-job-secret.');
  }
  parseBody(req.body);
  const { hetGiu, giuChoMoi } = await donHetHan();
  res.json({ data: { hetGiu, giuChoMoi, luc: new Date().toISOString().replace(/\.\d{3}Z$/, 'Z') } });
}));

module.exports = router;
