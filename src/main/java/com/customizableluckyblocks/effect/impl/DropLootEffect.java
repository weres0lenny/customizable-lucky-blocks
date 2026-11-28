package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public record DropLootEffect(
		ResourceKey<LootTable> lootTable,
		IntProvider rolls,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<DropLootEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LootTable.KEY_CODEC.fieldOf("loot_table").forGetter(DropLootEffect::lootTable),
			IntProviders.POSITIVE_CODEC.optionalFieldOf("rolls", ConstantInt.of(1)).forGetter(DropLootEffect::rolls),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(DropLootEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(DropLootEffect::offset)
	).apply(instance, DropLootEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.DROP_LOOT;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		BlockPos targetPos = anchor.resolve(context, offset);
		LootTable table = level.getServer().reloadableRegistries().getLootTable(lootTable);

		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(targetPos))
				.withOptionalParameter(LootContextParams.THIS_ENTITY, context.player())
				.withOptionalParameter(LootContextParams.TOOL, context.tool())
				.withParameter(LootContextParams.BLOCK_STATE, context.brokenState())
				.withLuck(context.luck())
				.create(LootContextParamSets.ALL_PARAMS);

		int rollCount = Math.clamp(rolls.sample(context.random()), 0, 32);
		for (int i = 0; i < rollCount; i++) {
			for (ItemStack stack : table.getRandomItems(params, context.random())) {
				if (!stack.isEmpty()) {
					Block.popResource(level, targetPos, stack);
				}
			}
		}
	}
}
