package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.Vec3;

/**
 * Executes a vanilla datapack {@code .mcfunction} or function tag at gamemaster permission level.
 */
public record RunFunctionEffect(
		Identifier function,
		boolean tag,
		Anchor anchor,
		BlockPos offset
) implements LuckyEffect {
	public static final MapCodec<RunFunctionEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("function").forGetter(RunFunctionEffect::function),
			Codec.BOOL.optionalFieldOf("tag", false).forGetter(RunFunctionEffect::tag),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(RunFunctionEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(RunFunctionEffect::offset)
	).apply(instance, RunFunctionEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.RUN_FUNCTION;
	}

	@Override
	public void execute(LuckyContext context) {
		MinecraftServer server = context.level().getServer();
		ServerFunctionManager functions = server.getFunctions();
		BlockPos origin = anchor.resolve(context, offset);

		CommandSourceStack source = server.createCommandSourceStack()
				.withSuppressedOutput()
				.withPermission(LevelBasedPermissionSet.GAMEMASTER)
				.withLevel(context.level())
				.withPosition(Vec3.atCenterOf(origin));
		if (context.player() != null) {
			source = source.withEntity(context.player());
		}

		if (tag) {
			for (CommandFunction<CommandSourceStack> entry : functions.getTag(function)) {
				functions.execute(entry, source);
			}
			return;
		}

		CommandSourceStack finalSource = source;
		functions.get(function).ifPresent(fn -> functions.execute(fn, finalSource));
	}
}
