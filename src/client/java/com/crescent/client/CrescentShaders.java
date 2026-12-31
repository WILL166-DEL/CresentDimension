package com.crescent.client;

import com.crescent.CrescentMod;
import com.crescent.CrescentPortal;
import com.crescent.Moonwater;
import com.crescent.mixin.GameRendererInvoker;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;

/** The living sky (aurora, nebula, ringed moon) and the moonlight bloom, both drawn by the mod's own shaders. */
public final class CrescentShaders {
	private static final Identifier MOONLIGHT = CrescentMod.id("moonlight");
	private static final RenderPipeline SKY_PIPELINE = RenderPipeline.builder()
			.withLocation(CrescentMod.id("pipeline/crescent_sky"))
			.withBindGroupLayout(BindGroupLayouts.GLOBALS)
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withVertexShader(CrescentMod.id("core/crescent_sky"))
			.withFragmentShader(CrescentMod.id("core/crescent_sky"))
			.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withColorTargetState(ColorTargetState.DEFAULT)
			// The game uses reversed depth, so "greater" means closer: land and clouds stay in front of the sky.
			.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
			.withCull(false)
			.build();
	private static final RenderType SKY = RenderType.create("crescent_sky", RenderSetup.nonOitBuilder(SKY_PIPELINE).createRenderSetup());
	private static final int[][] FACES = {
			{-1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1, -1}, {-1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1},
			{-1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1}, {1, -1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1},
			{-1, -1, -1, 1, -1, -1, 1, -1, 1, -1, -1, 1}, {-1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1}};

	/** Lighter settings help weak computers and phones. */
	public enum Mode { FULL, SKY_ONLY, OFF }

	public static Mode mode = Mode.FULL;
	private static boolean applied;

	private CrescentShaders() {}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(CrescentShaders::sky);
	}

	private static boolean here(Minecraft client) {
		return client.level != null && client.level.dimension() == CrescentPortal.CRESCENT;
	}

	private static void sky(LevelSubmitContext context) {
		Minecraft client = Minecraft.getInstance();
		if (mode == Mode.OFF || !here(client)) return;
		// Blindness and darkness should hide the sky too.
		if (client.player != null && (client.player.hasEffect(MobEffects.BLINDNESS) || client.player.hasEffect(MobEffects.DARKNESS))) return;
		// Below the surface, the deep blue of the water takes over.
		if (client.player != null && client.level.getFluidState(BlockPos.containing(client.player.getEyePosition())).is(Moonwater.TAG)) return;
		float r = context.levelState().cameraRenderState.depthFar * 0.55f;
		PoseStack pose = context.poseStack();
		context.submitNodeCollector().submitCustomGeometry(pose, SKY, (entry, buffer) -> {
			for (int[] f : FACES) for (int i = 0; i < 12; i += 3) vertex(buffer, entry, f[i], f[i + 1], f[i + 2], r);
		});
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, int x, int y, int z, float r) {
		buffer.addVertex(pose, x * r, y * r, z * r).setColor(x > 0 ? 255 : 0, y > 0 ? 255 : 0, z > 0 ? 255 : 0, 255);
	}

	/** Turns the bloom on in the Crescent Dimension and off everywhere else. */
	public static void tick(Minecraft client) {
		boolean want = mode == Mode.FULL && here(client);
		if (want) {
			if (!applied || client.level.getGameTime() % 20 == 0) ((GameRendererInvoker) client.gameRenderer).crescent$setPostEffect(MOONLIGHT);
			applied = true;
		} else if (applied) {
			((GameRendererInvoker) client.gameRenderer).crescent$clearPostEffect();
			applied = false;
		}
	}
}
