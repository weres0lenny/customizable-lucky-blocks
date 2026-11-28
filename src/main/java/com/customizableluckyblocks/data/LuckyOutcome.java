package com.customizableluckyblocks.data;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

public record LuckyOutcome(
		int weight,
		int luck,
		List<Identifier> pools,
		Optional<Integer> minLuck,
		Optional<Integer> maxLuck,
		List<LuckyCondition> conditions,
		LuckyEffect effect
) {
	public static final Codec<LuckyOutcome> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ExtraCodecs.NON_NEGATIVE_INT.fieldOf("weight").forGetter(LuckyOutcome::weight),
			Codec.INT.optionalFieldOf("luck", 0).forGetter(LuckyOutcome::luck),
			Identifier.CODEC.listOf().optionalFieldOf("pools", List.of()).forGetter(LuckyOutcome::pools),
			Codec.INT.optionalFieldOf("min_luck").forGetter(LuckyOutcome::minLuck),
			Codec.INT.optionalFieldOf("max_luck").forGetter(LuckyOutcome::maxLuck),
			LuckyCondition.CODEC.listOf().optionalFieldOf("conditions", List.of()).forGetter(LuckyOutcome::conditions),
			LuckyEffect.CODEC.fieldOf("effect").forGetter(LuckyOutcome::effect)
	).apply(instance, LuckyOutcome::new));

	public LuckyOutcome(
			int weight,
			int luck,
			List<Identifier> pools,
			Optional<Integer> minLuck,
			Optional<Integer> maxLuck,
			LuckyEffect effect
	) {
		this(weight, luck, pools, minLuck, maxLuck, List.of(), effect);
	}

	public LuckyOutcome {
		if (weight < 0) {
			throw new IllegalArgumentException("Outcome weight must be non-negative: " + weight);
		}
		pools = List.copyOf(pools);
		conditions = List.copyOf(conditions);
	}

	public boolean matchesLuck(int effectiveLuck) {
		if (minLuck.isPresent() && effectiveLuck < minLuck.get()) {
			return false;
		}
		return maxLuck.isEmpty() || effectiveLuck <= maxLuck.get();
	}

	/**
	 * Evaluates every attached {@link LuckyCondition} against the given context.
	 */
	public boolean matchesConditions(LuckyContext context) {
		for (LuckyCondition condition : conditions) {
			if (!condition.test(context)) {
				return false;
			}
		}
		return true;
	}
}
