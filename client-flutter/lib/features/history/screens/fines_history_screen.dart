import 'package:flutter/material.dart';

import '../../../core/session/session_controller.dart';
import '../../../data/models/library_models.dart';
import '../../../shared/widgets/library_ui.dart';
import '../../../shared/widgets/paged_list.dart';
import '../../../core/library_time.dart';

class FinesHistoryScreen extends StatelessWidget {
  final SessionController session;
  const FinesHistoryScreen({super.key, required this.session});
  @override
  Widget build(BuildContext context) => DefaultTabController(
    length: 2,
    child: Scaffold(
      appBar: AppBar(
        title: const Text('Phạt và lịch sử'),
        actions: [if (session.config.isMock) const Chip(label: Text('DEMO'))],
        bottom: const TabBar(
          tabs: [
            Tab(text: 'Nợ phạt'),
            Tab(text: 'Lịch sử mượn'),
          ],
        ),
      ),
      body: TabBarView(
        children: [
          _FinesTab(session: session),
          PagedList<Loan>(
            session: session,
            load: (page) => session.repository.myHistory(
              session.current!.token,
              page: page,
            ),
            emptyMessage: 'Bạn chưa có lịch sử mượn.',
            itemBuilder: (loan) => Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      loan.nhanDe,
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    Text('Mã cá biệt: ${loan.maCaBiet}'),
                    Text('Mượn: ${vietnamDate(loan.muonLuc)}'),
                    Text(
                      'Trả: ${loan.traLuc == null ? 'Chưa cập nhật' : vietnamDate(loan.traLuc!)}',
                    ),
                    Text(
                      loan.soNgayQuaHan > 0
                          ? 'Trả quá hạn ${loan.soNgayQuaHan} ngày'
                          : 'Không ghi nhận quá hạn',
                    ),
                    if (loan.tienPhat > 0)
                      Text('Tiền phạt: ${vnd(loan.tienPhat)}'),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    ),
  );
}

class _FinesTab extends StatefulWidget {
  final SessionController session;
  const _FinesTab({required this.session});
  @override
  State<_FinesTab> createState() => _FinesTabState();
}

class _FinesTabState extends State<_FinesTab> {
  late Future<int> _debt;
  @override
  void initState() {
    super.initState();
    _debt = _sumDebt();
  }

  Future<int> _sumDebt() async {
    final token = widget.session.current!.token;
    int sum = 0, page = 1;
    while (true) {
      final result = await widget.session.repository.myFines(token, page: page);
      sum += result.data.where((f) => !f.daThu).fold(0, (s, f) => s + f.soTien);
      if (!result.hasMore) return sum;
      if (result.data.isEmpty) throw StateError('Invalid pagination');
      page++;
    }
  }

  bool _first = true;
  Future<PageResult<Fine>> _load(int page) async {
    final result = await widget.session.repository.myFines(
      widget.session.current!.token,
      page: page,
    );
    if (page == 1 && mounted) {
      if (!_first) setState(() => _debt = _sumDebt());
      _first = false;
    }
    return result;
  }

  @override
  Widget build(BuildContext context) => Column(
    children: [
      Padding(
        padding: const EdgeInsets.all(16),
        child: FutureBuilder<int>(
          future: _debt,
          builder: (context, s) {
            if (s.hasError) {
              return FailureView(
                error: s.error,
                retry: () => setState(() => _debt = _sumDebt()),
              );
            }
            if (!s.hasData) return const LinearProgressIndicator();
            return Text(
              'Tổng còn nợ: ${vnd(s.requireData)}',
              style: Theme.of(context).textTheme.titleLarge,
            );
          },
        ),
      ),
      Expanded(
        child: PagedList<Fine>(
          session: widget.session,
          load: _load,
          emptyMessage: 'Bạn chưa có khoản phạt.',
          itemBuilder: (f) => Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    f.nhanDe,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  Text('Quá hạn ${f.soNgayQuaHan} ngày · ${vnd(f.soTien)}'),
                  Chip(label: Text(f.daThu ? 'Đã thu' : 'Chưa thu')),
                  if (f.thuLuc != null)
                    Text('Ngày thu: ${vietnamDate(f.thuLuc!)}'),
                ],
              ),
            ),
          ),
        ),
      ),
    ],
  );
}
