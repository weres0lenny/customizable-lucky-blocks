package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;

public record MessageEffect(
		Component text,
		boolean overlay,
		boolean broadcast
) implements LuckyEffect {
	public static final MapCodec<MessageEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ComponentSerialization.CODEC.fieldOf("text").forGetter(MessageEffect::text),
			Codec.BOOL.optionalFieldOf("overlay", false).forGetter(MessageEffect::overlay),
			Codec.BOOL.optionalFieldOf("broadcast", false).forGetter(MessageEffect::broadcast)
	).apply(instance, MessageEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.MESSAGE;
	}

	@Override
	public void execute(LuckyContext context) {
		if (broadcast) {
			for (ServerPlayer player : context.level().getServer().getPlayerList().getPlayers()) {
				sendToPlayer(player);
			}
			return;
		}
		if (context.player() != null) {
			sendToPlayer(context.player());
		}
	}

	private void sendToPlayer(net.minecraft.world.entity.player.Player player) {
		if (overlay) {
			player.sendOverlayMessage(text);
		} else {
			player.sendSystemMessage(text);
		}
	}
}
