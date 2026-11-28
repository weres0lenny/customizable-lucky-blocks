package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

/**
 * Checks whether the current level matches optional {@code raining} and {@code thundering} flags.
 */
public record WeatherCondition(Optional<Boolean> raining, Optional<Boolean> thundering) implements LuckyCondition {
	public static final MapCodec<WeatherCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("raining").forGetter(WeatherCondition::raining),
			Codec.BOOL.optionalFieldOf("thundering").forGetter(WeatherCondition::thundering)
	).apply(instance, WeatherCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.WEATHER;
	}

	@Override
	public boolean test(LuckyContext context) {
		ServerLevel level = context.level();
		if (raining.isPresent() && level.isRaining() != raining.get()) {
			return false;
		}
		return thundering.isEmpty() || level.isThundering() == thundering.get();
	}
}
