package com.customizableluckyblocks.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public record LuckyPool(
		double luckInfluence,
		int defaultLuck,
		boolean disableAttachedOutcomes,
		List<Identifier> includePools,
		List<Identifier> includeOutcomes,
		List<Identifier> excludeOutcomes,
		Optional<Identifier> fallbackOutcome
) {
	public static final LuckyPool DEFAULT = new LuckyPool(0.02, 0, false, List.of(), List.of(), List.of(), Optional.empty());

	public static final Codec<LuckyPool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.doubleRange(0.0, 10.0).optionalFieldOf("luck_influence", 0.02).forGetter(LuckyPool::luckInfluence),
			Codec.INT.optionalFieldOf("default_luck", 0).forGetter(LuckyPool::defaultLuck),
			Codec.BOOL.optionalFieldOf("disable_attached_outcomes", false).forGetter(LuckyPool::disableAttachedOutcomes),
			Identifier.CODEC.listOf().optionalFieldOf("include_pools", List.of()).forGetter(LuckyPool::includePools),
			Identifier.CODEC.listOf().optionalFieldOf("include_outcomes", List.of()).forGetter(LuckyPool::includeOutcomes),
			Identifier.CODEC.listOf().optionalFieldOf("exclude_outcomes", List.of()).forGetter(LuckyPool::excludeOutcomes),
			Identifier.CODEC.optionalFieldOf("fallback_outcome").forGetter(LuckyPool::fallbackOutcome)
	).apply(instance, LuckyPool::new));

	public LuckyPool(
			double luckInfluence,
			int defaultLuck,
			boolean disableAttachedOutcomes,
			List<Identifier> includeOutcomes,
			List<Identifier> excludeOutcomes,
			Optional<Identifier> fallbackOutcome
	) {
		this(luckInfluence, defaultLuck, disableAttachedOutcomes, List.of(), includeOutcomes, excludeOutcomes, fallbackOutcome);
	}

	public LuckyPool {
		if (luckInfluence < 0.0) {
			throw new IllegalArgumentException("luck_influence must be non-negative: " + luckInfluence);
		}
		includePools = List.copyOf(includePools);
		includeOutcomes = List.copyOf(includeOutcomes);
		excludeOutcomes = List.copyOf(excludeOutcomes);
	}
}
