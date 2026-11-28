package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * Matches when the current level's dimension ID is contained in {@code dimensions}.
 */
public record DimensionCondition(List<Identifier> dimensions) implements LuckyCondition {
	public static final MapCodec<DimensionCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.listOf().fieldOf("dimensions").forGetter(DimensionCondition::dimensions)
	).apply(instance, DimensionCondition::new));

	public DimensionCondition {
		dimensions = List.copyOf(dimensions);
	}

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.DIMENSION;
	}

	@Override
	public boolean test(LuckyContext context) {
		Identifier current = context.level().dimension().identifier();
		return dimensions.contains(current);
	}
}
