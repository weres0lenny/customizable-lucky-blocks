package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.Anchor;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Matches when the resolved position's biome matches any listed biome ID or optional biome tag.
 */
public record BiomeCondition(
		Optional<List<Identifier>> biomes,
		Optional<TagKey<Biome>> tag,
		Anchor anchor,
		BlockPos offset
) implements LuckyCondition {
	public static final MapCodec<BiomeCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.listOf().optionalFieldOf("biomes").forGetter(BiomeCondition::biomes),
			TagKey.codec(Registries.BIOME).optionalFieldOf("tag").forGetter(BiomeCondition::tag),
			Anchor.CODEC.optionalFieldOf("anchor", Anchor.BLOCK).forGetter(BiomeCondition::anchor),
			BlockPos.CODEC.optionalFieldOf("offset", BlockPos.ZERO).forGetter(BiomeCondition::offset)
	).apply(instance, BiomeCondition::new));

	public BiomeCondition {
		biomes = biomes.map(List::copyOf);
	}

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.BIOME;
	}

	@Override
	public boolean test(LuckyContext context) {
		BlockPos target = anchor.resolve(context, offset);
		Holder<Biome> holder = context.level().getBiome(target);
		if (tag.isPresent() && holder.is(tag.get())) {
			return true;
		}
		if (biomes.isPresent()) {
			return holder.unwrapKey()
					.map(key -> biomes.get().contains(key.identifier()))
					.orElse(false);
		}
		return tag.isEmpty();
	}
}
