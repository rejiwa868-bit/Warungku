import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/design_system/warung_tokens.dart';
import '../../core/design_system/widgets.dart';
import '../../features/auth/presentation/auth_screens.dart';
import '../../ui/screens.dart';
import '../application/warung_controller.dart';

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
            backgroundColor: WarungTokens.negative,
          ));
      }
    });

    if (state.isBootstrapping) {
      return const Scaffold(
        body: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              CircularProgressIndicator(strokeWidth: 2.5),
              SizedBox(height: 12),
              Text('Menyiapkan aplikasi WarungKu…', style: TextStyle(color: WarungTokens.inkSecondary)),
            ],
          ),
        ),
      );
    }
    if (!state.isPreviewMode && state.activeStaff == null) {
      return state.cloudEmail.isEmpty
          ? CloudLoginScreen(
              onLogin: controller.signInCloud,
              onBackToPreview: controller.enablePreviewMode,
              error: state.error,
            )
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
    );
  }
}

class WarungShell extends ConsumerStatefulWidget {
  const WarungShell({
    required this.state,
    required this.onRoleSelected,
    required this.onRefresh,
    required this.onSignOut,
    required this.onEnableCloud,
    super.key,
  });

  final WarungState state;
  final ValueChanged<Map<String, dynamic>> onRoleSelected;
  final VoidCallback onRefresh;
  final VoidCallback onSignOut;
  final VoidCallback onEnableCloud;

  @override
  ConsumerState<WarungShell> createState() => _WarungShellState();
}

class _WarungShellState extends ConsumerState<WarungShell> {
  int selected = 0;

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    final destinations = <({String key, String title, IconData icon, IconData selectedIcon})>[
      if (state.isOwner) (key: 'dashboard', title: 'Beranda', icon: Icons.home_outlined, selectedIcon: Icons.home),
      if (state.canSell) (key: 'pos', title: 'Kasir', icon: Icons.point_of_sale_outlined, selectedIcon: Icons.point_of_sale),
      if (state.canManageInventory) (key: 'inventory', title: 'Stok', icon: Icons.inventory_2_outlined, selectedIcon: Icons.inventory_2),
      if (state.isOwner) (key: 'finance', title: 'Kas', icon: Icons.account_balance_wallet_outlined, selectedIcon: Icons.account_balance_wallet),
      if (state.isOwner) (key: 'reports', title: 'Laporan', icon: Icons.assessment_outlined, selectedIcon: Icons.assessment),
    ];

    void navigateTo(String targetKey) {
      final idx = destinations.indexWhere((d) => d.key == targetKey);
      if (idx >= 0) {
        setState(() => selected = idx);
      }
    }

    final adjustedSelection = selected.clamp(0, destinations.length - 1).toInt();
    final wide = MediaQuery.sizeOf(context).width >= WarungTokens.wideNavBreakpoint;
    final pages = <Widget>[
      if (state.isOwner)
        DashboardScreen(
          state: state,
          onOpenPos: () => navigateTo('pos'),
          onOpenInventory: () => navigateTo('inventory'),
          onOpenFinance: () => navigateTo('finance'),
        ),
      if (state.canSell) PosScreen(state: state),
      if (state.canManageInventory) InventoryScreen(state: state),
      if (state.isOwner) FinanceScreen(state: state),
      if (state.isOwner)
        ReportsScreen(
          state: state,
          onEnableCloud: widget.onEnableCloud,
        ),
    ];

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              destinations[adjustedSelection].title,
              style: Theme.of(context).textTheme.headlineMedium,
            ),
            Text(
              state.staffName.replaceAll('(Owner)', '(Pemilik)'),
              style: const TextStyle(fontSize: 12, color: WarungTokens.muted, fontWeight: FontWeight.w400),
            ),
          ],
        ),
        actions: [
          if (state.isPreviewMode && state.staffProfiles.isNotEmpty)
            PopupMenuButton<Map<String, dynamic>>(
              tooltip: 'Ganti peran',
              onSelected: widget.onRoleSelected,
              itemBuilder: (context) => state.staffProfiles
                  .map((staff) => PopupMenuItem<Map<String, dynamic>>(
                        value: staff,
                        child: Text(
                          '${'${staff['name']}'.replaceAll('(Owner)', '(Pemilik)')} · ${roleLabel('${staff['role']}')}',
                        ),
                      ))
                  .toList(),
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                  decoration: BoxDecoration(
                    border: Border.all(color: WarungTokens.borderStrong),
                    borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                    color: WarungTokens.surface,
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Text(
                        roleLabel('${state.activeStaff?['role'] ?? 'owner'}'),
                        style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.ink),
                      ),
                      const SizedBox(width: 2),
                      const Icon(Icons.arrow_drop_down, size: 18, color: WarungTokens.ink),
                    ],
                  ),
                ),
              ),
            ),
          IconButton(
            tooltip: 'Muat ulang data',
            onPressed: widget.onRefresh,
            icon: const Icon(Icons.refresh, size: 20),
          ),
          if (!state.isPreviewMode)
            IconButton(
              tooltip: 'Keluar akun cloud',
              onPressed: widget.onSignOut,
              icon: const Icon(Icons.logout, size: 20),
            ),
          const SizedBox(width: 8),
        ],
      ),
      body: Row(
        children: [
          if (wide && destinations.length > 1) ...[
            NavigationRail(
              selectedIndex: adjustedSelection,
              onDestinationSelected: (index) => setState(() => selected = index),
              labelType: NavigationRailLabelType.all,
              destinations: destinations
                  .map((dest) => NavigationRailDestination(
                        icon: Icon(dest.icon),
                        selectedIcon: Icon(dest.selectedIcon),
                        label: Text(dest.title),
                      ))
                  .toList(),
            ),
            const VerticalDivider(width: 1),
          ],
          Expanded(
            child: IndexedStack(
              index: adjustedSelection,
              children: pages,
            ),
          ),
        ],
      ),
      bottomNavigationBar: (wide || destinations.length <= 1)
          ? null
          : DecoratedBox(
              decoration: const BoxDecoration(
                border: Border(top: BorderSide(color: WarungTokens.border)),
              ),
              child: NavigationBar(
                selectedIndex: adjustedSelection,
                onDestinationSelected: (index) => setState(() => selected = index),
                destinations: destinations
                    .map((dest) => NavigationDestination(
                          icon: Icon(dest.icon),
                          selectedIcon: Icon(dest.selectedIcon),
                          label: dest.title,
                        ))
                    .toList(),
              ),
            ),
    );
  }
}
