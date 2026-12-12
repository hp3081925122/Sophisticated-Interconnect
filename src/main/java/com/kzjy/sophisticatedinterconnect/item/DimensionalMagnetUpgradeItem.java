package com.kzjy.sophisticatedinterconnect.item;

import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalMagnetUpgradeWrapper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

public class DimensionalMagnetUpgradeItem extends MagnetUpgradeItem implements NetworkLinkedItem {
    public static final UpgradeType<MagnetUpgradeWrapper> TYPE = new UpgradeType<>(DimensionalMagnetUpgradeWrapper::new);

    public DimensionalMagnetUpgradeItem(IntSupplier radius, IntSupplier filterSlotCount, IUpgradeCountLimitConfig limitConfig, Properties properties) {
        super(radius, filterSlotCount, limitConfig, properties);
    }

    @Override
    public UpgradeType<MagnetUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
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
