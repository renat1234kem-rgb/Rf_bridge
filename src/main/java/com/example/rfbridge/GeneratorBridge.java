package com.example.rfbridge;

import com.mrcrayfish.furniture.refurbished.blockentity.ElectricityGeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Необязательная часть: FE-выход у самого генератора Refurbished (config generator.enabled).
 * Подписки зарегистрированы вручную в RFBridgeMod.
 */
public final class GeneratorBridge {
    private static final ResourceLocation CAP_ID = new ResourceLocation(RFBridgeMod.MOD_ID, "generator_energy");

    private static final Set<ElectricityGeneratorBlockEntity> TRACKED =
            Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    private GeneratorBridge() {}

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (!(event.getObject() instanceof ElectricityGeneratorBlockEntity generator)) {
            return;
        }
        VirtualEnergySource storage = new VirtualEnergySource(
                generator,
                () -> BridgeConfig.GENERATOR_FE_ENABLED.get() && generator.isNodePowered(),
                BridgeConfig.GENERATOR_FE_PER_TICK::get);
        LazyOptional<IEnergyStorage> optional = LazyOptional.of(() -> storage);

        event.addCapability(CAP_ID, new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
                return cap == ForgeCapabilities.ENERGY ? optional.cast() : LazyOptional.empty();
            }
        });
        event.addListener(optional::invalidate);
        TRACKED.add(generator);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (!BridgeConfig.GENERATOR_FE_ENABLED.get()) {
            return;
        }
        List<ElectricityGeneratorBlockEntity> snapshot = new ArrayList<>(TRACKED);
        for (ElectricityGeneratorBlockEntity generator : snapshot) {
            if (generator.isRemoved() || generator.getLevel() != level) {
                continue;
            }
            BlockPos pos = generator.getBlockPos();
            if (!level.hasChunkAt(pos) || !generator.isNodePowered()) {
                continue;
            }
            IEnergyStorage source = generator.getCapability(ForgeCapabilities.ENERGY).orElse(null);
            if (source != null) {
                EnergyPusher.push(level, pos, source);
            }
        }
    }
}
