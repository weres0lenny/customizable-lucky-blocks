package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;

/**
 * Matches when a triggering {@link Player} is present and satisfies optional Survival / crouching filters.
 */
public record HasPlayerCondition(Optional<Boolean> requireSurvival, Optional<Boolean> sneaking) implements LuckyCondition {
	public static final MapCodec<HasPlayerCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.BOOL.optionalFieldOf("require_survival").forGetter(HasPlayerCondition::requireSurvival),
			Codec.BOOL.optionalFieldOf("sneaking").forGetter(HasPlayerCondition::sneaking)
	).apply(instance, HasPlayerCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.HAS_PLAYER;
	}

	@Override
	public boolean test(LuckyContext context) {
		Player player = context.player();
		if (player == null) {
			return false;
		}
		if (requireSurvival.isPresent()) {
			boolean survival = player.gameMode().isSurvival();
			if (survival != requireSurvival.get()) {
				return false;
			}
		}
		if (sneaking.isPresent()) {
			boolean crouching = player.isCrouching() || player.isShiftKeyDown();
			if (crouching != sneaking.get()) {
				return false;
			}
		}
		return true;
	}
}
