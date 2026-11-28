package com.customizableluckyblocks.effect.impl;

import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.customizableluckyblocks.effect.LuckyEffect;
import com.customizableluckyblocks.effect.ModLuckyEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

public record PlaceStructureEffect(
		Identifier structure,
		Anchor anchor,
		BlockPos offset,
		boolean rotateWithPlayer,
		boolean ignoreAir
) implements LuckyEffect {
	public static final MapCodec<PlaceStructureEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("structure").forGetter(PlaceStructureEffect::structure),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(PlaceStructureEffect::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(PlaceStructureEffect::offset),
			Codec.BOOL.optionalFieldOf("rotate_with_player", false).forGetter(PlaceStructureEffect::rotateWithPlayer),
			Codec.BOOL.optionalFieldOf("ignore_air", false).forGetter(PlaceStructureEffect::ignoreAir)
	).apply(instance, PlaceStructureEffect::new));

	@Override
	public MapCodec<? extends LuckyEffect> codec() {
		return ModLuckyEffects.PLACE_STRUCTURE;
	}

	@Override
	public void execute(LuckyContext context) {
		ServerLevel level = context.level();
		Rotation rotation = rotateWithPlayer ? context.horizontalRotation() : Rotation.NONE;
		BlockPos resolvedOffset = rotateWithPlayer ? LuckyContext.rotateOffset(offset, rotation) : offset;
		BlockPos origin = context.anchorPos(anchor).offset(resolvedOffset);

		level.getStructureTemplateManager().get(structure).ifPresent(template -> {
			StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
			if (ignoreAir) {
				settings.addProcessor(BlockIgnoreProcessor.AIR);
			}
			template.placeInWorld(level, origin, origin, settings, context.random(), Block.UPDATE_ALL);
		});
	}
}
