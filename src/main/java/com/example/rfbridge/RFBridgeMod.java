package com.example.rfbridge;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Мост между электричеством MrCrayfish's Furniture Refurbished и Forge Energy (FE).
 *
 * 1) Блок «FE-адаптер»: узел сети Refurbished. Соединяется проводом с генератором
 *    (как вся электроника Refurbished), а когда на него приходит питание, отдаёт FE
 *    соседним блокам (машины Doomed, кабели Doomed и т.д.).
 * 2) (Необязательно, по умолчанию выключено) Сам генератор Refurbished отдаёт FE соседям.
 */
@Mod(RFBridgeMod.MOD_ID)
public class RFBridgeMod {
    public static final String MOD_ID = "rf_doomed_bridge";

    public RFBridgeMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC);

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.BLOCKS.register(modBus);
        ModRegistry.ITEMS.register(modBus);
        ModRegistry.BLOCK_ENTITIES.register(modBus);
        modBus.addListener(RFBridgeMod::onBuildCreativeTab);

        MinecraftForge.EVENT_BUS.register(GeneratorBridge.class);
    }

    private static void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ModRegistry.FE_ADAPTER_ITEM);
            event.accept(ModRegistry.FE_WIRE);
        }
    }
}
