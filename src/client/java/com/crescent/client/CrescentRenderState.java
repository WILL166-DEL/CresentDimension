package com.crescent.client;

import com.crescent.entity.EclipseSovereign;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CrescentRenderState extends LivingEntityRenderState {
	/** 0 when idle, rising to 1 through a melee swing. */
	public float attack;
	public boolean angry;
	/** Only used by the Eclipse Sovereign. */
	public EclipseSovereign.Move move = EclipseSovereign.Move.IDLE;
	public float moveTime, death;
	public int phase = 1;
}
