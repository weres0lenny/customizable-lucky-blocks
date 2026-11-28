package com.customizableluckyblocks.condition.impl;

import com.customizableluckyblocks.condition.LuckyCondition;
import com.customizableluckyblocks.condition.ModLuckyConditions;
import com.customizableluckyblocks.effect.LuckyContext;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/**
 * Evaluates a standard vanilla datapack predicate ({@code data/<ns>/predicate/*.json}).
 */
public record PredicateCondition(Identifier predicate) implements LuckyCondition {
	public static final MapCodec<PredicateCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Identifier.CODEC.fieldOf("predicate").forGetter(PredicateCondition::predicate)
	).apply(instance, PredicateCondition::new));

	@Override
	public MapCodec<? extends LuckyCondition> codec() {
		return ModLuckyConditions.PREDICATE;
	}

	@Override
	public boolean test(LuckyContext context) {
		ServerLevel level = context.level();
		Optional<LootItemCondition> condition = level.getServer().reloadableRegistries().lookup()
				.lookup(Registries.PREDICATE)
				.flatMap(reg -> reg.get(ResourceKey.create(Registries.PREDICATE, predicate)))
				.map(net.minecraft.core.Holder::value);
		if (condition.isEmpty()) {
			return false;
		}

		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.pos()))
				.withOptionalParameter(LootContextParams.THIS_ENTITY, context.player())
				.withOptionalParameter(LootContextParams.TOOL, context.tool())
				.withParameter(LootContextParams.BLOCK_STATE, context.brokenState())
				.withLuck(context.luck())
				.create(LootContextParamSets.ALL_PARAMS);

		LootContext lootContext = new LootContext.Builder(params)
				.withOptionalRandomSource(context.random())
				.create(Optional.empty());
		return condition.get().test(lootContext);
	}
}
