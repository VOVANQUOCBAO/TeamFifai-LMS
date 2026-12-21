import 'package:flutter/material.dart';

import '../../../core/errors/app_error.dart';
import '../../../core/session/session_controller.dart';
import '../../../data/models/library_models.dart';
import '../../../shared/widgets/library_ui.dart';

class BookDetailScreen extends StatefulWidget {
  final SessionController session;
  final String sachId;
  final List<Category> categories;
  const BookDetailScreen({
    super.key,
    required this.session,
    required this.sachId,
    this.categories = const [],
  });
  @override
  State<BookDetailScreen> createState() => _BookDetailScreenState();
}

class _BookDetailScreenState extends State<BookDetailScreen> {
  late Future<BookDetail> _detail;
  bool _busy = false;
  @override
  void initState() {
    super.initState();
    _detail = _load();
  }

  Future<BookDetail> _load() async {
    try {
      return await widget.session.repository.bookDetail(
        widget.session.current!.token,
        widget.sachId,
      );
    } on AppError catch (e) {
      if (e.isExpired) await widget.session.logout(expired: true);
      rethrow;
    }
  }

  Future<void> _reserve(BookDetail book) async {
    setState(() => _busy = true);
    final result = await confirmedAction(
      context,
      widget.session,
      title: 'Đặt trước sách?',
      description: book.nhanDe,
      action: (token) => widget.session.repository.reserve(token, book.id),
    );
    if (!mounted) return;
    setState(() => _busy = false);
    if (result != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Đã đặt trước, bạn đứng thứ ${result.thuTu}')),
      );
      Navigator.pop(context, 'reserved');
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(
      title: const Text('Chi tiết sách'),
      actions: [
        if (widget.session.config.isMock) const Chip(label: Text('DEMO')),
      ],
    ),
    body: FutureBuilder<BookDetail>(
      future: _detail,
      builder: (context, snapshot) {
        if (snapshot.connectionState != ConnectionState.done) {
          return const Center(child: CircularProgressIndicator());
        }
        if (snapshot.hasError) {
          return Center(
            child: FailureView(
              error: snapshot.error,
              retry: () => setState(() => _detail = _load()),
            ),
          );
        }
        final b = snapshot.requireData;
        return ListView(
          padding: const EdgeInsets.all(20),
          children: [
            BookCover(url: b.anhBia),
            const SizedBox(height: 20),
            Text(b.nhanDe, style: Theme.of(context).textTheme.headlineSmall),
            Text(b.tacGia),
            const SizedBox(height: 12),
            Text('NXB: ${b.nxb ?? 'Chưa cập nhật'} · Năm: ${b.namXb ?? '—'}'),
            Text('ISBN: ${b.isbn ?? 'Chưa cập nhật'}'),
            for (final c in widget.categories)
              if (c.id == b.phanLoaiId) Text('Phân loại: ${c.ten}'),
            const SizedBox(height: 12),
            Text(
              '${b.soBanRanh} bản rảnh',
              style: Theme.of(context).textTheme.titleLarge,
            ),
            const SizedBox(height: 12),
            FilledButton.icon(
              onPressed: _busy || b.soBanRanh > 0 ? null : () => _reserve(b),
              icon: const Icon(Icons.bookmark_add_outlined),
              label: Text(_busy ? 'Đang xử lý…' : 'Đặt trước'),
            ),
            if (b.soBanRanh > 0)
              const Text('Còn bản rảnh, bạn có thể tới thư viện mượn'),
            const SizedBox(height: 24),
            Text(
              'Bản sách và vị trí kệ',
              style: Theme.of(context).textTheme.titleMedium,
            ),
            if (b.banSach.isEmpty)
              const Padding(
                padding: EdgeInsets.all(16),
                child: Text('Chưa có bản sách.'),
              ),
            ListView.builder(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              itemCount: b.banSach.length,
              itemBuilder: (_, i) {
                final c = b.banSach[i];
                return Card(
                  child: ListTile(
                    isThreeLine: true,
                    leading: const Icon(Icons.shelves),
                    title: Text('${c.maCaBiet} · ${c.viTriKe}'),
                    subtitle: Text(
                      '${switch (c.trangThai) {
                        'RANH' => 'Còn trên kệ',
                        'DANG_MUON' => 'Đang mượn',
                        'GIU_CHO' => 'Đang giữ cho người đặt trước',
                        'HONG' => 'Hỏng',
                        _ => c.trangThai,
                      }}\nTình trạng: ${switch (c.tinhTrang) {
                        'TOT' => 'Tốt',
                        'HONG' => 'Hỏng',
                        'MAT' => 'Mất',
                        _ => c.tinhTrang,
                      }}',
                    ),
                  ),
                );
              },
            ),
          ],
        );
      },
    ),
  );
}
