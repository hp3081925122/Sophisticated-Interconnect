package com.kzjy.sophisticatedinterconnect;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    public static final Common COMMON;
    public static final ModConfigSpec COMMON_SPEC;

    static {
        var pair = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        COMMON_SPEC = pair.getRight();
    }

    private Config() {
    }

    public static final class Common {
        public final ModConfigSpec.IntValue dimensionalMagnetRange;

        Common(ModConfigSpec.Builder builder) {
            builder.push("Upgrades");
            dimensionalMagnetRange = builder
                    .comment("次元磁吸升级的吸附半径（格）", "Pickup radius of the Dimensional Magnet Upgrade, in blocks")
                    .defineInRange("dimensionalMagnetRange", 5, 1, 64);
            builder.pop();
        }
    }
}
