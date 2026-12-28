package com.crescent.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CrescentRenderState extends LivingEntityRenderState {
	/** 0 when idle, rising to 1 through a melee swing. */
	public float attack;
	public boolean angry;
}
