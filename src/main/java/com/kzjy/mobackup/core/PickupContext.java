package com.kzjy.mobackup.core;

import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** 在玩家拾取事件期间保存当前玩家，供升级逻辑获取插入者。 */
public final class PickupContext {
    private static final ThreadLocal<Player> TL = new ThreadLocal<>();

    private PickupContext() {
    }

    public static void push(Player player) {
        TL.set(player);
    }

    @Nullable
    public static Player current() {
        return TL.get();
    }

    public static void pop() {
        TL.remove();
    }
}
