package com.kzjy.sophisticatedinterconnect.compat;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import com.kzjy.sophisticatedinterconnect.core.StorageTarget;
import com.kzjy.sophisticatedinterconnect.core.NetworkTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

/** Applied Energistics 2 后端：任意接入 ME 网络的方块都可作为绑定点。只能在 AE2 已加载时调用。 */
public final class AE2Backend {
    public static final String NAMESPACE = "ae2";

    private AE2Backend() {
    }

    @Nullable
    public static StorageTarget at(Level level, BlockPos pos) {
        IInWorldGridNodeHost host = GridHelper.getNodeHost(level, pos);
        if (host == null) {
            return null;
        }
        IGridNode node = host.getGridNode(null);
        if (node == null) {
            // 同一方块不同面属于不同网络时禁止猜测目标。
            for (Direction direction : Direction.values()) {
                IGridNode candidate = host.getGridNode(direction);
                if (candidate == null) {
                    continue;
                }
                if (node != null && node.getGrid() != candidate.getGrid()) {
                    return null;
                }
                node = candidate;
            }
        }
        return node != null ? new Target(node) : null;
    }

    private record Target(IGridNode node) implements NetworkTarget {
        @Override
        public boolean isActive() {
            return node.getGrid() != null && node.isActive();
        }

        @Override
        public java.util.List<ItemStack> contents(Player player) {
            var inventory = node.getGrid().getStorageService().getInventory().getAvailableStacks();
            return inventory.keySet().stream()
                    .filter(key -> key instanceof AEItemKey && inventory.get(key) > 0)
                    .map(key -> ((AEItemKey) key).toStack()).toList();
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            if (stack.isEmpty() || !isActive()) {
                return stack;
            }
            IGrid grid = node.getGrid();
            AEItemKey key = AEItemKey.of(stack);
            if (grid == null || key == null) {
                return stack;
            }
            IActionSource source = player != null ? IActionSource.ofPlayer(player) : IActionSource.empty();
            long inserted = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(),
                    key, stack.getCount(), source, simulate ? Actionable.SIMULATE : Actionable.MODULATE);
            if (inserted <= 0) {
                return stack;
            }
            return stack.copyWithCount(stack.getCount() - (int) Math.min(inserted, stack.getCount()));
        }
    }
}
