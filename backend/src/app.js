const express = require('express');
const { pool } = require('./db');
const { ApiError, asyncHandler, errorHandler } = require('./shared/http');

const app = express();
app.disable('x-powered-by');
app.set('query parser', 'simple');

// Render dùng /health/live để biết tiến trình còn sống; /health kiểm tra cả PostgreSQL.
// Tách ra để khi DB tạm dừng, server vẫn nhận request và trả lỗi rõ ràng thay vì treo.
app.get('/health/live', (req, res) => {
  res.json({ data: { status: 'ok' } });
});

app.get('/health', asyncHandler(async (req, res) => {
  await pool.query('SELECT 1');
  res.json({ data: { status: 'ok', database: 'ok' } });
}));

app.use('/api/v1/auth', express.json(), require('./modules/auth/routes'));
app.use('/api/v1', require('./modules/catalog/categories'));
app.use('/api/v1', require('./modules/catalog/manage'));
app.use('/api/v1', require('./modules/readers/manage'));
app.use('/api/v1/sach', require('./modules/catalog/routes'));
app.use('/api/v1/ban-doc', require('./modules/readers/routes'));
app.use('/api/v1', require('./modules/loans'));
app.use('/api/v1', require('./modules/reservations/routes'));
app.use('/api/v1', require('./modules/fines/routes'));
app.use('/api/v1', require('./modules/reports'));
app.use('/api/v1', require('./modules/storage'));
app.use('/api/v1', require('./modules/jobs/routes'));
app.use((req, res, next) => next(new ApiError(404, 'KHONG_TIM_THAY', 'Không tìm thấy tài nguyên.')));
app.use(errorHandler);

module.exports = app;
