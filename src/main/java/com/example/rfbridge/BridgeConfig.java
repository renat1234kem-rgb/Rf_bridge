package com.example.rfbridge;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BridgeConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue ADAPTER_FE_PER_TICK;
    public static final ForgeConfigSpec.IntValue LINK_MAX_DISTANCE;
    public static final ForgeConfigSpec.IntValue LINK_MAX_TARGETS;
    public static final ForgeConfigSpec.BooleanValue GENERATOR_FE_ENABLED;
    public static final ForgeConfigSpec.IntValue GENERATOR_FE_PER_TICK;
    public static final ForgeConfigSpec.BooleanValue PUSH_TO_NEIGHBORS;
    public static final ForgeConfigSpec.IntValue MAX_PUSH_PER_SIDE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("adapter");
        ADAPTER_FE_PER_TICK = b
                .comment("Сколько FE в тик отдаёт FE-адаптер, пока на него приходит питание из сети Refurbished.",
                        "Топливо тратит только генератор Refurbished (1 единица в тик, от числа адаптеров не зависит).")
                .defineInRange("fePerTick", 40, 1, 100_000);
        b.pop();

        b.push("link");
        LINK_MAX_DISTANCE = b
                .comment("Максимальная длина FE-связи от адаптера до машины (в блоках).")
                .defineInRange("maxDistance", 24, 1, 128);
        LINK_MAX_TARGETS = b
                .comment("Сколько машин можно привязать к одному адаптеру.")
                .defineInRange("maxTargets", 8, 1, 64);
        b.pop();

        b.push("generator");
        GENERATOR_FE_ENABLED = b
                .comment("Дополнительно: сам генератор Refurbished тоже отдаёт FE соседним блокам (без проводов).",
                        "По умолчанию выключено: питание идёт только по проводам через FE-адаптер.")
                .define("enabled", false);
        GENERATOR_FE_PER_TICK = b
                .comment("FE в тик от горящего генератора, если enabled = true.")
                .defineInRange("fePerTick", 20, 1, 100_000);
        b.pop();

        PUSH_TO_NEIGHBORS = b
                .comment("Сами толкать энергию в соседние блоки с FE.",
                        "Если выключить, энергию смогут только забирать (например, кабель Doomed в режиме extract).")
                .define("pushToNeighbors", true);

        MAX_PUSH_PER_SIDE = b
                .comment("Максимум FE в тик в один соседний блок или в одну привязанную машину.")
                .defineInRange("maxPushPerSide", 256, 1, 1_000_000);

        SPEC = b.build();
    }

    private BridgeConfig() {}
}
