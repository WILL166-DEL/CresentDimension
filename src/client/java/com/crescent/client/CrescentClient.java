package com.crescent.client;

import com.crescent.CrescentMod;
import com.crescent.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Mob;

public class CrescentClient implements ClientModInitializer {
	private static final Map<String, Float> SHADOWS = Map.of("moon_grazer", 0.7f, "lunar_moth", 0.3f, "glimmer_fin", 0.2f, "pebble_shell", 0.6f,
			"crescent_wisp", 0f, "eclipse_stag", 0.6f, "dusk_kin", 0.45f, "spore_hulk", 1.1f, "rift_weaver", 1f, "crescent_warden", 1.3f);

	public static ModelLayerLocation layer(String name) { return new ModelLayerLocation(CrescentMod.id(name), "main"); }

	@Override
	public void onInitializeClient() {
		ModEntities.ALL.forEach((name, type) -> {
			ModelLayerRegistry.registerModelLayer(layer(name), () -> ModelData.mob(name));
			EntityRendererProvider<Mob> renderer = context -> new CrescentRenderer<>(context, name, SHADOWS.getOrDefault(name, 0.5f));
			Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, ResourceKey.create(ClientRegistries.ENTITY_RENDERER, CrescentMod.id(name)), renderer);
		});
		CrescentArmor.register();
		CrescentShaders.register();

		KeyMapping.Category category = KeyMapping.Category.register(CrescentMod.id("main"));
		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.crescent.shaders", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category), KeyMappingContext.IN_GAME);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggle.consumeClick()) {
				CrescentShaders.Mode[] modes = CrescentShaders.Mode.values();
				CrescentShaders.mode = modes[(CrescentShaders.mode.ordinal() + 1) % modes.length];
				if (client.player != null) client.player.sendOverlayMessage(Component.literal("Crescent shaders: " + switch (CrescentShaders.mode) {
					case FULL -> "full";
					case SKY_ONLY -> "sky only";
					case OFF -> "off (fastest)";
				}));
			}
			CrescentShaders.tick(client);
		});
	}
}
