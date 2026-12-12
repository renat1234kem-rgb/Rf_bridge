package com.example.rfbridge;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Виртуальный FE-источник поверх блока-сущности. Пока active == true, буфер
 * наполняется на rate FE в тик (до запаса на BUFFER_TICKS тиков).
 * Забрать можно только энергию (receive запрещён). Топливо и питание
 * учитывает сама сеть Refurbished, источник их не тратит.
 */
public class VirtualEnergySource implements IEnergyStorage {
    private static final int BUFFER_TICKS = 20;
    private static final long NEVER = Long.MIN_VALUE;

    private final BlockEntity owner;
    private final BooleanSupplier active;
    private final IntSupplier rate;
    private long lastTick = NEVER;
    private int stored;

    public VirtualEnergySource(BlockEntity owner, BooleanSupplier active, IntSupplier rate) {
        this.owner = owner;
        this.active = active;
        this.rate = rate;
    }

    private int capacity() {
        long cap = (long) rate.getAsInt() * BUFFER_TICKS;
        return (int) Math.min(cap, Integer.MAX_VALUE);
    }

    private void refresh() {
        Level level = owner.getLevel();
        if (level == null || level.isClientSide) {
            stored = 0;
            return;
        }
        long now = level.getGameTime();
        if (owner.isRemoved() || !active.getAsBoolean()) {
            stored = 0;
            lastTick = now;
            return;
        }
        if (lastTick == NEVER) {
            lastTick = now;
        }
        long elapsed = now - lastTick;
        if (elapsed > 0) {
            long next = (long) stored + elapsed * rate.getAsInt();
            stored = (int) Math.min(next, capacity());
            lastTick = now;
        }
        stored = Math.min(stored, capacity());
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0) {
            return 0;
        }
        refresh();
        int out = Math.min(maxExtract, stored);
        if (!simulate && out > 0) {
            stored -= out;
        }
        return out;
    }

    @Override
    public int getEnergyStored() {
        refresh();
        return stored;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity();
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return false;
    }
}
