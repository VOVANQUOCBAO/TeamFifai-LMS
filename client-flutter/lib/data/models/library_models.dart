typedef Json = Map<String, dynamic>;

class ReaderUser {
  final String id, hoTen, vaiTro;
  const ReaderUser(this.id, this.hoTen, this.vaiTro);
  factory ReaderUser.fromJson(Json j) => ReaderUser(
    j['id'] as String,
    j['hoTen'] as String,
    j['vaiTro'] as String,
  );
  Json toJson() => {'id': id, 'hoTen': hoTen, 'vaiTro': vaiTro};
}

class LoginResult {
  final String token;
  final ReaderUser nguoiDung;
  const LoginResult(this.token, this.nguoiDung);
  factory LoginResult.fromJson(Json j) => LoginResult(
    j['token'] as String,
    ReaderUser.fromJson(j['nguoiDung'] as Json),
  );
  Json toJson() => {'token': token, 'nguoiDung': nguoiDung.toJson()};
}

class Category {
  final String id, ma, ten;
  Category.fromJson(Json j)
    : id = j['id'] as String,
      ma = j['ma'] as String,
      ten = j['ten'] as String;
}

class Book {
  final String id, nhanDe, tacGia, phanLoaiId;
  final String? nxb, isbn, anhBia;
  final int? namXb;
  final int soBanRanh;
  Book.fromJson(Json j)
    : id = j['id'] as String,
      nhanDe = j['nhanDe'] as String,
      tacGia = j['tacGia'] as String,
      phanLoaiId = j['phanLoaiId'] as String,
      nxb = j['nxb'] as String?,
      isbn = j['isbn'] as String?,
      anhBia = j['anhBia'] as String?,
      namXb = j['namXb'] as int?,
      soBanRanh = j['soBanRanh'] as int;
}

class Loan {
  final String id, banDocId, banSachId, nhanDe, maCaBiet, trangThai;
  final DateTime muonLuc, hanTra;
  final DateTime? traLuc;
  final int soLanGiaHan, soNgayQuaHan, tienPhat;
  Loan.fromJson(Json j)
    : id = j['id'] as String,
      banDocId = j['banDocId'] as String,
      banSachId = j['banSachId'] as String,
      nhanDe = j['nhanDe'] as String,
      maCaBiet = j['maCaBiet'] as String,
      trangThai = j['trangThai'] as String,
      muonLuc = DateTime.parse(j['muonLuc'] as String).toUtc(),
      hanTra = DateTime.parse(j['hanTra'] as String).toUtc(),
      traLuc = parseNullableDate(j['traLuc']),
      soLanGiaHan = j['soLanGiaHan'] as int? ?? 0,
      soNgayQuaHan = j['soNgayQuaHan'] as int? ?? 0,
      tienPhat = j['tienPhat'] as int? ?? 0;
}

DateTime? parseNullableDate(dynamic value) =>
    value == null ? null : DateTime.parse(value as String).toUtc();

class BookDetail extends Book {
  final List<BookCopy> banSach;
  BookDetail.fromJson(super.j)
    : banSach = (j['banSach'] as List)
          .map((e) => BookCopy.fromJson(e as Json))
          .toList(),
      super.fromJson();
}

class BookCopy {
  final String id, sachId, maCaBiet, viTriKe, tinhTrang, trangThai;
  BookCopy.fromJson(Json j)
    : id = j['id'] as String,
      sachId = j['sachId'] as String,
      maCaBiet = j['maCaBiet'] as String,
      viTriKe = j['viTriKe'] as String,
      tinhTrang = j['tinhTrang'] as String,
      trangThai = j['trangThai'] as String;
}

class Reservation {
  final String id, sachId, nhanDe, trangThai;
  final String? tacGia, banSachId, maCaBiet;
  final int thuTu;
  final bool coTheHuy;
  final DateTime datLuc;
  final DateTime? giuDenLuc;
  Reservation.fromJson(Json j)
    : id = j['id'] as String,
      sachId = j['sachId'] as String,
      nhanDe = j['nhanDe'] as String,
      tacGia = j['tacGia'] as String?,
      trangThai = j['trangThai'] as String,
      thuTu = j['thuTu'] as int? ?? 0,
      datLuc = DateTime.parse(j['datLuc'] as String).toUtc(),
      giuDenLuc = parseNullableDate(j['giuDenLuc']),
      banSachId = j['banSachId'] as String?,
      maCaBiet = j['maCaBiet'] as String?,
      coTheHuy = j['coTheHuy'] as bool? ?? false;
}

class Fine {
  final String id, phieuMuonId, nhanDe;
  final int soNgayQuaHan, soTien;
  final bool daThu;
  final DateTime? thuLuc, hanTra, traLuc;
  Fine.fromJson(Json j)
    : id = j['id'] as String,
      phieuMuonId = j['phieuMuonId'] as String,
      nhanDe = j['nhanDe'] as String,
      soNgayQuaHan = j['soNgayQuaHan'] as int,
      soTien = j['soTien'] as int,
      daThu = j['daThu'] as bool,
      thuLuc = parseNullableDate(j['thuLuc']),
      hanTra = parseNullableDate(j['hanTra']),
      traLuc = parseNullableDate(j['traLuc']);
}

class PageResult<T> {
  final List<T> data;
  final int page, pageSize, total;
  const PageResult(
    this.data, {
    required this.page,
    required this.pageSize,
    required this.total,
  });
  factory PageResult.fromJson(Json j, T Function(Json) parse) {
    final meta = j['meta'] as Json;
    return PageResult(
      (j['data'] as List).map((e) => parse(e as Json)).toList(),
      page: meta['page'] as int,
      pageSize: meta['pageSize'] as int,
      total: meta['total'] as int,
    );
  }
  bool get hasMore => page * pageSize < total;
}
