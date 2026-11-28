package com.customizableluckyblocks.item;

import com.customizableluckyblocks.block.ModBlocks;
import com.customizableluckyblocks.component.ModDataComponents;
import com.customizableluckyblocks.data.LuckyData;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class LuckyBlockItem extends BlockItem {
	public LuckyBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static ItemStack createStack(LuckyData data) {
		return createStack(data, 1);
	}

	public static ItemStack createStack(LuckyData data, int count) {
		ItemStack stack = new ItemStack(ModBlocks.LUCKY_BLOCK.asItem(), count);
		stack.set(ModDataComponents.LUCKY_DATA, data);
		return stack;
	}

	@Override
	public void appendHoverText(
			ItemStack stack,
			Item.TooltipContext context,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag
	) {
		super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
		appendLuckyTooltip(stack, tooltipDisplay, tooltipAdder, flag, LuckyData.DEFAULT_POOL);
	}

	public static void appendLuckyTooltip(
			ItemStack stack,
			TooltipDisplay tooltipDisplay,
			Consumer<Component> tooltipAdder,
			TooltipFlag flag,
			Identifier defaultPool
	) {
		if (!tooltipDisplay.shows(ModDataComponents.LUCKY_DATA)) {
			return;
		}

		LuckyData data = stack.getOrDefault(ModDataComponents.LUCKY_DATA, new LuckyData(defaultPool, 0));
		if (!data.pool().equals(defaultPool) || flag.isAdvanced()) {
			tooltipAdder.accept(
					Component.translatable("tooltip.customizable_lucky_blocks.pool", data.pool().toString())
							.withStyle(ChatFormatting.GRAY)
			);
		}

		int luck = data.luck();
		String formattedLuck = luck > 0 ? "+" + luck : Integer.toString(luck);
		ChatFormatting color = luck > 0
				? ChatFormatting.GREEN
				: (luck < 0 ? ChatFormatting.RED : ChatFormatting.YELLOW);
		tooltipAdder.accept(
				Component.translatable("tooltip.customizable_lucky_blocks.luck", formattedLuck)
						.withStyle(color)
		);
	}
}
