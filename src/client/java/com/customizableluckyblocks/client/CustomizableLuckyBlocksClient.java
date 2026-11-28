package com.customizableluckyblocks.client;

import com.customizableluckyblocks.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class CustomizableLuckyBlocksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.LUCKY_PROJECTILE, ThrownItemRenderer::new);
	}
}
