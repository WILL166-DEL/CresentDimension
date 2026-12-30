package com.crescent.client;

import com.crescent.CrescentMod;
import com.crescent.entity.EclipseSovereign;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

public class CrescentRenderer<T extends Mob> extends MobRenderer<T, CrescentRenderState, CrescentModel> {
	private final Identifier texture;
	private final boolean sovereign;

	public CrescentRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		super(context, new CrescentModel(context.bakeLayer(CrescentClient.layer(name)), name), shadow);
		this.sovereign = name.equals("eclipse_sovereign");
		this.texture = CrescentMod.id("textures/entity/" + name + ".png");
		RenderType glow = RenderTypes.eyes(CrescentMod.id("textures/entity/" + name + "_glow.png"));
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() { return glow; }
		});
	}

	@Override
	public CrescentRenderState createRenderState() { return new CrescentRenderState(); }

	@Override
	public void extractRenderState(T mob, CrescentRenderState state, float partialTick) {
		super.extractRenderState(mob, state, partialTick);
		state.attack = mob.getSwingAnimation(partialTick);
		state.angry = mob.isAggressive();
		if (mob instanceof EclipseSovereign boss) {
			state.move = boss.move();
			state.moveTime = boss.moveTime(partialTick);
			state.phase = boss.phase();
			state.death = boss.deathTime > 0 ? boss.deathTime + partialTick : 0;
		}
	}

	@Override
	protected void scale(CrescentRenderState state, PoseStack pose) { if (sovereign) pose.scale(1.25F, 1.25F, 1.25F); }

	/** The Sovereign has its own death animation, so it must not tip over like other mobs. */
	@Override
	protected float getFlipDegrees() { return sovereign ? 0 : super.getFlipDegrees(); }

	@Override
	public Identifier getTextureLocation(CrescentRenderState state) { return texture; }
}
