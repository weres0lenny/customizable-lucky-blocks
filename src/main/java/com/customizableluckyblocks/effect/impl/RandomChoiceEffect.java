package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.CustomizableLuckyBlocks;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;

public record RandomChoiceEffect(
		IntProvider rolls,
		boolean unique,
		List<WeightedChoice> choices
) implements LuckyEffect {
	public record WeightedChoice(int weight, LuckyEffect effect) {
		public static final Codec<WeightedChoice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(WeightedChoice::weight),
				LuckyEffect.CODEC.fieldOf("effect").forGetter(WeightedChoice::effect)
		).apply(instance, WeightedChoice::new));
	}

	public static final MapCodec<RandomChoiceEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			IntProviders.POSITIVE_CODEC.optionalFieldOf("rolls", ConstantInt.of(1)).forGetter(RandomChoiceEffect::rolls),
			Codec.BOOL.optionalFieldOf("unique", false).forGetter(RandomChoiceEffect::unique),
			WeightedChoice.CODEC.listOf().fieldOf("choices").forGetter(RandomChoiceEffect::choices)
	).apply(instance, RandomChoiceEffect::new));

	public RandomChoiceEffect(IntProvider rolls, List<WeightedChoice> choices) {
		this(rolls, false, choices);
	}

	public RandomChoiceEffect {
		choices = List.copyOf(choices);
	}

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.RANDOM_CHOICE;
	}

	@Override
	public void execute(LuckyContext context) {
		if (choices.isEmpty()) {
			return;
		}
		if (context.depth() >= LuckyContext.MAX_DEPTH) {
			CustomizableLuckyBlocks.LOGGER.warn("Aborted random_choice effect at {}: exceeded max nesting depth {}",
					context.pos(), LuckyContext.MAX_DEPTH);
			return;
		}

		LuckyContext next = context.withIncrementedDepth();
		int rollCount = Math.clamp(rolls.sample(context.random()), 0, 64);
		List<WeightedChoice> pool = new ArrayList<>(choices);

		for (int i = 0; i < rollCount && !pool.isEmpty(); i++) {
			int index = pickIndex(pool, context.random());
			if (index < 0) {
				break;
			}
			WeightedChoice selected = unique ? pool.remove(index) : pool.get(index);
			selected.effect().execute(next);
		}
	}

	public static int pickIndex(List<WeightedChoice> pool, RandomSource random) {
		long totalWeight = 0L;
		for (WeightedChoice choice : pool) {
			totalWeight += choice.weight();
		}
		if (totalWeight <= 0L) {
			return -1;
		}
		double pick = random.nextDouble() * totalWeight;
		double running = 0.0;
		for (int i = 0; i < pool.size(); i++) {
			running += pool.get(i).weight();
			if (pick < running) {
				return i;
			}
		}
		return pool.size() - 1;
	}
}
