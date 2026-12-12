package com.kzjy.sophisticatedinterconnect.mixin;

import net.minecraft.world.entity.Entity;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 复用精妙核心的磁吸拦截器和远程移动限制。 */
@Mixin(value = MagnetUpgradeWrapper.class, remap = false)
public interface MagnetAccess {
    @Invoker("canNotPickup")
    boolean sophisticatedinterconnect$blocked(Entity picked, Entity wearer);
}
