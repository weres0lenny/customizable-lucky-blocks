package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.api.LuckyTriggerSource;
import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/**
 * Matches when {@code context.triggerSource()} is one of the allowed {@link LuckyTriggerSource} values.
 */
public record TriggerSourceCondition(List<LuckyTriggerSource> sources) implements LuckyCondition {
	public static final MapCodec<TriggerSourceCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			LuckyTriggerSource.CODEC.listOf().fieldOf("sources").forGetter(TriggerSourceCondition::sources)
	).apply(instance, TriggerSourceCondition::new));

	public TriggerSourceCondition {
		sources = List.copyOf(sources);
	}

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.TRIGGER_SOURCE;
	}

	@Override
	public boolean test(LuckyContext context) {
		return sources.contains(context.triggerSource());
	}
}
