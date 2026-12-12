package com.kzjy.mobackup.item;

import com.kzjy.mobackup.wrapper.DimensionalPickupUpgradeWrapper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

import java.util.List;
import java.util.function.IntSupplier;

public class DimensionalPickupUpgradeItem extends PickupUpgradeItem implements IRSLinkedItem {
    public static final UpgradeType<PickupUpgradeWrapper> TYPE = new UpgradeType<>(DimensionalPickupUpgradeWrapper::new);

    public DimensionalPickupUpgradeItem(IntSupplier filterSlotCount, IUpgradeCountLimitConfig limitConfig) {
        super(filterSlotCount, limitConfig);
    }

    @Override
    public UpgradeType<PickupUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        InteractionResult result = handleUseOn(ctx);
        return result != InteractionResult.PASS ? result : super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        appendLinkTooltip(stack, tooltip);
    }

    @Override
    public int getUpgradesPerStorage(String storageType) {
        return 1;
    }

    @Override
    public int getUpgradesInGroupPerStorage(String storageType) {
        return 1;
    }
}
