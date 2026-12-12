package com.kzjy.sophisticatedinterconnect.item;

import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalMagnetUpgradeWrapper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntSupplier;

/**
 * 次元磁吸升级物品
 * 继承自核心模组的磁吸升级，增加了与存储网络绑定的能力
 */
public class DimensionalMagnetUpgradeItem extends MagnetUpgradeItem implements NetworkLinkedItem {
    // 注册自定义 Wrapper，这里使用了泛型技巧：
    // 虽然泛型声明为 MagnetUpgradeWrapper，但实际上构造的是 DimensionalMagnetUpgradeWrapper 子类
    public static final UpgradeType<MagnetUpgradeWrapper> TYPE = new UpgradeType<>(
            DimensionalMagnetUpgradeWrapper::new);

    public DimensionalMagnetUpgradeItem(IntSupplier radius, IntSupplier filterSlotCount,
            IUpgradeCountLimitConfig upgradeTypeLimitConfig) {
        super(radius, filterSlotCount, upgradeTypeLimitConfig);
    }

    @Override
    public UpgradeType<MagnetUpgradeWrapper> getType() {
        return TYPE;
    }

    /**
     * 添加物品提示信息
     * 显示绑定的存储网络坐标
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        super.appendHoverText(stack, worldIn, tooltip, flagIn);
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

    @Override
    public Rarity getRarity(ItemStack stack) {
        return Rarity.EPIC;
    }

}
