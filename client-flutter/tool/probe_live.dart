// Read-only API probe. Uses the public demo account, never prints its token.
import 'dart:convert';
import 'dart:io';

import 'package:http/http.dart' as http;

import 'package:teamfifai_client/core/errors/app_error.dart';
import 'package:teamfifai_client/core/network/api_service.dart';
import 'package:teamfifai_client/data/models/library_models.dart';
import 'package:teamfifai_client/data/repositories/remote/live_library_repository.dart';

Future<void> main(List<String> args) async {
  final base = args.isEmpty
      ? 'https://teamfifai-lms-api.onrender.com/api/v1/'
      : args.first;
  final client = http.Client();
  final repo = LiveLibraryRepository(ApiService(Uri.parse(base), client));
  final rows = <Json>[];
  Future<T?> check<T>(String name, Future<T> Function() run) async {
    try {
      final value = await run();
      rows.add({'check': name, 'result': 'PASS'});
      return value;
    } catch (e) {
      rows.add({
        'check': name,
        'result': 'FAIL',
        'status': e is AppError ? e.status : null,
        'error': e is AppError ? e.code : e.runtimeType.toString(),
      });
      return null;
    }
  }

  await check('health', () async {
    final r = await client
        .get(Uri.parse(base).resolve('/health'))
        .timeout(const Duration(seconds: 90));
    if (r.statusCode != 200) {
      throw AppError('HTTP', 'Health failed', status: r.statusCode);
    }
    return true;
  });
  final accounts =
      (jsonDecode(File('assets/demo-ids.json').readAsStringSync())
              as Json)['demoAccounts']
          as List;
  final reader = accounts.cast<Json>().firstWhere(
    (a) => a['vaiTro'] == 'BAN_DOC',
  );
  final login = await check(
    'login BAN_DOC',
    () => repo.login(reader['email'] as String, reader['matKhau'] as String),
  );
  if (login != null) {
    final token = login.token;
    final books = await check('GET sach', () => repo.books(token));
    if (books != null && books.data.isNotEmpty) {
      await check(
        'GET sach/{id}',
        () => repo.bookDetail(token, books.data.first.id),
      );
    }
    await check('GET ban-doc/toi/dang-muon', () => repo.myLoans(token));
    await check('GET dat-truoc/cua-toi', () => repo.myReservations(token));
    await check('GET ban-doc/toi/lich-su', () => repo.myHistory(token));
    await check('GET ban-doc/toi/phat', () => repo.myFines(token));
  }
  client.close();
  stdout.writeln(
    const JsonEncoder.withIndent('  ').convert({
      'checkedAtUtc': DateTime.now().toUtc().toIso8601String(),
      'baseUrl': base,
      'mutationsPerformed': false,
      'checks': rows,
    }),
  );
}
