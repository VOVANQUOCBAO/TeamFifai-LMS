const { Router } = require('express');
const multer = require('multer');
const { pool } = require('../../db');
const { xacThuc, choPhep } = require('../../middleware/auth');
const { ApiError, asyncHandler, invalidData } = require('../../shared/http');
const { uuidPattern } = require('../../shared/validation');

const router = Router();
const maxBytes = 2 * 1024 * 1024;
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: maxBytes + 1, files: 1, fields: 1, fieldSize: 128 },
}).single('tep');

const invalidFile = () => new ApiError(400, 'TEP_KHONG_HOP_LE', 'Vui lòng chọn một ảnh JPEG, PNG hoặc WebP.');
const oversized = () => new ApiError(413, 'TEP_QUA_LON', 'Ảnh bìa không được vượt quá 2 MB.');
const unavailable = () => new ApiError(502, 'LUU_TRU_KHONG_SAN_SANG', 'Không thể tải ảnh bìa lên. Vui lòng thử lại.');
const notFound = () => new ApiError(404, 'KHONG_TIM_THAY', 'Không tìm thấy sách.');

function readFile(req, res, next) {
  if (!req.is('multipart/form-data')) return next(invalidFile());
  return upload(req, res, (error) => {
    if (error?.code === 'LIMIT_FILE_SIZE' || req.file?.size > maxBytes) return next(oversized());
    if (error || !req.file || Object.keys(req.body).some((key) => key !== 'sachId')) {
      return next(invalidFile());
    }
    return next();
  });
}

function extension({ mimetype, buffer }) {
  if (mimetype === 'image/jpeg' && buffer.subarray(0, 3).toString('hex') === 'ffd8ff') return 'jpg';
  if (mimetype === 'image/png' && buffer.subarray(0, 8).toString('hex') === '89504e470d0a1a0a') return 'png';
  if (mimetype === 'image/webp' && buffer.toString('latin1', 0, 4) === 'RIFF'
      && buffer.toString('latin1', 8, 12) === 'WEBP') return 'webp';
  throw invalidFile();
}

async function putCover(objectName, file) {
  const base = URL.canParse(process.env.SUPABASE_URL ?? '') ? new URL(process.env.SUPABASE_URL) : null;
  const key = process.env.SUPABASE_SERVICE_KEY;
  if (!base || base.protocol !== 'https:' || base.href !== `${base.origin}/` || !key) throw unavailable();
  const objects = `${base.origin}/storage/v1/object`;
  let response;
  try {
    response = await fetch(`${objects}/anh-bia/${objectName}`, {
      method: 'PUT',
      headers: {
        apikey: key,
        ...(!key.startsWith('sb_secret_') && { Authorization: `Bearer ${key}` }),
        'Content-Type': file.mimetype,
        'Cache-Control': 'max-age=60',
      },
      body: file.buffer,
      redirect: 'error',
      signal: AbortSignal.timeout(8000),
    });
  } catch {
    throw unavailable();
  }
  await response.body?.cancel().catch(() => {});
  if (!response.ok) throw unavailable();
  return `${objects}/public/anh-bia/${objectName}`;
}

router.post('/uploads/anh-bia', xacThuc, choPhep('ADMIN', 'THU_THU'), readFile,
  asyncHandler(async (req, res) => {
    const ids = [req.query.sachId, req.body.sachId].filter((id) => id !== undefined);
    if (!ids.length || ids.some((id) => typeof id !== 'string' || id.length !== 36 || !uuidPattern.test(id))) {
      throw invalidData();
    }
    const [sachId, bodyId] = ids.map((id) => id.toLowerCase());
    if (bodyId && bodyId !== sachId) throw invalidData();
    const objectName = `${sachId}.${extension(req.file)}`;
    const client = await pool.connect();
    let anhBia;
    try {
      await client.query('BEGIN');
      const existing = await client.query('SELECT id FROM sach WHERE id = $1 FOR UPDATE', [sachId]);
      if (!existing.rowCount) throw notFound();
      anhBia = await putCover(objectName, req.file);
      await client.query('UPDATE sach SET anh_bia = $2 WHERE id = $1', [sachId, anhBia]);
      await client.query('COMMIT');
    } catch (error) {
      await client.query('ROLLBACK').catch(() => {});
      throw error;
    } finally {
      client.release();
    }
    res.json({ data: { sachId, anhBia } });
  }));

module.exports = router;
