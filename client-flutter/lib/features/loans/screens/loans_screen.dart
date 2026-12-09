import 'dart:async';

import 'package:flutter/material.dart';

import '../../../core/session/session_controller.dart';
import '../../../core/library_time.dart';
import '../../../data/models/library_models.dart';
import '../../../shared/widgets/library_ui.dart';
import '../../../shared/widgets/paged_list.dart';
export '../../../core/library_time.dart' show vietnamDate;

class LoansScreen extends StatefulWidget {
  final SessionController session;
  const LoansScreen({super.key, required this.session});
  @override
  State<LoansScreen> createState() => _LoansScreenState();
}

class _LoansScreenState extends State<LoansScreen> {
  final _list = GlobalKey<PagedListState<Loan>>();
  bool _busy = false;
  Future<void> _renew(Loan loan) async {
    setState(() => _busy = true);
    final result = await confirmedAction(
      context,
      widget.session,
      title: 'Gia hạn thêm 7 ngày?',
      description: loan.nhanDe,
      action: (token) => widget.session.repository.renewLoan(token, loan.id),
    );
    if (!mounted) return;
    setState(() => _busy = false);
    if (result != null) {
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(const SnackBar(content: Text('Đã gia hạn thêm 7 ngày')));
      await _list.currentState?.refresh();
    }
  }

  Future<PageResult<Loan>> _load(int page) async {
    final result = await widget.session.repository.myLoans(
      widget.session.current!.token,
      page: page,
    );
    if (page == 1) unawaited(widget.session.refreshReminders());
    return result;
  }

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    children: [
      Padding(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Sách đang mượn',
              style: Theme.of(context).textTheme.headlineMedium,
            ),
            const SizedBox(height: 8),
            const Text('Kéo xuống để cập nhật. Hạn trả theo giờ Việt Nam.'),
            if (_busy) const LinearProgressIndicator(),
            if (widget.session.reminderNotice != null)
              Text(widget.session.reminderNotice!),
          ],
        ),
      ),
      Expanded(
        child: PagedList<Loan>(
          key: _list,
          session: widget.session,
          load: _load,
          emptyMessage: 'Bạn chưa có sách đang mượn.',
          itemBuilder: (loan) {
            final now = DateTime.now().toUtc();
            final overdue = calendarDaysBetween(loan.hanTra, now);
            final days = calendarDaysBetween(now, loan.hanTra);
            final canRenew =
                loan.trangThai == 'DANG_MUON' &&
                loan.soLanGiaHan < 1 &&
                loan.hanTra.isAfter(now);
            return Card(
              margin: const EdgeInsets.only(bottom: 12),
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      loan.nhanDe,
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    const SizedBox(height: 8),
                    Text('Mã cá biệt: ${loan.maCaBiet}'),
                    Text('Hạn trả: ${vietnamDate(loan.hanTra)}'),
                    const SizedBox(height: 8),
                    Chip(
                      label: Text(
                        loan.trangThai == 'DANG_MUON' ? 'Đang mượn' : 'Đã trả',
                      ),
                    ),
                    if (loan.trangThai == 'DANG_MUON')
                      Text(
                        overdue > 0
                            ? 'Quá hạn $overdue ngày'
                            : days == 0
                            ? 'Hôm nay là hạn trả'
                            : 'Còn $days ngày đến hạn trả',
                        style: TextStyle(
                          color: overdue > 0
                              ? Theme.of(context).colorScheme.error
                              : Theme.of(context).colorScheme.primary,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    if (loan.tienPhat > 0)
                      Text('Tiền phạt: ${vnd(loan.tienPhat)}'),
                    if (loan.soLanGiaHan >= 1) const Text('Đã gia hạn 1/1'),
                    if (canRenew)
                      Align(
                        alignment: Alignment.centerRight,
                        child: OutlinedButton(
                          onPressed: _busy ? null : () => _renew(loan),
                          child: const Text('Gia hạn'),
                        ),
                      ),
                  ],
                ),
              ),
            );
          },
        ),
      ),
    ],
  );
}
