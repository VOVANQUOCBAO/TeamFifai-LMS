import 'dart:async';

import 'package:flutter/material.dart';

import '../../../core/session/session_controller.dart';
import '../../../data/models/library_models.dart';
import '../../../shared/widgets/library_ui.dart';
import '../../../shared/widgets/paged_list.dart';
import '../../loans/screens/loans_screen.dart' show vietnamDate;

class ReservationsScreen extends StatefulWidget {
  final SessionController session;
  const ReservationsScreen({super.key, required this.session});
  @override
  State<ReservationsScreen> createState() => _ReservationsScreenState();
}

class _ReservationsScreenState extends State<ReservationsScreen> {
  final _list = GlobalKey<PagedListState<Reservation>>();
  bool _busy = false;
  Future<void> _cancel(Reservation r) async {
    setState(() => _busy = true);
    final done = await confirmedAction(
      context,
      widget.session,
      title: 'Hủy đặt trước?',
      description:
          '${r.nhanDe}\nHoàn tác sẽ tạo lượt mới, không giữ vị trí cũ trong hàng đợi.',
      action: (token) async {
        await widget.session.repository.cancelReservation(token, r.id);
        return true;
      },
    );
    if (!mounted) return;
    setState(() => _busy = false);
    if (done != true) return;
    final deadline = DateTime.now().add(const Duration(seconds: 10));
    ScaffoldMessenger.of(context).clearSnackBars();
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        duration: const Duration(seconds: 10),
        content: const Text('Đã huỷ lượt đặt trước'),
        action: SnackBarAction(
          label: 'HOÀN TÁC',
          onPressed: () => _undo(r, deadline),
        ),
      ),
    );
    await _list.currentState?.refresh();
  }

  Future<void> _undo(Reservation r, DateTime deadline) async {
    if (_busy || !mounted) return;
    if (DateTime.now().isAfter(deadline)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'Đã hết 10 giây hoàn tác. Bạn có thể đặt trước lại từ chi tiết sách.',
          ),
        ),
      );
      return;
    }
    setState(() => _busy = true);
    final result = await runAction(
      context,
      widget.session,
      () => widget.session.repository.reserve(
        widget.session.current!.token,
        r.sachId,
      ),
    );
    if (!mounted) return;
    setState(() => _busy = false);
    if (result != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Đã đặt lại, bạn đứng thứ ${result.thuTu}')),
      );
      await _list.currentState?.refresh();
    }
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
              'Đặt trước của tôi',
              style: Theme.of(context).textTheme.headlineMedium,
            ),
            const SizedBox(height: 8),
            const Text('Theo dõi lượt chờ và thời gian thư viện giữ sách.'),
            if (_busy) const LinearProgressIndicator(),
          ],
        ),
      ),
      Expanded(
        child: PagedList<Reservation>(
          key: _list,
          session: widget.session,
          load: (page) => widget.session.repository.myReservations(
            widget.session.current!.token,
            page: page,
          ),
          emptyMessage: 'Bạn chưa có lượt đặt trước.',
          itemBuilder: (r) => Card(
            margin: const EdgeInsets.only(bottom: 12),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    r.nhanDe,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  if (r.tacGia != null) Text(r.tacGia!),
                  const SizedBox(height: 12),
                  Text(switch (r.trangThai) {
                    'DANG_CHO' => 'Đang chờ, bạn thứ #${r.thuTu}',
                    'DANG_GIU' => 'Sách đã sẵn sàng',
                    'DA_NHAN' => 'Đã nhận sách',
                    'DA_HUY' => 'Đã hủy',
                    'HET_HAN' => 'Đã hết hạn giữ',
                    _ => r.trangThai,
                  }),
                  if (r.trangThai == 'DANG_GIU' && r.giuDenLuc != null) ...[
                    Text('Giữ cho bạn đến ${vietnamDate(r.giuDenLuc!)}'),
                    HoldCountdown(
                      key: ValueKey('${r.id}-${r.giuDenLuc}'),
                      until: r.giuDenLuc!,
                    ),
                    if (r.maCaBiet != null) Text('Mã cá biệt: ${r.maCaBiet}'),
                  ],
                  if (r.coTheHuy)
                    Align(
                      alignment: Alignment.centerRight,
                      child: TextButton.icon(
                        onPressed: _busy ? null : () => _cancel(r),
                        icon: const Icon(Icons.cancel_outlined),
                        label: const Text('Hủy đặt trước'),
                      ),
                    ),
                ],
              ),
            ),
          ),
        ),
      ),
    ],
  );
}

String holdRemaining(DateTime until, DateTime now) {
  final remaining = until.difference(now);
  if (remaining <= Duration.zero) {
    return 'Đã hết thời gian giữ. Tải lại để cập nhật trạng thái.';
  }
  final minutes = (remaining.inSeconds / 60).ceil();
  return 'Còn ${minutes ~/ 60} giờ ${minutes % 60} phút';
}

class HoldCountdown extends StatefulWidget {
  final DateTime until;
  const HoldCountdown({super.key, required this.until});
  @override
  State<HoldCountdown> createState() => _HoldCountdownState();
}

class _HoldCountdownState extends State<HoldCountdown> {
  Timer? _timer;
  @override
  void initState() {
    super.initState();
    if (widget.until.isAfter(DateTime.now())) {
      _timer = Timer.periodic(const Duration(minutes: 1), (_) {
        if (!mounted) return;
        setState(() {});
        if (!widget.until.isAfter(DateTime.now())) _timer?.cancel();
      });
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Text(
    holdRemaining(widget.until, DateTime.now().toUtc()),
    style: TextStyle(
      color: Theme.of(context).colorScheme.primary,
      fontWeight: FontWeight.bold,
    ),
  );
}
