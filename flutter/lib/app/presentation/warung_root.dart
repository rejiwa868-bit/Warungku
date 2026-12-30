import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../features/auth/presentation/auth_screens.dart';
import '../application/warung_controller.dart';
import '../../ui/screens.dart';

class WarungRoot extends ConsumerWidget {
  const WarungRoot({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(warungControllerProvider);
    final controller = ref.read(warungControllerProvider.notifier);
    ref.listen(warungControllerProvider, (previous, next) {
      final text = next.message;
      if (text != null && text.isNotEmpty && text != previous?.message) {
        ScaffoldMessenger.of(context)
          ..hideCurrentSnackBar()
          ..showSnackBar(SnackBar(content: Text(text)));
      }
      if (next.error != null && next.error != previous?.error) {
        ScaffoldMessenger.of(context)
          ..hideCurrentSnackBar()
          ..showSnackBar(SnackBar(
            content: Text(next.error!),
            backgroundColor: Theme.of(context).colorScheme.error,
          ));
      }
    });

    if (state.isBootstrapping) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    if (!state.isPreviewMode && state.activeStaff == null) {
      return state.cloudEmail.isEmpty
          ? CloudLoginScreen(onLogin: controller.signInCloud, error: state.error)
          : StaffPinScreen(
              staff: state.staffProfiles,
              loading: state.isLoading,
              onRefresh: controller.loadStaffProfiles,
              onVerify: controller.verifyStaffPin,
              onBack: controller.enablePreviewMode,
            );
    }
    return WarungShell(
      state: state,
      onRoleSelected: controller.switchPreviewRole,
      onRefresh: controller.refreshAllData,
      onSignOut: controller.signOutCloud,
      onEnableCloud: controller.enableCloudMode,
      onSelect: _screenForRole(state),
    );
  }

  int _screenForRole(WarungState state) {
    return 0;
  }
}

class WarungShell extends ConsumerStatefulWidget {
  const WarungShell({
    required this.state,
    required this.onRoleSelected,
    required this.onRefresh,
    required this.onSignOut,
    required this.onEnableCloud,
    required this.onSelect,
    super.key,
  });

  final WarungState state;
  final ValueChanged<Map<String, dynamic>> onRoleSelected;
  final VoidCallback onRefresh;
  final VoidCallback onSignOut;
  final VoidCallback onEnableCloud;
  final int onSelect;

  @override
  ConsumerState<WarungShell> createState() => _WarungShellState();
}

class _WarungShellState extends ConsumerState<WarungShell> {
  late int selected;

  @override
  void initState() {
    super.initState();
    selected = widget.onSelect;
  }

  @override
  void didUpdateWidget(covariant WarungShell oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.onSelect != widget.onSelect) selected = widget.onSelect;
  }

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    final destinations = <({String title, IconData icon})>[
      if (state.isOwner) (title: 'Beranda', icon: Icons.space_dashboard_outlined),
      if (state.canSell) (title: 'Kasir', icon: Icons.point_of_sale_outlined),
      if (state.canManageInventory) (title: 'Stok', icon: Icons.inventory_2_outlined),
      if (state.isOwner) (title: 'Keuangan', icon: Icons.account_balance_wallet_outlined),
      if (state.isOwner) (title: 'Laporan', icon: Icons.bar_chart_outlined),
    ];
    final adjustedSelection = selected.clamp(0, destinations.length - 1).toInt();
    final wide = MediaQuery.sizeOf(context).width >= 760;
    final pages = <Widget>[
      if (state.isOwner) DashboardScreen(state: state),
      if (state.canSell) PosScreen(state: state),
      if (state.canManageInventory) InventoryScreen(state: state),
      if (state.isOwner) FinanceScreen(state: state),
      if (state.isOwner) ReportsScreen(state: state),
    ];
    final visiblePage = selected.clamp(0, pages.length - 1).toInt();
    final controller = ref.read(warungControllerProvider.notifier);

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(destinations[adjustedSelection].title, style: const TextStyle(fontWeight: FontWeight.w700)),
            Text(state.staffName, style: Theme.of(context).textTheme.labelSmall?.copyWith(color: Colors.black54)),
          ],
        ),
        actions: [
          if (state.isPreviewMode && state.staffProfiles.isNotEmpty)
            PopupMenuButton<Map<String, dynamic>>(
              tooltip: 'Ganti peran preview',
              icon: const Icon(Icons.badge_outlined),
              onSelected: widget.onRoleSelected,
              itemBuilder: (context) => state.staffProfiles
                  .map((staff) => PopupMenuItem(
                        value: staff,
                        child: Text('${staff['name']} · ${_roleName('${staff['role']}')}'),
                      ))
                  .toList(),
            ),
          IconButton(
            tooltip: 'Muat ulang',
            onPressed: widget.onRefresh,
            icon: const Icon(Icons.refresh),
          ),
          if (state.isPreviewMode && state.isCloudConfigured)
            IconButton(
              tooltip: 'Mode Cloud',
              onPressed: widget.onEnableCloud,
              icon: const Icon(Icons.cloud_outlined),
            ),
          if (!state.isPreviewMode)
            IconButton(
              tooltip: 'Keluar akun',
              onPressed: widget.onSignOut,
              icon: const Icon(Icons.logout),
            ),
          const SizedBox(width: 8),
        ],
      ),
      body: Row(
        children: [
          if (wide)
            NavigationRail(
              selectedIndex: adjustedSelection,
              onDestinationSelected: (index) => setState(() => selected = index),
              labelType: NavigationRailLabelType.all,
              destinations: destinations
                  .map((dest) => NavigationRailDestination(
                        icon: Icon(dest.icon),
                        selectedIcon: Icon(_selectedIcon(dest.title)),
                        label: Text(dest.title),
                      ))
                  .toList(),
            ),
          Expanded(
            child: IndexedStack(
              index: visiblePage,
              children: pages,
            ),
          ),
        ],
      ),
      bottomNavigationBar: wide
          ? null
          : NavigationBar(
              selectedIndex: adjustedSelection,
              onDestinationSelected: (index) => setState(() => selected = index),
              destinations: destinations
                  .map((dest) => NavigationDestination(
                        icon: Icon(dest.icon),
                        selectedIcon: Icon(_selectedIcon(dest.title)),
                        label: dest.title,
                      ))
                  .toList(),
            ),
    );
  }

  IconData _selectedIcon(String title) => switch (title) {
        'Beranda' => Icons.space_dashboard,
        'Kasir' => Icons.point_of_sale,
        'Stok' => Icons.inventory_2,
        'Keuangan' => Icons.account_balance_wallet,
        _ => Icons.bar_chart,
      };

  String _roleName(String role) => switch (role) {
        'owner' => 'Owner',
        'cashier' => 'Kasir',
        _ => 'Stok & Dapur',
      };
}
