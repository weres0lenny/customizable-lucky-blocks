package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClocks;

/**
 * Matches when {@code overworld_ticks % 24000} falls within {@code [min, max]} (supports midnight wrap when {@code min > max}).
 */
public record TimeOfDayCondition(int min, int max) implements LuckyCondition {
	public static final MapCodec<TimeOfDayCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.intRange(0, 24000).fieldOf("min").forGetter(TimeOfDayCondition::min),
			Codec.intRange(0, 24000).fieldOf("max").forGetter(TimeOfDayCondition::max)
	).apply(instance, TimeOfDayCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.TIME_OF_DAY;
	}

	@Override
	public boolean test(LuckyContext context) {
		MinecraftServer server = context.level().getServer();
		long totalTicks = server.registryAccess().lookup(Registries.WORLD_CLOCK)
				.flatMap(reg -> reg.get(WorldClocks.OVERWORLD))
				.map(clock -> server.clockManager().getInstance(clock).totalTicks())
				.orElse(0L);
		int dayTick = (int) Math.floorMod(totalTicks, 24000L);
		if (min <= max) {
			return dayTick >= min && dayTick <= max;
		}
		return dayTick >= min || dayTick <= max;
	}
}
