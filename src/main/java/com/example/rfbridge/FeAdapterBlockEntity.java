package com.example.rfbridge;

import com.mrcrayfish.furniture.refurbished.blockentity.ElectricityModuleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Узел сети Refurbished («модуль», как лампа или телевизор). Провода, питание,
 * сохранение и синхронизацию соединений делает базовый класс Refurbished.
 * Мы превращаем состояние «на узел пришло питание» в FE для соседних блоков
 * и для машин, привязанных FE-проводом (дальние цели).
 */
public class FeAdapterBlockEntity extends ElectricityModuleBlockEntity {
    public enum LinkResult { ADDED, REMOVED, FULL, TOO_FAR, SELF }

    private static final String TAG_TARGETS = "FeTargets";

    private final VirtualEnergySource energy =
            new VirtualEnergySource(this, this::isNodePowered, BridgeConfig.ADAPTER_FE_PER_TICK::get);
    private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);
    private final List<BlockPos> targets = new ArrayList<>();

    public FeAdapterBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.FE_ADAPTER_BE.get(), pos, state);
    }

    @Override
    public boolean isNodePowered() {
        BlockState state = getBlockState();
        return state.hasProperty(FeAdapterBlock.POWERED) && state.getValue(FeAdapterBlock.POWERED);
    }

    @Override
    public void setNodePowered(boolean powered) {
        BlockState state = getBlockState();
        Level level = getLevel();
        if (level != null && state.hasProperty(FeAdapterBlock.POWERED)) {
            level.setBlock(getBlockPos(), state.setValue(FeAdapterBlock.POWERED, powered), 3);
        }
    }

    // ---------- FE-связи с дальними машинами ----------

    public List<BlockPos> getTargets() {
        return targets;
    }

    /** Добавляет связь с машиной, а если она уже есть, убирает. */
    public LinkResult toggleTarget(BlockPos target) {
        if (target.equals(getBlockPos())) {
            return LinkResult.SELF;
        }
        if (targets.remove(target)) {
            syncTargets();
            return LinkResult.REMOVED;
        }
        double max = BridgeConfig.LINK_MAX_DISTANCE.get();
        if (Math.sqrt(getBlockPos().distSqr(target)) > max) {
            return LinkResult.TOO_FAR;
        }
        if (targets.size() >= BridgeConfig.LINK_MAX_TARGETS.get()) {
            return LinkResult.FULL;
        }
        targets.add(target.immutable());
        syncTargets();
        return LinkResult.ADDED;
    }

    public void clearTargets() {
        if (!targets.isEmpty()) {
            targets.clear();
            syncTargets();
        }
    }

    private void syncTargets() {
        setChanged();
        Level level = getLevel();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(getBlockPos(), state, state, 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        long[] packed = new long[targets.size()];
        for (int i = 0; i < packed.length; i++) {
            packed[i] = targets.get(i).asLong();
        }
        tag.putLongArray(TAG_TARGETS, packed);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        targets.clear();
        for (long packed : tag.getLongArray(TAG_TARGETS)) {
            targets.add(BlockPos.of(packed));
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        AABB box = super.getRenderBoundingBox();
        for (BlockPos target : targets) {
            box = box.minmax(new AABB(target));
        }
        return box;
    }

    // ---------- тик и энергия ----------

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeAdapterBlockEntity adapter) {
        if (!(level instanceof ServerLevel serverLevel) || !adapter.isNodePowered()) {
            return;
        }
        EnergyPusher.push(serverLevel, pos, adapter.energy);

        if (!adapter.targets.isEmpty()) {
            // Забытые связи (машину сломали) убираем.
            boolean removed = adapter.targets.removeIf(t -> serverLevel.hasChunkAt(t) && serverLevel.getBlockEntity(t) == null);
            if (removed) {
                adapter.syncTargets();
            }
            EnergyPusher.pushToTargets(serverLevel, adapter.targets, adapter.energy);
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return energyCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
    }
}
