import 'package:flutter/material.dart';

import '../../../core/session/session_controller.dart';
import '../../../data/models/library_models.dart';
import '../../../shared/widgets/paged_list.dart';
import 'book_detail_screen.dart';

class BooksScreen extends StatefulWidget {
  final SessionController session;
  const BooksScreen({super.key, required this.session});
  @override
  State<BooksScreen> createState() => _BooksScreenState();
}

class _BooksScreenState extends State<BooksScreen> {
  final _search = TextEditingController();
  final _form = GlobalKey<FormState>();
  var _listKey = GlobalKey<PagedListState<Book>>();
  String _keyword = '';
  String? _phanLoai;
  List<Category> _categories = const [];
  @override
  void initState() {
    super.initState();
    _loadCategories();
  }

  /// Không tải được phân loại thì chỉ ẩn bộ lọc; danh sách sách tự báo lỗi mạng.
  Future<void> _loadCategories() async {
    try {
      final result = await widget.session.repository.categories(
        widget.session.current!.token,
      );
      if (mounted) setState(() => _categories = result);
    } catch (_) {
      if (mounted) setState(() => _categories = const []);
    }
  }

  void _filter(String? id) {
    if (id == _phanLoai) return;
    setState(() {
      _phanLoai = id;
      _listKey = GlobalKey<PagedListState<Book>>();
    });
  }

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  void _submit() {
    if (!_form.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    setState(() {
      _keyword = _search.text.trim();
      _listKey = GlobalKey<PagedListState<Book>>();
    });
    if (_categories.isEmpty) _loadCategories();
  }

  Future<void> _open(Book book) async {
    final result = await Navigator.push<String?>(
      context,
      MaterialPageRoute(
        builder: (_) => BookDetailScreen(
          session: widget.session,
          sachId: book.id,
          categories: _categories,
        ),
      ),
    );
    if (!mounted) return;
    if (result == 'reserved') await _listKey.currentState?.refresh();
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
              'Khám phá thư viện',
              style: Theme.of(context).textTheme.headlineMedium,
            ),
            const SizedBox(height: 8),
            const Text('Tra cứu sách, xem vị trí kệ và đặt trước.'),
            const SizedBox(height: 16),
            Form(
              key: _form,
              child: TextFormField(
                controller: _search,
                onFieldSubmitted: (_) => _submit(),
                textInputAction: TextInputAction.search,
                validator: (v) =>
                    (v?.length ?? 0) > 200 ? 'Từ khóa tối đa 200 ký tự.' : null,
                decoration: InputDecoration(
                  hintText: 'Tìm nhan đề hoặc tác giả',
                  prefixIcon: const Icon(Icons.search),
                  suffixIcon: IconButton(
                    tooltip: 'Tìm kiếm',
                    onPressed: _submit,
                    icon: const Icon(Icons.arrow_forward),
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
      if (_categories.isNotEmpty)
        SizedBox(
          height: 48,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: 20),
            itemCount: _categories.length + 1,
            separatorBuilder: (_, _) => const SizedBox(width: 8),
            itemBuilder: (_, i) {
              final c = i == 0 ? null : _categories[i - 1];
              return ChoiceChip(
                label: Text(c?.ten ?? 'Tất cả'),
                selected: _phanLoai == c?.id,
                onSelected: (_) => _filter(c?.id),
              );
            },
          ),
        ),
      Expanded(
        child: PagedList<Book>(
          key: _listKey,
          session: widget.session,
          load: (page) => widget.session.repository.books(
            widget.session.current!.token,
            keyword: _keyword,
            phanLoai: _phanLoai,
            page: page,
          ),
          emptyMessage: 'Không tìm thấy sách phù hợp. Thử từ khóa khác nhé.',
          itemBuilder: (b) => Card(
            margin: const EdgeInsets.only(bottom: 12),
            child: InkWell(
              onTap: () => _open(b),
              borderRadius: BorderRadius.circular(12),
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Row(
                  children: [
                    SizedBox(
                      width: 60,
                      height: 84,
                      child: b.anhBia == null
                          ? _cover(context)
                          : Image.network(
                              b.anhBia!,
                              fit: BoxFit.cover,
                              loadingBuilder: (_, child, progress) =>
                                  progress == null
                                  ? child
                                  : const Center(
                                      child: CircularProgressIndicator(),
                                    ),
                              errorBuilder: (_, error, stack) =>
                                  _cover(context),
                            ),
                    ),
                    const SizedBox(width: 16),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            b.nhanDe,
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                          const SizedBox(height: 6),
                          Text(b.tacGia),
                          const SizedBox(height: 8),
                          Text(
                            b.soBanRanh > 0
                                ? '${b.soBanRanh} bản sẵn sàng'
                                : 'Hiện chưa có bản rảnh',
                            style: TextStyle(
                              color: b.soBanRanh > 0
                                  ? Theme.of(context).colorScheme.primary
                                  : Theme.of(context).colorScheme.error,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const Icon(Icons.chevron_right),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    ],
  );
  Widget _cover(BuildContext context) => ColoredBox(
    color: Theme.of(context).colorScheme.primaryContainer,
    child: const Icon(Icons.menu_book_outlined, size: 32),
  );
}
