const { writeFileSync } = require('node:fs');
const path = require('node:path');

const categories = [
  ['VH', 'Văn học', ['Truyện đồng quê', 'Thơ học đường', 'Tản văn mùa hạ', 'Ký ức phố nhỏ', 'Nhật ký làng nghề', 'Truyện miền biển', 'Văn học dân gian']],
  ['KH', 'Khoa học', ['Thiên văn học', 'Thế giới côn trùng', 'Khí hậu học', 'Năng lượng sạch', 'Sinh học biển', 'Vật lý đời sống', 'Địa chất Việt Nam']],
  ['KN', 'Kỹ năng', ['Kỹ năng thuyết trình', 'Quản lý thời gian', 'Tư duy phản biện', 'Làm việc nhóm', 'Kỹ năng ghi chép', 'Đọc hiểu thông tin', 'An toàn trên mạng']],
  ['LS', 'Lịch sử', ['Lịch sử Thăng Long', 'Làng nghề xưa', 'Di sản miền Trung', 'Dấu tích Cố đô', 'Lịch sử đường sắt', 'Thương cảng Hội An', 'Chữ viết Việt Nam']],
  ['KT', 'Kinh tế', ['Kinh tế gia đình', 'Tiết kiệm thông minh', 'Kinh tế hợp tác', 'Thương mại địa phương', 'Tài chính học đường', 'Khởi nghiệp xanh', 'Kinh tế tuần hoàn']],
  ['TN', 'Thiếu nhi', ['Cuộc phiêu lưu của Mít', 'Những bạn nhỏ trong vườn', 'Tủ sách của Mây', 'Bí mật ao sen', 'Gấu con đi học', 'Mùa hè của Thỏ', 'Chuyện kể dưới trăng']],
  ['NN', 'Ngoại ngữ', ['Tiếng Anh giao tiếp', 'Từ vựng tiếng Anh', 'Tiếng Pháp nhập môn', 'Tiếng Nhật cơ bản', 'Tiếng Hàn học đường', 'Tiếng Đức du lịch', 'Luyện đọc song ngữ']],
  ['TL', 'Tài liệu tham khảo', ['Bản đồ Việt Nam', 'Cẩm nang thực vật', 'Từ điển thuật ngữ', 'Phương pháp nghiên cứu', 'Ký hiệu và đơn vị', 'Tư liệu môi trường', 'Tra cứu di sản']],
];
const formats = ['Nhập môn', 'Góc nhìn mới', 'Chuyện quanh ta', 'Câu hỏi thường gặp', 'Đọc và khám phá'];
const surnames = ['Nguyễn', 'Trần', 'Lê', 'Phạm', 'Hoàng', 'Vũ', 'Đặng', 'Bùi', 'Đỗ', 'Hồ'];
const givenNames = ['Minh Anh', 'Thu Hà', 'Gia Huy', 'Bảo Ngọc', 'Hải Nam', 'Khánh Linh', 'Đức Minh', 'Thanh Mai', 'Tuấn Kiệt', 'Thùy Dương', 'Hồng Phúc', 'Ngọc Trâm', 'Quang Huy', 'Phương Thảo', 'Anh Tuấn', 'Yến Nhi', 'Đình Khôi', 'Nhật Vy', 'Minh Châu'];
const pad = (value, size) => String(value).padStart(size, '0');
const uuid = (prefix, n) => `${prefix}000000-0000-4000-8000-${pad(n, 12)}`;
const quote = (value) => "'" + value.replaceAll("'", "''") + "'";
const tuple = (...values) => '(' + values.map((value) =>
  typeof value === 'string' ? quote(value) : value === null ? 'NULL' : value).join(', ') + ')';
const rows = (values) => '  ' + values.join(',\n  ');
const fullName = (index) => `${surnames[index % surnames.length]} ${givenNames[Math.floor(index / surnames.length) % givenNames.length]}`;

function writeSql(filename, sql) {
  writeFileSync(path.join(__dirname, filename), `-- Sinh bởi gen.js. Tạo lại bằng Node.js.
BEGIN;
SET LOCAL search_path = public, extensions;
SET LOCAL statement_timeout = '120s';
SELECT pg_advisory_xact_lock(4211, 21);

${sql}
COMMIT;
`, 'utf8');
}

const newCategories = categories.slice(3).map(([code, name], index) =>
  tuple(uuid('40', index + 4), code, name));
const books = categories.flatMap(([, , topics], category) => topics.flatMap((topic) =>
  formats.map((format) => ({ category, title: `${topic} — ${format}` }))))
  .map(({ category, title }, index) => {
    const number = index + 21;
    return tuple(uuid('3a', number), title, fullName(index), 1995 + index % 31,
      `978-604-${pad(number, 5)}-001-${index % 10}`, uuid('40', category + 1), null);
  });
const copies = Array.from({ length: 660 }, (_, index) => {
  const code = index + 41;
  const damaged = code % 50 === 0;
  return tuple(uuid('5a', code), uuid('3a', index % books.length + 21), `BS${pad(code, 4)}`,
    `K${index % 12 + 1}-${pad(Math.floor(index / 12) % 10 + 1, 2)}`,
    damaged ? 'HONG' : 'TOT', damaged ? 'HONG' : 'RANH');
});

writeSql('01-bo-sung-danh-muc.sql', `INSERT INTO phan_loai (id, ma, ten) VALUES
${rows(newCategories)}
ON CONFLICT (id) DO NOTHING;

INSERT INTO sach (id, nhan_de, tac_gia, nam_xb, isbn, phan_loai_id, anh_bia) VALUES
${rows(books)}
ON CONFLICT (id) DO NOTHING;

INSERT INTO ban_sach (id, sach_id, ma_ca_biet, vi_tri_ke, tinh_trang, trang_thai) VALUES
${rows(copies)}
ON CONFLICT (id) DO NOTHING;
`);

const readers = Array.from({ length: 190 }, (_, index) => {
  const number = index + 11;
  return tuple(uuid('1a', number), `bandoc${pad(number, 3)}@thuviendemo.test`, fullName(index),
    uuid('6a', number), `BD${pad(number, 4)}`, `Lớp ${10 + index % 3}A${index % 5 + 1}`,
    index % 10 === 0 ? -1 - index : 6 + index % 19, index % 40 === 0 ? 'KHOA' : 'BINH_THUONG');
});

writeSql('02-bo-sung-ban-doc.sql', `CREATE TEMP TABLE platform_readers (
  user_id uuid, email text, full_name text, reader_id uuid, card_code text,
  class_name text, expiry_offset integer, card_status text
) ON COMMIT DROP;

INSERT INTO platform_readers VALUES
${rows(readers)};

INSERT INTO nguoi_dung (id, email, mat_khau_hash, ho_ten, vai_tro, trang_thai)
SELECT user_id, email, crypt('DemoLib!4211', gen_salt('bf', 10)), full_name, 'BAN_DOC', 'HOAT_DONG'
FROM platform_readers r
WHERE NOT EXISTS (SELECT 1 FROM nguoi_dung u WHERE u.id = r.user_id)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ban_doc (id, nguoi_dung_id, ma_the, ho_ten, lop_khoa, han_the, trang_thai)
SELECT reader_id, user_id, card_code, full_name, class_name,
       CASE WHEN expiry_offset < 0 THEN today + expiry_offset
            ELSE (today + make_interval(months => expiry_offset))::date END, card_status
FROM platform_readers
CROSS JOIN (SELECT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS today) AS local_date
ON CONFLICT (id) DO NOTHING;
`);
