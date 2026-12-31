package com.crescent.client;

import com.crescent.ModItems;
import com.crescent.entity.ChakramEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the flying chakram as its real 3D model, spinning flat and tilting into its path. */
public class ChakramRenderer extends EntityRenderer<ChakramEntity, ChakramRenderer.State> {
	public static class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, bank;
	}

	private final ItemModelResolver items;

	public ChakramRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.items = context.getItemModelResolver();
		this.shadowRadius = 0.3F;
	}

	@Override
	public State createRenderState() { return new State(); }

	@Override
	public void extractRenderState(ChakramEntity disc, State state, float partialTick) {
		super.extractRenderState(disc, state, partialTick);
		items.updateForNonLiving(state.item, new ItemStack(ModItems.TWILIGHT_CHAKRAM), ItemDisplayContext.NONE, disc);
		var v = disc.getDeltaMovement();
		state.yaw = (float) Math.toDegrees(Math.atan2(v.x, v.z));
		state.bank = (float) Math.toDegrees(Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)));
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0, 0.125F, 0);
		pose.rotateDegrees(Axis.YP, state.yaw);
		pose.rotateDegrees(Axis.XP, 90 - state.bank);
		pose.rotateDegrees(Axis.ZP, state.ageInTicks * 47);
		pose.scale(1.15F, 1.15F, 1.15F);
		state.item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
