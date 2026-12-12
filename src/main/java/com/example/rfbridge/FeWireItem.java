package com.example.rfbridge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.ChatFormatting;

import java.util.List;

/**
 * FE-провод: клик по FE-адаптеру выбирает его, клик по машине привязывает её к адаптеру
 * (повторный клик по той же машине снимает связь). Shift + клик по адаптеру убирает все связи.
 */
public class FeWireItem extends Item {
    private static final String TAG_SRC = "SourcePos";
    private static final String TAG_DIM = "SourceDim";

    public FeWireItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        BlockEntity clicked = level.getBlockEntity(pos);

        // Клик по адаптеру: выбрать его или (с Shift) очистить связи
        if (clicked instanceof FeAdapterBlockEntity adapter) {
            if (player.isShiftKeyDown()) {
                adapter.clearTargets();
                stack.removeTagKey(TAG_SRC);
                stack.removeTagKey(TAG_DIM);
                say(player, "message.rf_doomed_bridge.cleared");
            } else {
                CompoundTag tag = stack.getOrCreateTag();
                tag.putLong(TAG_SRC, pos.asLong());
                tag.putString(TAG_DIM, level.dimension().location().toString());
                say(player, "message.rf_doomed_bridge.selected");
            }
            return InteractionResult.SUCCESS;
        }

        // Клик по любому другому блоку: привязать к выбранному адаптеру
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_SRC)) {
            say(player, "message.rf_doomed_bridge.select_first");
            return InteractionResult.SUCCESS;
        }
        if (!level.dimension().location().toString().equals(tag.getString(TAG_DIM))) {
            say(player, "message.rf_doomed_bridge.other_dimension");
            return InteractionResult.SUCCESS;
        }
        BlockPos sourcePos = BlockPos.of(tag.getLong(TAG_SRC));
        if (!level.hasChunkAt(sourcePos) || !(level.getBlockEntity(sourcePos) instanceof FeAdapterBlockEntity source)) {
            stack.removeTagKey(TAG_SRC);
            stack.removeTagKey(TAG_DIM);
            say(player, "message.rf_doomed_bridge.source_missing");
            return InteractionResult.SUCCESS;
        }
        if (clicked == null || EnergyPusher.findAnySink(clicked) == null) {
            say(player, "message.rf_doomed_bridge.not_energy");
            return InteractionResult.SUCCESS;
        }

        FeAdapterBlockEntity.LinkResult result = source.toggleTarget(pos);
        switch (result) {
            case ADDED -> say(player, "message.rf_doomed_bridge.added");
            case REMOVED -> say(player, "message.rf_doomed_bridge.removed");
            case FULL -> player.displayClientMessage(Component.translatable(
                    "message.rf_doomed_bridge.full", BridgeConfig.LINK_MAX_TARGETS.get()), true);
            case TOO_FAR -> player.displayClientMessage(Component.translatable(
                    "message.rf_doomed_bridge.too_far", BridgeConfig.LINK_MAX_DISTANCE.get()), true);
            case SELF -> say(player, "message.rf_doomed_bridge.not_energy");
        }
        return InteractionResult.SUCCESS;
    }

    private static void say(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.rf_doomed_bridge.fe_wire.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.rf_doomed_bridge.fe_wire.2").withStyle(ChatFormatting.GRAY));
    }
}
