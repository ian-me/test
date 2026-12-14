import 'dart:async';
import 'dart:math' as math;

import 'package:fl_clash/common/service_probe.dart';
import 'package:fl_clash/common/xboard_subscription_url.dart';
import 'package:fl_clash/enum/enum.dart';
import 'package:fl_clash/models/models.dart';
import 'package:fl_clash/providers/ippure_info.dart';
import 'package:fl_clash/providers/outbound_ip.dart';
import 'package:fl_clash/providers/providers.dart';
import 'package:fl_clash/state.dart';
// ignore: deprecated_member_use
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

const _bg = Color(0xFF070B08);
const _panel = Color(0xFF0E1510);
const _panelRaised = Color(0xFF121C15);
const _line = Color(0xFF233229);
const _green = Color(0xFF78F28D);
const _greenDim = Color(0xFF3CA85A);
const _text = Color(0xFFE8F0E9);
const _muted = Color(0xFF84938A);
const _amber = Color(0xFFFFC66D);
const _red = Color(0xFFFF7777);

String _t(BuildContext context, String ko, String en, String zh, String ar) {
  return switch (Localizations.localeOf(context).languageCode) {
    'en' => en,
    'zh' => zh,
    'ar' => ar,
    _ => ko,
  };
}

class SpeacHomePage extends ConsumerStatefulWidget {
  const SpeacHomePage({super.key});

  @override
  ConsumerState<SpeacHomePage> createState() => _SpeacHomePageState();
}

class _SpeacHomePageState extends ConsumerState<SpeacHomePage> {
  final PageController _pageController = PageController();
  final Set<String> _favorites = {};
  Timer? _clock;
  int _page = 0;
  String _protocolFilter = 'all';
  String _lastProbeKey = '';

  @override
  void initState() {
    super.initState();
    _clock = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted && ref.read(isStartProvider)) setState(() {});
    });
    WidgetsBinding.instance.addPostFrameCallback(
      (_) => _refreshProbeIfConnected(),
    );
  }

  void _refreshProbeIfConnected() {
    if (!mounted) return;
    final running = ref.read(isStartProvider);
    final core = ref.read(coreStatusProvider);
    if (!running || core != CoreStatus.connected) {
      _lastProbeKey = '';
      return;
    }
    final profileId = ref.read(currentProfileIdProvider)?.toString() ?? 'none';
    final key =
        '$profileId:${ref.read(currentGroupsStateProvider).value.length}';
    if (key == _lastProbeKey) return;
    _lastProbeKey = key;
    ref.read(outboundIpProbeProvider.notifier).watch(routedOutbound);
  }

  void _setPage(int value) {
    setState(() => _page = value);
    _pageController.animateToPage(
      value,
      duration: const Duration(milliseconds: 260),
      curve: Curves.easeOutCubic,
    );
  }

  void _toggleFavorite(String key) {
    setState(() {
      if (!_favorites.add(key)) _favorites.remove(key);
    });
  }

  @override
  Widget build(BuildContext context) {
    ref.listen(coreStatusProvider, (previous, next) {
      if (next == CoreStatus.connected) {
        WidgetsBinding.instance.addPostFrameCallback(
          (_) => _refreshProbeIfConnected(),
        );
      } else {
        _lastProbeKey = '';
      }
    });
    ref.listen(isStartProvider, (previous, next) {
      if (next) {
        WidgetsBinding.instance.addPostFrameCallback(
          (_) => _refreshProbeIfConnected(),
        );
      } else {
        _lastProbeKey = '';
      }
    });
    ref.listen(currentProfileIdProvider, (previous, next) {
      _lastProbeKey = '';
      WidgetsBinding.instance.addPostFrameCallback(
        (_) => _refreshProbeIfConnected(),
      );
    });

    final theme = ThemeData.dark(useMaterial3: true).copyWith(
      scaffoldBackgroundColor: _bg,
      colorScheme: const ColorScheme.dark(
        primary: _green,
        secondary: _greenDim,
        surface: _panel,
        error: _red,
        onPrimary: _bg,
        onSurface: _text,
      ),
      dividerColor: _line,
      snackBarTheme: const SnackBarThemeData(
        backgroundColor: _panelRaised,
        contentTextStyle: TextStyle(color: _text),
      ),
      textSelectionTheme: const TextSelectionThemeData(
        cursorColor: _green,
        selectionColor: Color(0x6678F28D),
        selectionHandleColor: _green,
      ),
    );

    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: const SystemUiOverlayStyle(
        statusBarColor: _bg,
        statusBarIconBrightness: Brightness.light,
        systemNavigationBarColor: _bg,
        systemNavigationBarIconBrightness: Brightness.light,
      ),
      child: Theme(
        data: theme,
        child: Scaffold(
          body: SafeArea(
            child: Column(
              children: [
                _TopBar(onSettings: () => _setPage(2)),
                Expanded(
                  child: PageView(
                    controller: _pageController,
                    onPageChanged: (value) => setState(() => _page = value),
                    children: [
                      _HomeTab(
                        onServers: () => _setPage(1),
                        onSettings: () => _setPage(2),
                        onRefreshIp: () {
                          ref.invalidate(outboundIpProbeProvider);
                          ref.invalidate(ippureInfoProvider);
                          WidgetsBinding.instance.addPostFrameCallback((_) {
                            if (mounted && ref.read(isStartProvider)) {
                              ref
                                  .read(outboundIpProbeProvider.notifier)
                                  .watch(routedOutbound);
                            }
                          });
                        },
                        onToggle: _toggleTunnel,
                      ),
                      _ServersTab(
                        protocolFilter: _protocolFilter,
                        onProtocolFilter: (value) =>
                            setState(() => _protocolFilter = value),
                        favorites: _favorites,
                        onFavorite: _toggleFavorite,
                      ),
                      const _SettingsTab(),
                    ],
                  ),
                ),
                _BottomBar(selected: _page, onSelected: _setPage),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Future<void> _toggleTunnel() async {
    final context = this.context;
    try {
      final running = ref.read(isStartProvider);
      await ref
          .read(setupActionProvider.notifier)
          .setRunning(!running, initialize: !running);
    } catch (_) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            _t(
              context,
              'VPN 연결 요청을 처리하지 못했습니다.',
              'Could not start or stop the VPN.',
              '无法启动或停止 VPN。',
              'تعذر بدء VPN أو إيقافه.',
            ),
          ),
        ),
      );
    }
  }

  @override
  void dispose() {
    _clock?.cancel();
    _pageController.dispose();
    super.dispose();
  }
}

class _TopBar extends ConsumerWidget {
  const _TopBar({required this.onSettings});
  final VoidCallback onSettings;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final connected =
        ref.watch(isStartProvider) &&
        ref.watch(coreStatusProvider) == CoreStatus.connected;
    return Padding(
      padding: const EdgeInsets.fromLTRB(20, 10, 16, 10),
      child: Row(
        children: [
          Container(
            width: 34,
            height: 34,
            decoration: BoxDecoration(
              color: const Color(0xFF102218),
              borderRadius: BorderRadius.circular(11),
              border: Border.all(color: _green.withValues(alpha: .38)),
            ),
            child: const Icon(Icons.shield_outlined, color: _green, size: 19),
          ),
          const SizedBox(width: 10),
          const Text(
            'SPEAC',
            style: TextStyle(
              fontSize: 17,
              fontWeight: FontWeight.w800,
              letterSpacing: 2.2,
            ),
          ),
          const SizedBox(width: 10),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
            decoration: BoxDecoration(
              color: _panel,
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: _line),
            ),
            child: const Text(
              'MIHOMO',
              style: TextStyle(color: _muted, fontSize: 9, letterSpacing: 1.1),
            ),
          ),
          const Spacer(),
          Container(
            width: 7,
            height: 7,
            decoration: BoxDecoration(
              color: connected ? _green : _muted.withValues(alpha: .55),
              shape: BoxShape.circle,
              boxShadow: connected
                  ? [
                      BoxShadow(
                        color: _green.withValues(alpha: .55),
                        blurRadius: 9,
                      ),
                    ]
                  : null,
            ),
          ),
          const SizedBox(width: 9),
          IconButton(
            onPressed: onSettings,
            tooltip: _t(context, '설정', 'Settings', '设置', 'الإعدادات'),
            icon: const Icon(Icons.tune_rounded, color: _muted, size: 21),
            visualDensity: VisualDensity.compact,
          ),
        ],
      ),
    );
  }
}

class _BottomBar extends StatelessWidget {
  const _BottomBar({required this.selected, required this.onSelected});
  final int selected;
  final ValueChanged<int> onSelected;

  @override
  Widget build(BuildContext context) {
    final items = [
      (Icons.radar_rounded, _t(context, '홈', 'Home', '主页', 'الرئيسية')),
      (Icons.public_rounded, _t(context, '서버', 'Servers', '节点', 'الخوادم')),
      (
        Icons.settings_rounded,
        _t(context, '설정', 'Settings', '设置', 'الإعدادات'),
      ),
    ];
    return Container(
      decoration: const BoxDecoration(
        color: _bg,
        border: Border(top: BorderSide(color: _line, width: .7)),
      ),
      padding: const EdgeInsets.fromLTRB(12, 8, 12, 6),
      child: Row(
        children: [
          for (var i = 0; i < items.length; i++)
            Expanded(
              child: InkWell(
                borderRadius: BorderRadius.circular(14),
                onTap: () => onSelected(i),
                child: Padding(
                  padding: const EdgeInsets.symmetric(vertical: 5),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(
                        items[i].$1,
                        size: 21,
                        color: selected == i ? _green : _muted,
                      ),
                      const SizedBox(height: 4),
                      Text(
                        items[i].$2,
                        style: TextStyle(
                          fontSize: 10,
                          fontWeight: selected == i
                              ? FontWeight.w700
                              : FontWeight.w500,
                          color: selected == i ? _green : _muted,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _HomeTab extends ConsumerWidget {
  const _HomeTab({
    required this.onServers,
    required this.onSettings,
    required this.onRefreshIp,
    required this.onToggle,
  });
  final VoidCallback onServers;
  final VoidCallback onSettings;
  final VoidCallback onRefreshIp;
  final VoidCallback onToggle;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final running = ref.watch(isStartProvider);
    final coreStatus = ref.watch(coreStatusProvider);
    final protected = running && coreStatus == CoreStatus.connected;
    final profile = ref.watch(currentProfileProvider);
    final groups = ref.watch(currentGroupsStateProvider).value;
    final selectedMap = ref.watch(selectedMapProvider);
    final selected = _activeNode(groups, selectedMap);
    final ping = selected == null
        ? null
        : ref.watch(
            delayProvider(
              proxyName: selected.proxy.name,
              testUrl: selected.group.testUrl,
            ),
          );
    final startTime = ref.watch(runTimeProvider);
    final elapsed = protected && startTime != null ? _elapsed(startTime) : null;
    final ipState = ref.watch(outboundIpProbeProvider);
    final ipInfo = protected ? ipState.valueOf(routedOutbound) : null;
    final ippure = protected ? ref.watch(ippureInfoProvider) : null;
    final status = protected
        ? _t(context, '보호됨', 'Protected', '已保护', 'محمية')
        : coreStatus == CoreStatus.connecting
        ? _t(context, '연결 중', 'Connecting', '连接中', 'جارٍ الاتصال')
        : _t(context, '연결 안 됨', 'Disconnected', '未连接', 'غير متصل');
    final statusColor = protected
        ? _green
        : coreStatus == CoreStatus.connecting
        ? _amber
        : _muted;

    return Stack(
      children: [
        Positioned.fill(
          child: CustomPaint(
            painter: _DottedWorldPainter(connected: protected),
          ),
        ),
        SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(18, 4, 18, 26),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          _t(
                            context,
                            '보안 연결',
                            'SECURE CONNECTION',
                            '安全连接',
                            'اتصال آمن',
                          ),
                          style: const TextStyle(
                            color: _muted,
                            fontSize: 10,
                            letterSpacing: 1.8,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 7),
                        Text(
                          status,
                          style: TextStyle(
                            fontSize: 28,
                            fontWeight: FontWeight.w800,
                            color: statusColor,
                          ),
                        ),
                        const SizedBox(height: 5),
                        Text(
                          profile == null
                              ? _t(
                                  context,
                                  '설정에서 Clash 구독 링크를 추가하세요',
                                  'Add a Clash subscription in Settings',
                                  '请在设置中添加 Clash 订阅',
                                  'أضف اشتراك Clash من الإعدادات',
                                )
                              : protected
                              ? _t(
                                  context,
                                  '현재 출구를 실시간으로 확인합니다',
                                  'Live status for the current route',
                                  '正在实时检查当前出口',
                                  'حالة المسار الحالي مباشرةً',
                                )
                              : _t(
                                  context,
                                  '실제 VPN 터널이 연결된 뒤 보호 상태가 표시됩니다',
                                  'Protection appears only after the tunnel is connected',
                                  '仅在 VPN 隧道实际连接后显示保护状态',
                                  'تظهر الحماية بعد اتصال نفق VPN فعليًا',
                                ),
                          style: const TextStyle(
                            color: _muted,
                            fontSize: 11,
                            height: 1.4,
                          ),
                        ),
                      ],
                    ),
                  ),
                  _StatusOrb(
                    connected: protected,
                    connecting: coreStatus == CoreStatus.connecting,
                  ),
                ],
              ),
              const SizedBox(height: 14),
              _Panel(
                padding: const EdgeInsets.fromLTRB(14, 12, 14, 14),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Row(
                      children: [
                        Text(
                          _t(
                            context,
                            '실시간 신호',
                            'LIVE SIGNAL',
                            '实时信号',
                            'الإشارة المباشرة',
                          ),
                          style: const TextStyle(
                            color: _muted,
                            fontSize: 9,
                            letterSpacing: 1.4,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const Spacer(),
                        if (elapsed != null)
                          _TinyBadge(icon: Icons.timer_outlined, text: elapsed),
                      ],
                    ),
                    const SizedBox(height: 2),
                    const SizedBox(height: 68, child: _SignalWave()),
                    Row(
                      children: [
                        Expanded(
                          child: _Metric(
                            label: _t(
                              context,
                              'PING',
                              'PING',
                              '延迟',
                              'الاستجابة',
                            ),
                            value: ping != null && ping > 0 ? '$ping' : '—',
                            suffix: ping != null && ping > 0 ? 'ms' : '',
                          ),
                        ),
                        Container(width: 1, height: 34, color: _line),
                        Expanded(
                          child: _Metric(
                            label: _t(
                              context,
                              '선택 노드',
                              'SELECTED NODE',
                              '当前节点',
                              'العقدة المحددة',
                            ),
                            value:
                                selected?.proxy.name ??
                                _t(context, '선택 없음', 'None', '未选择', 'لا يوجد'),
                            compact: true,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              SizedBox(
                height: 54,
                child: FilledButton.icon(
                  onPressed: profile == null ? onSettings : onToggle,
                  icon: Icon(
                    protected || running
                        ? Icons.stop_rounded
                        : Icons.shield_outlined,
                    size: 20,
                  ),
                  label: Text(
                    profile == null
                        ? _t(
                            context,
                            '구독 추가하기',
                            'Add a subscription',
                            '添加订阅',
                            'إضافة اشتراك',
                          )
                        : running && coreStatus == CoreStatus.connecting
                        ? _t(
                            context,
                            '연결 취소',
                            'Cancel connection',
                            '取消连接',
                            'إلغاء الاتصال',
                          )
                        : protected
                        ? _t(
                            context,
                            '연결 해제',
                            'Disconnect',
                            '断开连接',
                            'قطع الاتصال',
                          )
                        : _t(
                            context,
                            'VPN 연결',
                            'Connect VPN',
                            '连接 VPN',
                            'اتصال VPN',
                          ),
                  ),
                  style: FilledButton.styleFrom(
                    backgroundColor: protected
                        ? const Color(0xFF18251D)
                        : _green,
                    foregroundColor: protected ? _green : _bg,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(16),
                    ),
                    textStyle: const TextStyle(
                      fontWeight: FontWeight.w800,
                      fontSize: 15,
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 14),
              _SectionTitle(
                title: _t(
                  context,
                  '현재 연결 경로',
                  'CURRENT ROUTE',
                  '当前连接路径',
                  'المسار الحالي',
                ),
                action: _t(
                  context,
                  '서버 보기',
                  'View servers',
                  '查看节点',
                  'عرض الخوادم',
                ),
                onAction: onServers,
              ),
              const SizedBox(height: 8),
              _Panel(
                onTap: onServers,
                padding: const EdgeInsets.all(14),
                child: Row(
                  children: [
                    Container(
                      width: 40,
                      height: 40,
                      decoration: BoxDecoration(
                        color: const Color(0xFF17251B),
                        borderRadius: BorderRadius.circular(13),
                      ),
                      child: const Icon(
                        Icons.public_rounded,
                        color: _green,
                        size: 20,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            selected?.proxy.name ??
                                _t(
                                  context,
                                  '노드 선택 필요',
                                  'Choose a node',
                                  '请选择节点',
                                  'اختر عقدة',
                                ),
                            style: const TextStyle(
                              fontWeight: FontWeight.w700,
                              fontSize: 13,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            selected == null
                                ? _t(
                                    context,
                                    '구독에 포함된 실제 노드가 여기에 표시됩니다',
                                    'Nodes from your subscription appear here',
                                    '订阅中的真实节点会显示在这里',
                                    'ستظهر هنا العقد الفعلية من اشتراكك',
                                  )
                                : '${selected.proxy.type.toUpperCase()}  ·  ${selected.group.name}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(color: _muted, fontSize: 10),
                          ),
                        ],
                      ),
                    ),
                    const Icon(Icons.chevron_right_rounded, color: _muted),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              _SectionTitle(
                title: _t(
                  context,
                  '출구 IP 품질',
                  'EXIT IP QUALITY',
                  '出口 IP 质量',
                  'جودة IP الخروج',
                ),
                action: protected
                    ? _t(context, '새로 고침', 'Refresh', '刷新', 'تحديث')
                    : null,
                onAction: protected ? onRefreshIp : null,
              ),
              const SizedBox(height: 8),
              _IpQualityCard(
                connected: protected,
                isLoading: ippure?.isLoading ?? false,
                hasError: ippure?.hasError ?? false,
                expectedIp: ipInfo?.ip,
                info: ippure?.value,
                onRefresh: onRefreshIp,
              ),
              const SizedBox(height: 14),
              _ServiceCheckCard(connected: protected),
            ],
          ),
        ),
      ],
    );
  }
}

class _ServersTab extends ConsumerStatefulWidget {
  const _ServersTab({
    required this.protocolFilter,
    required this.onProtocolFilter,
    required this.favorites,
    required this.onFavorite,
  });
  final String protocolFilter;
  final ValueChanged<String> onProtocolFilter;
  final Set<String> favorites;
  final ValueChanged<String> onFavorite;

  @override
  ConsumerState<_ServersTab> createState() => _ServersTabState();
}

class _ServersTabState extends ConsumerState<_ServersTab> {
  final TextEditingController _searchController = TextEditingController();
  String _query = '';
  bool _onlyFavorites = false;

  @override
  Widget build(BuildContext context) {
    final groups = ref.watch(currentGroupsStateProvider).value;
    final selectedMap = ref.watch(selectedMapProvider);
    final profile = ref.watch(currentProfileProvider);
    final hasNodes = groups.any((group) => group.all.isNotEmpty);

    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(18, 4, 18, 24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            _t(context, '노드 선택', 'SELECT A NODE', '选择节点', 'اختر عقدة'),
            style: const TextStyle(
              color: _muted,
              fontSize: 10,
              letterSpacing: 1.8,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 6),
          Text(
            _t(context, '서버', 'Servers', '节点', 'الخوادم'),
            style: const TextStyle(fontSize: 25, fontWeight: FontWeight.w800),
          ),
          const SizedBox(height: 4),
          Text(
            profile == null
                ? _t(
                    context,
                    '로그인 없이 구독 링크를 가져와 노드를 추가할 수 있습니다',
                    'Import nodes by subscription link; no account login is needed',
                    '可通过订阅链接导入节点，无需登录账号',
                    'استورد العقد عبر رابط اشتراك دون تسجيل دخول',
                  )
                : _t(
                    context,
                    '현재 프로필의 노드를 선택하고 지연을 확인하세요',
                    'Choose a node from the active profile and measure latency',
                    '选择当前配置中的节点并测量延迟',
                    'اختر عقدة من الملف النشط وقِس زمن الاستجابة',
                  ),
            style: const TextStyle(color: _muted, fontSize: 11),
          ),
          const SizedBox(height: 14),
          TextField(
            controller: _searchController,
            onChanged: (value) =>
                setState(() => _query = value.trim().toLowerCase()),
            style: const TextStyle(color: _text, fontSize: 13),
            decoration: InputDecoration(
              hintText: _t(
                context,
                '노드 또는 그룹 검색',
                'Search nodes or groups',
                '搜索节点或策略组',
                'ابحث عن عقدة أو مجموعة',
              ),
              hintStyle: const TextStyle(color: _muted, fontSize: 12),
              prefixIcon: const Icon(
                Icons.search_rounded,
                color: _muted,
                size: 19,
              ),
              suffixIcon: _query.isEmpty
                  ? null
                  : IconButton(
                      onPressed: () {
                        _searchController.clear();
                        setState(() => _query = '');
                      },
                      icon: const Icon(
                        Icons.close_rounded,
                        color: _muted,
                        size: 18,
                      ),
                    ),
              filled: true,
              fillColor: _panel,
              contentPadding: const EdgeInsets.symmetric(vertical: 12),
              border: OutlineInputBorder(
                borderRadius: BorderRadius.circular(14),
                borderSide: const BorderSide(color: _line),
              ),
              enabledBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(14),
                borderSide: const BorderSide(color: _line),
              ),
              focusedBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(14),
                borderSide: const BorderSide(color: _greenDim),
              ),
            ),
          ),
          const SizedBox(height: 10),
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: [
                _FilterPill(
                  label: _t(context, '전체', 'All', '全部', 'الكل'),
                  selected: widget.protocolFilter == 'all',
                  onTap: () => widget.onProtocolFilter('all'),
                ),
                const SizedBox(width: 7),
                _FilterPill(
                  label: 'Hysteria 2',
                  selected: widget.protocolFilter == 'hysteria2',
                  onTap: () => widget.onProtocolFilter('hysteria2'),
                ),
                const SizedBox(width: 7),
                _FilterPill(
                  label: 'VLESS',
                  selected: widget.protocolFilter == 'vless',
                  onTap: () => widget.onProtocolFilter('vless'),
                ),
                const SizedBox(width: 7),
                _FilterPill(
                  label: _t(context, '기타', 'Other', '其他', 'أخرى'),
                  selected: widget.protocolFilter == 'other',
                  onTap: () => widget.onProtocolFilter('other'),
                ),
                const SizedBox(width: 7),
                _FilterPill(
                  label: _t(context, '즐겨찾기', 'Favorites', '收藏', 'المفضلة'),
                  selected: _onlyFavorites,
                  icon: Icons.star_rounded,
                  onTap: () => setState(() => _onlyFavorites = !_onlyFavorites),
                ),
              ],
            ),
          ),
          const SizedBox(height: 15),
          if (!hasNodes)
            _EmptyState(
              icon: Icons.travel_explore_rounded,
              title: _t(
                context,
                '표시할 노드가 없습니다',
                'No nodes to show',
                '没有可显示的节点',
                'لا توجد عقد لعرضها',
              ),
              message: _t(
                context,
                '설정 탭에서 Clash/Mihomo 구독 링크를 추가하세요.',
                'Add a Clash/Mihomo subscription in Settings.',
                '请在设置中添加 Clash/Mihomo 订阅。',
                'أضف اشتراك Clash/Mihomo من الإعدادات.',
              ),
            )
          else
            for (final group in groups)
              _buildGroup(context, group, selectedMap),
        ],
      ),
    );
  }

  Widget _buildGroup(
    BuildContext context,
    Group group,
    Map<String, String> selectedMap,
  ) {
    final items = group.all.where((proxy) {
      final protocol = proxy.type.toLowerCase();
      final protocolMatches = switch (widget.protocolFilter) {
        'hysteria2' => protocol == 'hysteria2' || protocol == 'hy2',
        'vless' => protocol == 'vless',
        'other' =>
          protocol != 'hysteria2' && protocol != 'hy2' && protocol != 'vless',
        _ => true,
      };
      final favoriteMatches =
          !_onlyFavorites ||
          widget.favorites.contains(_favoriteKey(group.name, proxy.name));
      final queryMatches =
          _query.isEmpty ||
          proxy.name.toLowerCase().contains(_query) ||
          protocol.contains(_query) ||
          group.name.toLowerCase().contains(_query);
      return protocolMatches && favoriteMatches && queryMatches;
    }).toList();
    if (items.isEmpty) return const SizedBox.shrink();
    final chosen = group.getCurrentSelectedName(selectedMap[group.name] ?? '');
    return Padding(
      padding: const EdgeInsets.only(bottom: 15),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  group.name,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: const TextStyle(
                    fontSize: 13,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
              _TinyBadge(text: group.type.value.toUpperCase()),
              const SizedBox(width: 6),
              IconButton(
                tooltip: _t(
                  context,
                  '그룹 지연 측정',
                  'Test group latency',
                  '测试组内延迟',
                  'اختبار زمن استجابة المجموعة',
                ),
                visualDensity: VisualDensity.compact,
                onPressed: () => ref
                    .read(proxiesActionProvider.notifier)
                    .delayTestPageGroup(group.name),
                icon: const Icon(Icons.speed_rounded, size: 18, color: _green),
              ),
            ],
          ),
          const SizedBox(height: 7),
          for (final proxy in items)
            _ProxyRow(
              group: group,
              proxy: proxy,
              selected: chosen == proxy.name,
              favorite: widget.favorites.contains(
                _favoriteKey(group.name, proxy.name),
              ),
              canSelect: group.type == GroupType.Selector,
              onFavorite: () =>
                  widget.onFavorite(_favoriteKey(group.name, proxy.name)),
            ),
        ],
      ),
    );
  }

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }
}

class _ProxyRow extends ConsumerWidget {
  const _ProxyRow({
    required this.group,
    required this.proxy,
    required this.selected,
    required this.favorite,
    required this.canSelect,
    required this.onFavorite,
  });
  final Group group;
  final Proxy proxy;
  final bool selected;
  final bool favorite;
  final bool canSelect;
  final VoidCallback onFavorite;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final latency = ref.watch(
      delayProvider(proxyName: proxy.name, testUrl: group.testUrl),
    );
    return Container(
      margin: const EdgeInsets.only(bottom: 6),
      decoration: BoxDecoration(
        color: selected ? const Color(0xFF102017) : _panel,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: selected ? _greenDim.withValues(alpha: .7) : _line,
        ),
      ),
      child: Row(
        children: [
          Expanded(
            child: InkWell(
              borderRadius: BorderRadius.circular(14),
              onTap: canSelect
                  ? () => ref
                        .read(proxiesActionProvider.notifier)
                        .changeProxyDebounce(group.name, proxy.name)
                  : null,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(12, 11, 6, 11),
                child: Row(
                  children: [
                    Icon(
                      selected
                          ? Icons.check_circle_rounded
                          : Icons.circle_outlined,
                      size: 17,
                      color: selected ? _green : _muted.withValues(alpha: .65),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            proxy.name,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontSize: 12,
                              fontWeight: selected
                                  ? FontWeight.w700
                                  : FontWeight.w500,
                              color: _text,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            proxy.type.toUpperCase(),
                            style: const TextStyle(
                              color: _muted,
                              fontSize: 9,
                              letterSpacing: .8,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Text(
                      latency != null && latency > 0 ? '$latency ms' : '— ms',
                      style: TextStyle(
                        color: latency != null && latency > 0 ? _green : _muted,
                        fontSize: 10,
                        fontFeatures: const [FontFeature.tabularFigures()],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
          IconButton(
            tooltip: _t(
              context,
              '지연 측정',
              'Measure latency',
              '测量延迟',
              'قياس زمن الاستجابة',
            ),
            visualDensity: VisualDensity.compact,
            onPressed: () => ref
                .read(proxiesActionProvider.notifier)
                .proxyDelayTest(proxy, group.testUrl),
            icon: const Icon(Icons.refresh_rounded, size: 17, color: _muted),
          ),
          IconButton(
            tooltip: _t(context, '즐겨찾기', 'Favorite', '收藏', 'إضافة للمفضلة'),
            visualDensity: VisualDensity.compact,
            onPressed: onFavorite,
            icon: Icon(
              favorite ? Icons.star_rounded : Icons.star_outline_rounded,
              size: 18,
              color: favorite ? _amber : _muted,
            ),
          ),
          const SizedBox(width: 4),
        ],
      ),
    );
  }
}

class _SettingsTab extends ConsumerWidget {
  const _SettingsTab();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final profileList = ref.watch(profilesProvider).toList();
    final currentId = ref.watch(currentProfileIdProvider);
    final settings = ref.watch(appSettingProvider);
    final selectedLocale =
        settings.locale ?? Localizations.localeOf(context).languageCode;

    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(18, 4, 18, 26),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            _t(context, '앱 환경설정', 'APP PREFERENCES', '应用设置', 'إعدادات التطبيق'),
            style: const TextStyle(
              color: _muted,
              fontSize: 10,
              letterSpacing: 1.8,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 6),
          Text(
            _t(context, '설정', 'Settings', '设置', 'الإعدادات'),
            style: const TextStyle(fontSize: 25, fontWeight: FontWeight.w800),
          ),
          const SizedBox(height: 16),
          _SectionTitle(
            title: _t(context, '구독 프로필', 'SUBSCRIPTIONS', '订阅配置', 'الاشتراكات'),
          ),
          const SizedBox(height: 8),
          _Panel(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  children: [
                    const Icon(Icons.link_rounded, color: _green, size: 19),
                    const SizedBox(width: 9),
                    Expanded(
                      child: Text(
                        _t(
                          context,
                          '로그인 없이 구독 링크 가져오기',
                          'Import a link without signing in',
                          '无需登录即可导入订阅链接',
                          'استيراد رابط دون تسجيل الدخول',
                        ),
                        style: const TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 5),
                Text(
                  _t(
                    context,
                    'XBoard 링크는 Meta 형식(Clash/Mihomo)으로 요청합니다.',
                    'XBoard links request the Meta (Clash/Mihomo) format.',
                    'XBoard 链接将请求 Meta（Clash/Mihomo）格式。',
                    'تُطلب روابط XBoard بتنسيق Meta ‏(Clash/Mihomo).',
                  ),
                  style: const TextStyle(
                    color: _muted,
                    fontSize: 10,
                    height: 1.4,
                  ),
                ),
                const SizedBox(height: 12),
                FilledButton.icon(
                  onPressed: () => _showImportDialog(context, ref),
                  icon: const Icon(Icons.add_link_rounded, size: 18),
                  label: Text(
                    _t(
                      context,
                      '구독 링크 추가',
                      'Add subscription link',
                      '添加订阅链接',
                      'إضافة رابط اشتراك',
                    ),
                  ),
                  style: FilledButton.styleFrom(
                    backgroundColor: _green,
                    foregroundColor: _bg,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),
          if (profileList.isEmpty)
            _EmptyState(
              icon: Icons.inbox_outlined,
              title: _t(
                context,
                '등록된 구독이 없습니다',
                'No subscriptions yet',
                '尚无订阅',
                'لا توجد اشتراكات بعد',
              ),
              message: _t(
                context,
                '추가한 프로필은 이 기기에 저장됩니다.',
                'Imported profiles are stored on this device.',
                '导入的配置保存在此设备上。',
                'تُحفظ الملفات المستوردة على هذا الجهاز.',
              ),
            )
          else
            for (final profile in profileList)
              _ProfileRow(
                profile: profile,
                selected: profile.id == currentId,
                onSelect: () =>
                    ref.read(currentProfileIdProvider.notifier).value =
                        profile.id,
                onUpdate: () => _updateProfile(context, ref, profile),
                onDelete: () => _deleteProfile(context, ref, profile),
              ),
          const SizedBox(height: 16),
          _SectionTitle(
            title: _t(
              context,
              '앱 설정',
              'APP SETTINGS',
              '应用设置',
              'إعدادات التطبيق',
            ),
          ),
          const SizedBox(height: 8),
          _Panel(
            padding: const EdgeInsets.fromLTRB(14, 4, 10, 4),
            child: SwitchListTile.adaptive(
              contentPadding: EdgeInsets.zero,
              value: settings.autoRun,
              activeThumbColor: _green,
              title: Text(
                _t(
                  context,
                  '앱 시작 시 자동 연결',
                  'Connect when the app starts',
                  '应用启动时自动连接',
                  'الاتصال عند بدء التطبيق',
                ),
                style: const TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                ),
              ),
              subtitle: Text(
                _t(
                  context,
                  '저장된 프로필을 사용합니다',
                  'Uses the selected profile',
                  '使用当前选中的配置',
                  'يستخدم الملف الشخصي المحدد',
                ),
                style: const TextStyle(color: _muted, fontSize: 10),
              ),
              onChanged: (value) => ref
                  .read(appSettingProvider.notifier)
                  .update((state) => state.copyWith(autoRun: value)),
            ),
          ),
          const SizedBox(height: 12),
          Text(
            _t(context, '언어', 'LANGUAGE', '语言', 'اللغة'),
            style: const TextStyle(
              color: _muted,
              fontSize: 9,
              letterSpacing: 1.4,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 7,
            runSpacing: 7,
            children:
                [
                      _LocaleChip(
                        label: '한국어',
                        code: 'ko',
                        selected: selectedLocale.startsWith('ko'),
                      ),
                      _LocaleChip(
                        label: 'English',
                        code: 'en',
                        selected: selectedLocale.startsWith('en'),
                      ),
                      _LocaleChip(
                        label: '简体中文',
                        code: 'zh',
                        selected: selectedLocale.startsWith('zh'),
                      ),
                      _LocaleChip(
                        label: 'العربية',
                        code: 'ar',
                        selected: selectedLocale.startsWith('ar'),
                      ),
                    ]
                    .map(
                      (chip) => GestureDetector(
                        onTap: () => ref
                            .read(appSettingProvider.notifier)
                            .update(
                              (state) => state.copyWith(locale: chip.code),
                            ),
                        child: chip,
                      ),
                    )
                    .toList(),
          ),
          const SizedBox(height: 15),
          _Panel(
            padding: const EdgeInsets.all(14),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Icon(
                  Icons.verified_user_outlined,
                  color: _green,
                  size: 19,
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        _t(
                          context,
                          '터널 권한',
                          'VPN permissions',
                          'VPN 权限',
                          'أذونات VPN',
                        ),
                        style: const TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const SizedBox(height: 5),
                      Text(
                        _t(
                          context,
                          'VPN 권한과 상시 연결 옵션은 Android 시스템 설정에서 관리됩니다.',
                          'VPN permission and always-on options are managed in Android system settings.',
                          'VPN 权限和始终开启选项由 Android 系统设置管理。',
                          'تُدار أذونات VPN وخيارات الاتصال الدائم من إعدادات نظام Android.',
                        ),
                        style: const TextStyle(
                          color: _muted,
                          fontSize: 10,
                          height: 1.45,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 15),
          Center(
            child: Text(
              'SPEAC  ·  ${globalState.packageInfo.version}  ·  Mihomo / GPL-3.0',
              style: const TextStyle(
                color: _muted,
                fontSize: 9,
                letterSpacing: .6,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _ProfileRow extends StatelessWidget {
  const _ProfileRow({
    required this.profile,
    required this.selected,
    required this.onSelect,
    required this.onUpdate,
    required this.onDelete,
  });
  final Profile profile;
  final bool selected;
  final VoidCallback onSelect;
  final VoidCallback onUpdate;
  final VoidCallback onDelete;

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 7),
      decoration: BoxDecoration(
        color: selected ? const Color(0xFF102017) : _panel,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: selected ? _greenDim.withValues(alpha: .7) : _line,
        ),
      ),
      child: Row(
        children: [
          Expanded(
            child: InkWell(
              borderRadius: BorderRadius.circular(14),
              onTap: onSelect,
              child: Padding(
                padding: const EdgeInsets.all(12),
                child: Row(
                  children: [
                    Icon(
                      selected
                          ? Icons.radio_button_checked_rounded
                          : Icons.radio_button_off_rounded,
                      color: selected ? _green : _muted,
                      size: 18,
                    ),
                    const SizedBox(width: 9),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            profile.label,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              fontSize: 12,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            profile.type == ProfileType.url
                                ? _t(
                                    context,
                                    '구독 주소 저장됨',
                                    'Subscription link stored',
                                    '订阅链接已保存',
                                    'تم حفظ رابط الاشتراك',
                                  )
                                : _t(
                                    context,
                                    '로컬 프로필',
                                    'Local profile',
                                    '本地配置',
                                    'ملف محلي',
                                  ),
                            style: const TextStyle(color: _muted, fontSize: 9),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
          IconButton(
            onPressed: onUpdate,
            tooltip: _t(
              context,
              '프로필 업데이트',
              'Update profile',
              '更新配置',
              'تحديث الملف',
            ),
            icon: const Icon(Icons.sync_rounded, color: _muted, size: 18),
          ),
          IconButton(
            onPressed: onDelete,
            tooltip: _t(
              context,
              '프로필 삭제',
              'Delete profile',
              '删除配置',
              'حذف الملف',
            ),
            icon: const Icon(
              Icons.delete_outline_rounded,
              color: _muted,
              size: 18,
            ),
          ),
          const SizedBox(width: 4),
        ],
      ),
    );
  }
}

class _LocaleChip extends StatelessWidget {
  const _LocaleChip({
    required this.label,
    required this.code,
    required this.selected,
  });
  final String label;
  final String code;
  final bool selected;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
    decoration: BoxDecoration(
      color: selected ? const Color(0xFF132219) : _panel,
      borderRadius: BorderRadius.circular(22),
      border: Border.all(color: selected ? _greenDim : _line),
    ),
    child: Text(
      label,
      style: TextStyle(
        fontSize: 10,
        color: selected ? _green : _muted,
        fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
      ),
    ),
  );
}

class _IpQualityCard extends StatelessWidget {
  const _IpQualityCard({
    required this.connected,
    required this.isLoading,
    required this.hasError,
    required this.expectedIp,
    required this.info,
    required this.onRefresh,
  });
  final bool connected;
  final bool isLoading;
  final bool hasError;
  final String? expectedIp;
  final IppureInfo? info;
  final VoidCallback onRefresh;

  @override
  Widget build(BuildContext context) {
    Widget notice(
      String text, {
      bool loading = false,
      bool canRefresh = false,
      IconData icon = Icons.info_outline_rounded,
    }) => _Panel(
      padding: const EdgeInsets.all(14),
      child: Row(
        children: [
          if (loading)
            const SizedBox(
              width: 17,
              height: 17,
              child: CircularProgressIndicator(strokeWidth: 2, color: _green),
            )
          else
            Icon(icon, color: _amber, size: 18),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              text,
              style: const TextStyle(color: _muted, fontSize: 11),
            ),
          ),
          if (canRefresh)
            IconButton(
              tooltip: _t(
                context,
                'IPPure 다시 조회',
                'Refresh IPPure',
                '重新查询 IPPure',
                'إعادة فحص IPPure',
              ),
              onPressed: onRefresh,
              icon: const Icon(Icons.refresh_rounded, color: _green, size: 19),
            ),
        ],
      ),
    );

    if (!connected) {
      return notice(
        _t(
          context,
          '터널 연결 후 IPPure에서 출구 IP를 확인합니다',
          'Connect the tunnel to check the exit IP with IPPure',
          '连接隧道后使用 IPPure 检查出口 IP',
          'اتصل بالنفق للتحقق من عنوان الخروج عبر IPPure',
        ),
        icon: Icons.lock_outline_rounded,
      );
    }
    if (isLoading && info == null) {
      return notice(
        _t(
          context,
          'IPPure에서 실제 IP 정보를 확인하는 중…',
          'Checking the current IP with IPPure…',
          '正在通过 IPPure 查询当前 IP…',
          'جارٍ التحقق من عنوان IP عبر IPPure…',
        ),
        loading: true,
      );
    }
    if (info == null) {
      return notice(
        _t(
          context,
          hasError
              ? 'IPPure 조회에 실패했습니다. 잠시 후 다시 시도하세요.'
              : 'IPPure에서 IP 정보를 받지 못했습니다.',
          hasError
              ? 'IPPure lookup failed. Try again later.'
              : 'IPPure returned no IP information.',
          hasError ? 'IPPure 查询失败，请稍后重试。' : 'IPPure 未返回 IP 信息。',
          hasError
              ? 'فشل استعلام IPPure. حاول مرة أخرى لاحقًا.'
              : 'لم يُرجع IPPure معلومات IP.',
        ),
        canRefresh: true,
      );
    }

    final result = info!;
    final routeIp = expectedIp;
    if (routeIp == null) {
      return notice(
        _t(
          context,
          '현재 노드의 출구 IP를 확인 중입니다.',
          'Waiting for the current route IP check.',
          '正在等待当前节点的出口 IP 检查。',
          'بانتظار التحقق من عنوان IP لمسار العقدة الحالي.',
        ),
        loading: isLoading,
      );
    }
    if (!_sameIp(result.ip, routeIp)) {
      return notice(
        _t(
          context,
          'IPPure 응답 IP와 노드 출구 IP가 달라 품질 값을 숨겼습니다. 경로가 안정된 뒤 다시 조회하세요.',
          'IPPure saw a different IP than the route probe, so quality fields are hidden. Refresh after the route stabilizes.',
          'IPPure 检测到的 IP 与节点出口 IP 不同，已隐藏质量数据。路线稳定后请重新查询。',
          'عنوان IP الذي رآه IPPure لا يطابق فحص المسار؛ أُخفيت بيانات الجودة. أعد الفحص بعد استقرار المسار.',
        ),
        canRefresh: true,
        icon: Icons.warning_amber_rounded,
      );
    }

    final location = [
      if (result.city != null) result.city!,
      if (result.region != null) result.region!,
      if (result.countryCode != null) result.countryCode!,
      if (result.countryCode == null && result.country != null) result.country!,
    ].join(', ');
    final notProvided = _t(context, '미제공', 'Not provided', '未提供', 'غير متاح');

    return _Panel(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      _t(
                        context,
                        '현재 출구 IP',
                        'CURRENT EXIT IP',
                        '当前出口 IP',
                        'IP الخروج الحالي',
                      ),
                      style: const TextStyle(
                        color: _muted,
                        fontSize: 9,
                        letterSpacing: 1.2,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 5),
                    Text(
                      result.ip,
                      style: const TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w800,
                        fontFeatures: [FontFeature.tabularFigures()],
                      ),
                    ),
                  ],
                ),
              ),
              if (location.isNotEmpty)
                _TinyBadge(icon: Icons.place_outlined, text: location),
              const SizedBox(width: 4),
              IconButton(
                tooltip: _t(context, 'IP 복사', 'Copy IP', '复制 IP', 'نسخ IP'),
                onPressed: () {
                  Clipboard.setData(ClipboardData(text: result.ip));
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text(
                        _t(
                          context,
                          'IP 주소를 복사했습니다.',
                          'IP address copied.',
                          '已复制 IP 地址。',
                          'تم نسخ عنوان IP.',
                        ),
                      ),
                    ),
                  );
                },
                icon: const Icon(Icons.copy_rounded, size: 16, color: _muted),
              ),
            ],
          ),
          const Padding(
            padding: EdgeInsets.symmetric(vertical: 12),
            child: Divider(height: 1, color: _line),
          ),
          Row(
            children: [
              Expanded(
                child: _QualityField(
                  label: _t(
                    context,
                    '위험 점수',
                    'Risk score',
                    '风险分数',
                    'درجة المخاطر',
                  ),
                  value: result.fraudScore?.toString() ?? notProvided,
                ),
              ),
              Expanded(
                child: _QualityField(
                  label: _t(context, '주거용 여부', 'Residential', '住宅属性', 'سكني'),
                  value: _apiBoolean(context, result.isResidential),
                ),
              ),
              Expanded(
                child: _QualityField(
                  label: _t(
                    context,
                    '방송 IP 여부',
                    'Broadcast IP',
                    '广播 IP',
                    'IP مُعلن',
                  ),
                  value: _apiBoolean(context, result.isBroadcast),
                ),
              ),
            ],
          ),
          if (result.asOrganization != null || result.asn != null) ...[
            const SizedBox(height: 10),
            Text(
              [
                if (result.asOrganization != null) result.asOrganization!,
                if (result.asn != null) 'AS${result.asn}',
              ].join('  ·  '),
              style: const TextStyle(color: _muted, fontSize: 10),
            ),
          ],
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: Text(
                  _t(
                    context,
                    'IPPure 베타 API 응답 · 값이 없으면 미제공으로 표시됩니다',
                    'IPPure beta API · missing fields stay unavailable',
                    'IPPure 测试版 API · 缺失字段将显示为未提供',
                    'واجهة IPPure تجريبية · الحقول المفقودة تبقى غير متاحة',
                  ),
                  style: const TextStyle(color: _muted, fontSize: 8),
                ),
              ),
              IconButton(
                tooltip: _t(
                  context,
                  'IPPure 다시 조회',
                  'Refresh IPPure',
                  '重新查询 IPPure',
                  'إعادة فحص IPPure',
                ),
                onPressed: onRefresh,
                icon: isLoading
                    ? const SizedBox(
                        width: 16,
                        height: 16,
                        child: CircularProgressIndicator(
                          strokeWidth: 2,
                          color: _green,
                        ),
                      )
                    : const Icon(
                        Icons.refresh_rounded,
                        color: _green,
                        size: 18,
                      ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _ServiceCheckCard extends ConsumerStatefulWidget {
  const _ServiceCheckCard({required this.connected});
  final bool connected;

  @override
  ConsumerState<_ServiceCheckCard> createState() => _ServiceCheckCardState();
}

class _ServiceCheckCardState extends ConsumerState<_ServiceCheckCard> {
  static const _targets = [
    ServiceTarget.netflix,
    ServiceTarget.youtube,
    ServiceTarget.chatgpt,
    ServiceTarget.disneyPlus,
  ];
  Map<ServiceTarget, ServiceCheck> _checks = const {};
  bool _loading = false;

  Future<void> _run() async {
    if (!widget.connected || _loading) return;
    setState(() => _loading = true);
    try {
      final results = await checkServices(
        ref.read(coreHandlerProvider),
        proxyName: routedOutbound,
        targets: _targets,
      );
      if (mounted) setState(() => _checks = results);
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              _t(
                context,
                '서비스 검사를 완료하지 못했습니다.',
                'Service checks could not be completed.',
                '无法完成服务检测。',
                'تعذر إكمال فحوصات الخدمات.',
              ),
            ),
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return _Panel(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  _t(
                    context,
                    '서비스 경로 검사',
                    'SERVICE ROUTE CHECK',
                    '服务线路检测',
                    'فحص مسار الخدمات',
                  ),
                  style: const TextStyle(
                    fontSize: 10,
                    letterSpacing: 1.1,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
              TextButton.icon(
                onPressed: widget.connected && !_loading ? _run : null,
                icon: _loading
                    ? const SizedBox(
                        width: 13,
                        height: 13,
                        child: CircularProgressIndicator(
                          strokeWidth: 1.7,
                          color: _green,
                        ),
                      )
                    : const Icon(Icons.play_arrow_rounded, size: 16),
                label: Text(
                  _t(context, '검사', 'Check', '检测', 'فحص'),
                  style: const TextStyle(fontSize: 10),
                ),
              ),
            ],
          ),
          Text(
            _t(
              context,
              '결과는 연결된 Mihomo 경로에서 직접 측정합니다.',
              'Results are measured through the active Mihomo route.',
              '结果通过当前 Mihomo 路径实测。',
              'تُقاس النتائج عبر مسار Mihomo النشط.',
            ),
            style: const TextStyle(color: _muted, fontSize: 9),
          ),
          const SizedBox(height: 9),
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              for (final target in _targets)
                _ServiceChip(
                  target: target,
                  check: _checks[target],
                  connected: widget.connected,
                ),
            ],
          ),
        ],
      ),
    );
  }
}

class _ServiceChip extends StatelessWidget {
  const _ServiceChip({
    required this.target,
    required this.check,
    required this.connected,
  });
  final ServiceTarget target;
  final ServiceCheck? check;
  final bool connected;

  @override
  Widget build(BuildContext context) {
    final color = switch (check?.status) {
      ServiceProbeStatus.available => _green,
      ServiceProbeStatus.unavailable ||
      ServiceProbeStatus.restricted ||
      ServiceProbeStatus.disallowedIsp ||
      ServiceProbeStatus.blocked ||
      ServiceProbeStatus.unsupportedRegion => _red,
      ServiceProbeStatus.timeout || ServiceProbeStatus.failed => _amber,
      _ => _muted,
    };
    final status = check == null
        ? (connected
              ? _t(context, '미검사', 'Not checked', '未检测', 'لم يُفحص')
              : _t(context, '미연결', 'Offline', '未连接', 'غير متصل'))
        : _serviceStatus(context, check!.status);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 7),
      decoration: BoxDecoration(
        color: _bg,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: color.withValues(alpha: .32)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(Icons.circle, size: 6, color: color),
          const SizedBox(width: 6),
          Text(
            target.label,
            style: const TextStyle(fontSize: 9, fontWeight: FontWeight.w700),
          ),
          const SizedBox(width: 6),
          Text(status, style: TextStyle(fontSize: 8, color: color)),
          if (check?.delay case final delay? when delay > 0) ...[
            const SizedBox(width: 5),
            Text(
              '${check!.delay}ms',
              style: const TextStyle(fontSize: 8, color: _muted),
            ),
          ],
        ],
      ),
    );
  }
}

class _SignalWave extends StatefulWidget {
  const _SignalWave();

  @override
  State<_SignalWave> createState() => _SignalWaveState();
}

class _SignalWaveState extends State<_SignalWave>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller = AnimationController(
    vsync: this,
    duration: const Duration(seconds: 5),
  )..repeat();

  @override
  Widget build(BuildContext context) {
    final protected =
        context.findAncestorStateOfType<_SpeacHomePageState>()?.ref.read(
          isStartProvider,
        ) ??
        false;
    return AnimatedBuilder(
      animation: _controller,
      builder: (_, _) => CustomPaint(
        painter: _SignalPainter(progress: _controller.value, active: protected),
        child: const SizedBox.expand(),
      ),
    );
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }
}

class _SignalPainter extends CustomPainter {
  const _SignalPainter({required this.progress, required this.active});
  final double progress;
  final bool active;

  @override
  void paint(Canvas canvas, Size size) {
    const columns = 48;
    const rows = 5;
    final width = size.width / (columns + 1);
    final height = size.height / (rows + 1);
    final base = active ? _green : _muted;
    for (var x = 0; x < columns; x++) {
      final phase = x / columns * math.pi * 3.2 + progress * math.pi * 2;
      final envelope = .22 + .78 * math.sin(x / columns * math.pi);
      final wave = math.sin(phase) * envelope;
      for (var y = 0; y < rows; y++) {
        final rowOffset = (y - (rows - 1) / 2) * 5.0;
        final yy = size.height / 2 + rowOffset + wave * height * .75;
        final opacity = (active ? .16 : .11) + .45 * envelope;
        canvas.drawCircle(
          Offset(width * (x + 1), yy),
          (x % 4 == 0 && y == 2) ? 1.55 : 1.05,
          Paint()
            ..color = base.withValues(
              alpha: opacity.clamp(0.0, .75).toDouble(),
            ),
        );
      }
    }
  }

  @override
  bool shouldRepaint(covariant _SignalPainter oldDelegate) =>
      oldDelegate.progress != progress || oldDelegate.active != active;
}

class _DottedWorldPainter extends CustomPainter {
  const _DottedWorldPainter({required this.connected});
  final bool connected;

  @override
  void paint(Canvas canvas, Size size) {
    final scale = math.min(size.width / 390, size.height / 700);
    final mapWidth = size.width * .78;
    final mapHeight = size.height * .34;
    final left = size.width * .11;
    final top = size.height * .13;
    final color = (connected ? _green : _greenDim).withValues(alpha: .12);
    final continents = <List<Offset>>[
      [
        const Offset(.03, .24),
        const Offset(.10, .10),
        const Offset(.24, .05),
        const Offset(.34, .14),
        const Offset(.31, .28),
        const Offset(.23, .36),
        const Offset(.18, .53),
        const Offset(.09, .45),
      ],
      [
        const Offset(.23, .50),
        const Offset(.34, .48),
        const Offset(.40, .59),
        const Offset(.37, .78),
        const Offset(.31, .98),
        const Offset(.24, .83),
        const Offset(.20, .64),
      ],
      [
        const Offset(.43, .18),
        const Offset(.50, .10),
        const Offset(.59, .13),
        const Offset(.61, .22),
        const Offset(.56, .32),
        const Offset(.49, .30),
      ],
      [
        const Offset(.48, .34),
        const Offset(.60, .32),
        const Offset(.66, .42),
        const Offset(.63, .66),
        const Offset(.55, .80),
        const Offset(.47, .66),
        const Offset(.45, .48),
      ],
      [
        const Offset(.61, .14),
        const Offset(.75, .07),
        const Offset(.95, .15),
        const Offset(.99, .32),
        const Offset(.89, .45),
        const Offset(.80, .40),
        const Offset(.72, .54),
        const Offset(.65, .37),
      ],
      [
        const Offset(.78, .61),
        const Offset(.91, .61),
        const Offset(.98, .70),
        const Offset(.94, .82),
        const Offset(.84, .80),
      ],
    ];
    final paths = continents.map((points) {
      final path = Path()
        ..moveTo(
          left + points.first.dx * mapWidth,
          top + points.first.dy * mapHeight,
        );
      for (final point in points.skip(1)) {
        path.lineTo(left + point.dx * mapWidth, top + point.dy * mapHeight);
      }
      return path..close();
    }).toList();
    final gap = (2.5 * scale).clamp(2.0, 4.0).toDouble();
    for (var y = top; y < top + mapHeight; y += gap) {
      for (var x = left; x < left + mapWidth; x += gap) {
        final point = Offset(x, y);
        if (paths.any((path) => path.contains(point))) {
          canvas.drawCircle(point, .8, Paint()..color = color);
        }
      }
    }
  }

  @override
  bool shouldRepaint(covariant _DottedWorldPainter oldDelegate) =>
      oldDelegate.connected != connected;
}

class _StatusOrb extends StatelessWidget {
  const _StatusOrb({required this.connected, required this.connecting});
  final bool connected;
  final bool connecting;

  @override
  Widget build(BuildContext context) {
    final color = connected
        ? _green
        : connecting
        ? _amber
        : _muted;
    return Container(
      width: 54,
      height: 54,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: color.withValues(alpha: .07),
        border: Border.all(color: color.withValues(alpha: .35)),
        boxShadow: [
          BoxShadow(
            color: color.withValues(alpha: connected ? .18 : .05),
            blurRadius: 22,
            spreadRadius: 2,
          ),
        ],
      ),
      child: Icon(
        connected ? Icons.shield_rounded : Icons.shield_outlined,
        color: color,
        size: 24,
      ),
    );
  }
}

class _Panel extends StatelessWidget {
  const _Panel({
    required this.child,
    this.padding = const EdgeInsets.all(12),
    this.onTap,
  });
  final Widget child;
  final EdgeInsetsGeometry padding;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final content = Container(
      padding: padding,
      decoration: BoxDecoration(
        color: _panel.withValues(alpha: .96),
        borderRadius: BorderRadius.circular(17),
        border: Border.all(color: _line),
      ),
      child: child,
    );
    return onTap == null
        ? content
        : InkWell(
            onTap: onTap,
            borderRadius: BorderRadius.circular(17),
            child: content,
          );
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle({required this.title, this.action, this.onAction});
  final String title;
  final String? action;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) => Row(
    children: [
      Expanded(
        child: Text(
          title,
          style: const TextStyle(
            color: _muted,
            fontSize: 9,
            letterSpacing: 1.25,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      if (action != null && onAction != null)
        InkWell(
          onTap: onAction,
          borderRadius: BorderRadius.circular(8),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 3),
            child: Text(
              action!,
              style: const TextStyle(
                color: _green,
                fontSize: 9,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ),
    ],
  );
}

class _Metric extends StatelessWidget {
  const _Metric({
    required this.label,
    required this.value,
    this.suffix = '',
    this.compact = false,
  });
  final String label;
  final String value;
  final String suffix;
  final bool compact;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: [
        Text(
          label,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(color: _muted, fontSize: 8, letterSpacing: .9),
        ),
        const SizedBox(height: 4),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Flexible(
              child: Text(
                value,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  color: _text,
                  fontSize: compact ? 11 : 20,
                  fontWeight: FontWeight.w800,
                  fontFeatures: const [FontFeature.tabularFigures()],
                ),
              ),
            ),
            if (suffix.isNotEmpty) ...[
              const SizedBox(width: 4),
              Text(suffix, style: const TextStyle(color: _muted, fontSize: 9)),
            ],
          ],
        ),
      ],
    ),
  );
}

class _TinyBadge extends StatelessWidget {
  const _TinyBadge({this.icon, required this.text});
  final IconData? icon;
  final String text;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
    decoration: BoxDecoration(
      color: const Color(0xFF142018),
      borderRadius: BorderRadius.circular(9),
      border: Border.all(color: _line),
    ),
    child: Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (icon != null) ...[
          Icon(icon, size: 11, color: _green),
          const SizedBox(width: 4),
        ],
        Text(
          text,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(
            color: _green,
            fontSize: 9,
            fontWeight: FontWeight.w700,
          ),
        ),
      ],
    ),
  );
}

class _QualityField extends StatelessWidget {
  const _QualityField({required this.label, required this.value});
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      Text(
        label,
        style: const TextStyle(color: _muted, fontSize: 8, letterSpacing: .8),
      ),
      const SizedBox(height: 4),
      Text(
        value,
        style: const TextStyle(
          color: _text,
          fontSize: 11,
          fontWeight: FontWeight.w700,
        ),
      ),
    ],
  );
}

class _FilterPill extends StatelessWidget {
  const _FilterPill({
    required this.label,
    required this.selected,
    required this.onTap,
    this.icon,
  });
  final String label;
  final bool selected;
  final VoidCallback onTap;
  final IconData? icon;

  @override
  Widget build(BuildContext context) => InkWell(
    onTap: onTap,
    borderRadius: BorderRadius.circular(20),
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: 11, vertical: 8),
      decoration: BoxDecoration(
        color: selected ? const Color(0xFF14271A) : _panel,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: selected ? _greenDim : _line),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[
            Icon(icon, size: 13, color: selected ? _green : _muted),
            const SizedBox(width: 5),
          ],
          Text(
            label,
            style: TextStyle(
              color: selected ? _green : _muted,
              fontSize: 9,
              fontWeight: FontWeight.w600,
            ),
          ),
        ],
      ),
    ),
  );
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({
    required this.icon,
    required this.title,
    required this.message,
  });
  final IconData icon;
  final String title;
  final String message;

  @override
  Widget build(BuildContext context) => _Panel(
    padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 22),
    child: Column(
      children: [
        Icon(icon, size: 26, color: _greenDim),
        const SizedBox(height: 9),
        Text(
          title,
          textAlign: TextAlign.center,
          style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 5),
        Text(
          message,
          textAlign: TextAlign.center,
          style: const TextStyle(color: _muted, fontSize: 10, height: 1.45),
        ),
      ],
    ),
  );
}

({Group group, Proxy proxy})? _activeNode(
  List<Group> groups,
  Map<String, String> selectedMap,
) {
  for (final group in groups) {
    final selectedName = group.getCurrentSelectedName(
      selectedMap[group.name] ?? '',
    );
    if (selectedName.isEmpty) continue;
    for (final proxy in group.all) {
      if (proxy.name == selectedName) return (group: group, proxy: proxy);
    }
  }
  return null;
}

String _favoriteKey(String group, String proxy) => '$group|$proxy';

String _elapsed(int elapsedSeconds) {
  final seconds = elapsedSeconds.clamp(0, 86400000);
  final hours = (seconds ~/ 3600).toString().padLeft(2, '0');
  final minutes = (seconds ~/ 60 % 60).toString().padLeft(2, '0');
  final remain = (seconds % 60).toString().padLeft(2, '0');
  return '$hours:$minutes:$remain';
}

bool _sameIp(String left, String right) =>
    left.trim().toLowerCase() == right.trim().toLowerCase();

String _apiBoolean(BuildContext context, bool? value) => switch (value) {
  null => _t(context, '미제공', 'Not provided', '未提供', 'غير متاح'),
  true => _t(context, '예', 'Yes', '是', 'نعم'),
  false => _t(context, '아니요', 'No', '否', 'لا'),
};

String _serviceStatus(BuildContext context, ServiceProbeStatus status) =>
    switch (status) {
      ServiceProbeStatus.available => _t(
        context,
        '이용 가능',
        'Available',
        '可访问',
        'متاح',
      ),
      ServiceProbeStatus.unavailable => _t(
        context,
        '접근 불가',
        'Unavailable',
        '无法访问',
        'غير متاح',
      ),
      ServiceProbeStatus.restricted => _t(
        context,
        '제한',
        'Restricted',
        '受限',
        'مقيّد',
      ),
      ServiceProbeStatus.disallowedIsp => _t(
        context,
        'ISP 제한',
        'ISP blocked',
        'ISP 限制',
        'حظر ISP',
      ),
      ServiceProbeStatus.blocked => _t(
        context,
        '차단',
        'Blocked',
        '已阻止',
        'محظور',
      ),
      ServiceProbeStatus.unsupportedRegion => _t(
        context,
        '지역 미지원',
        'Region unsupported',
        '地区不支持',
        'المنطقة غير مدعومة',
      ),
      ServiceProbeStatus.originalsOnly => _t(
        context,
        '일부 콘텐츠',
        'Limited catalog',
        '目录受限',
        'كتالوج محدود',
      ),
      ServiceProbeStatus.comingSoon => _t(
        context,
        '확인 중',
        'Pending',
        '待确认',
        'قيد الانتظار',
      ),
      ServiceProbeStatus.timeout => _t(
        context,
        '시간 초과',
        'Timeout',
        '超时',
        'انتهت المهلة',
      ),
      ServiceProbeStatus.failed => _t(
        context,
        '검사 실패',
        'Check failed',
        '检测失败',
        'فشل الفحص',
      ),
    };

Future<void> _showImportDialog(BuildContext context, WidgetRef ref) async {
  final controller = TextEditingController();
  final raw = await showDialog<String>(
    context: context,
    builder: (dialogContext) =>
        AlertDialog(
          backgroundColor: _panel,
          title: Text(
            _t(
              context,
              '구독 링크 추가',
              'Add subscription link',
              '添加订阅链接',
              'إضافة رابط اشتراك',
            ),
          ),
          content: TextField(
            controller: controller,
            autofocus: true,
            keyboardType: TextInputType.url,
            autocorrect: false,
            enableSuggestions: false,
            decoration: InputDecoration(
              hintText: 'https://…',
              hintStyle: const TextStyle(color: _muted),
              filled: true,
              fillColor: _bg,
              border: OutlineInputBorder(
                borderRadius: BorderRadius.circular(12),
                borderSide: const BorderSide(color: _line),
              ),
              enabledBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(12),
                borderSide: const BorderSide(color: _line),
              ),
              focusedBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(12),
                borderSide: const BorderSide(color: _greenDim),
              ),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext),
              child: Text(_t(context, '취소', 'Cancel', '取消', 'إلغاء')),
            ),
            FilledButton(
              onPressed: () => Navigator.pop(dialogContext, controller.text),
              child: Text(_t(context, '가져오기', 'Import', '导入', 'استيراد')),
            ),
          ],
        ),
  );
  final input = raw?.trim() ?? '';
  controller.dispose();
  if (input.isEmpty || !context.mounted) return;

  final candidate = input.contains('://') ? input : 'https://$input';
  final uri = Uri.tryParse(candidate);
  if (uri == null ||
      !uri.hasAuthority ||
      !{'http', 'https'}.contains(uri.scheme.toLowerCase())) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          _t(
            context,
            '유효한 HTTP/HTTPS 구독 주소를 입력하세요.',
            'Enter a valid HTTP/HTTPS subscription link.',
            '请输入有效的 HTTP/HTTPS 订阅链接。',
            'أدخل رابط اشتراك HTTP/HTTPS صالحًا.',
          ),
        ),
      ),
    );
    return;
  }

  final before = {for (final profile in ref.read(profilesProvider)) profile.id};
  final normalized = normalizeXboardSubscriptionUrl(uri.toString());
  await ref
      .read(profilesActionProvider.notifier)
      .addProfileFromLink(normalized, label: uri.host);
  if (!context.mounted) return;
  final added = ref
      .read(profilesProvider)
      .where((profile) => !before.contains(profile.id))
      .toList();
  if (added.isNotEmpty) {
    final profile = added.last;
    ref.read(currentProfileIdProvider.notifier).value = profile.id;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          _t(
            context,
            '구독을 가져왔습니다.',
            'Subscription imported.',
            '已导入订阅。',
            'تم استيراد الاشتراك.',
          ),
        ),
      ),
    );
  }
}

Future<void> _updateProfile(
  BuildContext context,
  WidgetRef ref,
  Profile profile,
) async {
  try {
    await ref
        .read(profilesActionProvider.notifier)
        .updateProfile(profile, showLoading: true);
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            _t(
              context,
              '프로필을 업데이트했습니다.',
              'Profile updated.',
              '配置已更新。',
              'تم تحديث الملف.',
            ),
          ),
        ),
      );
    }
  } catch (_) {
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            _t(
              context,
              '업데이트에 실패했습니다. 연결 상태를 확인하세요.',
              'Update failed. Check the connection.',
              '更新失败，请检查连接。',
              'فشل التحديث. تحقق من الاتصال.',
            ),
          ),
        ),
      );
    }
  }
}

Future<void> _deleteProfile(
  BuildContext context,
  WidgetRef ref,
  Profile profile,
) async {
  final confirmed = await showDialog<bool>(
    context: context,
    builder: (dialogContext) => AlertDialog(
      backgroundColor: _panel,
      title: Text(_t(context, '프로필 삭제', 'Delete profile', '删除配置', 'حذف الملف')),
      content: Text(
        _t(
          context,
          '“${profile.label}” 프로필과 이 기기에 저장된 구독을 삭제할까요?',
          'Delete “${profile.label}” and its locally stored subscription?',
          '删除“${profile.label}”及此设备上保存的订阅吗？',
          'هل تريد حذف “${profile.label}” والاشتراك المحفوظ محليًا؟',
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(dialogContext, false),
          child: Text(_t(context, '취소', 'Cancel', '取消', 'إلغاء')),
        ),
        FilledButton(
          onPressed: () => Navigator.pop(dialogContext, true),
          style: FilledButton.styleFrom(
            backgroundColor: _red,
            foregroundColor: _bg,
          ),
          child: Text(_t(context, '삭제', 'Delete', '删除', 'حذف')),
        ),
      ],
    ),
  );
  if (confirmed == true) {
    await ref.read(profilesActionProvider.notifier).deleteProfile(profile.id);
  }
}
