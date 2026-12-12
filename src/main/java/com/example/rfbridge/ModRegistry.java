package com.example.rfbridge;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RFBridgeMod.MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RFBridgeMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RFBridgeMod.MOD_ID);

    public static final RegistryObject<Block> FE_ADAPTER = BLOCKS.register("fe_adapter",
            () -> new FeAdapterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(FeAdapterBlock.POWERED) ? 7 : 0)));

    public static final RegistryObject<Item> FE_ADAPTER_ITEM = ITEMS.register("fe_adapter",
            () -> new BlockItem(FE_ADAPTER.get(), new Item.Properties()));

    public static final RegistryObject<Item> FE_WIRE = ITEMS.register("fe_wire",
            () -> new FeWireItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<FeAdapterBlockEntity>> FE_ADAPTER_BE =
            BLOCK_ENTITIES.register("fe_adapter",
                    () -> BlockEntityType.Builder.of(FeAdapterBlockEntity::new, FE_ADAPTER.get()).build(null));

    private ModRegistry() {}
}
