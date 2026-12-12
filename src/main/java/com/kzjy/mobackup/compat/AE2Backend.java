package com.kzjy.mobackup.compat;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import com.kzjy.mobackup.core.StorageTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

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
            // 线缆总线上的部件按朝向提供节点
            for (Direction d : Direction.values()) {
                node = host.getGridNode(d);
                if (node != null) {
                    break;
                }
            }
        }
        return node != null ? new Target(node) : null;
    }

    private record Target(IGridNode node) implements StorageTarget {
        @Override
        public boolean isActive() {
            return node.getGrid() != null && node.isPowered();
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            if (stack.isEmpty()) {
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
