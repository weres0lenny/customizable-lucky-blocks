package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

public record SetTimeEffect(long time) implements LuckyEffect {
	public static final MapCodec<SetTimeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.LONG.fieldOf("time").forGetter(SetTimeEffect::time)
	).apply(instance, SetTimeEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SET_TIME;
	}

	@Override
	public void execute(LuckyContext context) {
		MinecraftServer server = context.level().getServer();
		server.registryAccess().lookup(Registries.WORLD_CLOCK)
				.flatMap(registry -> registry.get(WorldClocks.OVERWORLD))
				.ifPresent(clock -> server.clockManager().setTotalTicks(clock, time));
	}
}
