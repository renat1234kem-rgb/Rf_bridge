package com.example.rfbridge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.Collection;

public final class EnergyPusher {
    private EnergyPusher() {}

    /**
     * Приёмник FE у соседнего блока. Сначала запрашиваем нужную сторону, а если блок
     * на неё ничего не отдаёт, пробуем без стороны (null): так делает, например,
     * Immersive Engineering. У его мультиблоков вход энергии только в одной точке,
     * зато запрос без стороны принимается любой частью машины.
     */
    public static IEnergyStorage findSink(BlockEntity be, Direction side) {
        IEnergyStorage sink = be.getCapability(ForgeCapabilities.ENERGY, side).orElse(null);
        if (sink != null) {
            return sink.canReceive() ? sink : null;
        }
        sink = be.getCapability(ForgeCapabilities.ENERGY, null).orElse(null);
        return sink != null && sink.canReceive() ? sink : null;
    }

    /** Приёмник FE у удалённой цели: пробуем без стороны, затем все 6 сторон. */
    public static IEnergyStorage findAnySink(BlockEntity be) {
        IEnergyStorage sink = be.getCapability(ForgeCapabilities.ENERGY, null).orElse(null);
        if (sink != null && sink.canReceive()) {
            return sink;
        }
        for (Direction dir : Direction.values()) {
            sink = be.getCapability(ForgeCapabilities.ENERGY, dir).orElse(null);
            if (sink != null && sink.canReceive()) {
                return sink;
            }
        }
        return null;
    }

    private static int transfer(IEnergyStorage source, IEnergyStorage sink, int max) {
        int offer = source.extractEnergy(max, true);
        if (offer <= 0) {
            return 0;
        }
        int taken = sink.receiveEnergy(offer, false);
        if (taken > 0) {
            source.extractEnergy(taken, false);
        }
        return Math.max(taken, 0);
    }

    /** Раздаёт энергию из source во все соседние блоки, которые умеют принимать FE. */
    public static void push(ServerLevel level, BlockPos pos, IEnergyStorage source) {
        if (!BridgeConfig.PUSH_TO_NEIGHBORS.get()) {
            return;
        }
        int maxPerSide = BridgeConfig.MAX_PUSH_PER_SIDE.get();
        for (Direction dir : Direction.values()) {
            if (source.extractEnergy(maxPerSide, true) <= 0) {
                return;
            }
            BlockPos neighbourPos = pos.relative(dir);
            if (!level.hasChunkAt(neighbourPos)) {
                continue;
            }
            BlockEntity neighbour = level.getBlockEntity(neighbourPos);
            if (neighbour == null) {
                continue;
            }
            IEnergyStorage sink = findSink(neighbour, dir.getOpposite());
            if (sink != null) {
                transfer(source, sink, maxPerSide);
            }
        }
    }

    /** Раздаёт энергию по FE-связям (дальние цели). */
    public static void pushToTargets(ServerLevel level, Collection<BlockPos> targets, IEnergyStorage source) {
        int maxPerTarget = BridgeConfig.MAX_PUSH_PER_SIDE.get();
        for (BlockPos target : targets) {
            if (source.extractEnergy(maxPerTarget, true) <= 0) {
                return;
            }
            if (!level.hasChunkAt(target)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(target);
            if (be == null) {
                continue;
            }
            IEnergyStorage sink = findAnySink(be);
            if (sink != null) {
                transfer(source, sink, maxPerTarget);
            }
        }
    }
}
