package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;

public record SetDifficultyEffect(
		Difficulty difficulty,
		boolean onlyRaise
) implements LuckyEffect {
	public static final MapCodec<SetDifficultyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Difficulty.CODEC.fieldOf("difficulty").forGetter(SetDifficultyEffect::difficulty),
			Codec.BOOL.optionalFieldOf("only_raise", true).forGetter(SetDifficultyEffect::onlyRaise)
	).apply(instance, SetDifficultyEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.SET_DIFFICULTY;
	}

	@Override
	public void execute(LuckyContext context) {
		MinecraftServer server = context.level().getServer();
		if (server.getWorldData().isDifficultyLocked()) {
			return;
		}
		Difficulty current = server.getWorldData().getDifficulty();
		if (!onlyRaise || difficulty.getId() > current.getId()) {
			server.setDifficulty(difficulty, true);
		}
	}
}
