import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/design_system/warung_tokens.dart';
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
              Text('Menyiapkan Warung Tiga Siti…', style: TextStyle(color: WarungTokens.inkSecondary)),
            ],
          ),
        ),
      );
    }

    return WarungShell(
      state: state,
      onRefresh: controller.refreshAllData,
    );
  }
}

class WarungShell extends ConsumerStatefulWidget {
  const WarungShell({
    required this.state,
    required this.onRefresh,
    super.key,
  });

  final WarungState state;
  final VoidCallback onRefresh;

  @override
  ConsumerState<WarungShell> createState() => _WarungShellState();
}

class _WarungShellState extends ConsumerState<WarungShell> {
  int selected = 0;

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    const destinations = <({String key, String title, IconData icon, IconData selectedIcon})>[
      (key: 'dashboard', title: 'Beranda', icon: Icons.home_outlined, selectedIcon: Icons.home),
      (key: 'pos', title: 'Kasir', icon: Icons.point_of_sale_outlined, selectedIcon: Icons.point_of_sale),
      (key: 'inventory', title: 'Bahan', icon: Icons.inventory_2_outlined, selectedIcon: Icons.inventory_2),
      (key: 'finance', title: 'Uang', icon: Icons.account_balance_wallet_outlined, selectedIcon: Icons.account_balance_wallet),
      (key: 'reports', title: 'Catatan', icon: Icons.assessment_outlined, selectedIcon: Icons.assessment),
    ];

    void navigateTo(String targetKey) {
      final idx = destinations.indexWhere((d) => d.key == targetKey);
      if (idx >= 0) {
        setState(() => selected = idx);
      }
    }

    final adjustedSelection = selected.clamp(0, destinations.length - 1).toInt();
    final wide = MediaQuery.sizeOf(context).width >= WarungTokens.wideNavBreakpoint;
    final businessName = '${state.rows('business_settings').firstOrNull?['business_name'] ?? 'Warung Tiga Siti'}';
    final pages = <Widget>[
      DashboardScreen(
        state: state,
        onOpenPos: () => navigateTo('pos'),
        onOpenInventory: () => navigateTo('inventory'),
        onOpenFinance: () => navigateTo('finance'),
      ),
      PosScreen(state: state),
      InventoryScreen(state: state),
      FinanceScreen(state: state),
      ReportsScreen(state: state),
    ];

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            Container(
              width: 3.5,
              height: 28,
              decoration: BoxDecoration(
                color: WarungTokens.accent,
                borderRadius: BorderRadius.circular(2),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    businessName,
                    style: const TextStyle(
                      fontSize: 11,
                      color: WarungTokens.accentDark,
                      fontWeight: FontWeight.w700,
                      letterSpacing: 0.2,
                    ),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  Text(
                    destinations[adjustedSelection].title,
                    style: Theme.of(context).textTheme.headlineSmall,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ],
              ),
            ),
          ],
        ),
        actions: [
          Padding(
            padding: const EdgeInsets.only(right: 6),
            child: IconButton(
              tooltip: 'Muat ulang catatan',
              onPressed: widget.onRefresh,
              icon: const Icon(Icons.refresh_rounded, size: 21, color: WarungTokens.inkSecondary),
            ),
          ),
        ],
      ),
      body: Row(
        children: [
          if (wide) ...[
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
      bottomNavigationBar: wide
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
