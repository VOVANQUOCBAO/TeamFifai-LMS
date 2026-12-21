import '../models/library_models.dart';

abstract class LibraryRepository {
  Future<BookDetail> bookDetail(String token, String sachId);
  Future<Reservation> reserve(String token, String sachId);
  Future<PageResult<Reservation>> myReservations(String token, {int page = 1});
  Future<void> cancelReservation(String token, String id);
  Future<Loan> renewLoan(String token, String id);
  Future<PageResult<Loan>> myHistory(String token, {int page = 1});
  Future<PageResult<Fine>> myFines(String token, {int page = 1});
  Future<LoginResult> login(String email, String password);
  Future<PageResult<Book>> books(
    String token, {
    String keyword = '',
    String? phanLoai,
    int page = 1,
  });
  Future<List<Category>> categories(String token);
  Future<PageResult<Loan>> myLoans(String token, {int page = 1});
}
