package com.crescent;

import com.crescent.entity.EclipseSovereign;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Used on open ground in the Crescent Dimension, it calls the Eclipse Sovereign. */
public class SigilItem extends Item {
	public SigilItem(Properties properties) { super(properties); }

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
		Vec3 at = Vec3.atBottomCenterOf(context.getClickedPos().above());
		String problem = null;
		if (level.dimension() != CrescentPortal.CRESCENT) problem = "The sigil stays cold. It only answers in the Crescent Dimension.";
		else if (level.getDifficulty() == Difficulty.PEACEFUL) problem = "The sigil stays cold. The Sovereign does not come in Peaceful difficulty.";
		else if (!level.getEntitiesOfClass(EclipseSovereign.class, new AABB(at, at).inflate(160)).isEmpty()) problem = "The Eclipse Sovereign is already here.";
		else if (!level.noCollision(new AABB(at, at).inflate(2, 0, 2).expandTowards(0, 8, 0).move(0, 1.1, 0))) problem = "The Sovereign needs open ground, 5 blocks wide and 9 blocks high.";
		if (problem != null) {
			p.sendOverlayMessage(Component.literal(problem));
			return InteractionResult.FAIL;
		}
		if (!p.hasInfiniteMaterials()) context.getItemInHand().shrink(1);
		Fx.sound(level, at, "block.end_portal.spawn", 2, 0.5f);
		Tasks.run(81, t -> {
			double r = 7 - t * 0.075;
			for (int i = 0; i < 6; i++) {
				double a = t * 0.17 + i * Math.PI / 3;
				Fx.puff(level, Fx.dust(i % 2 == 0 ? Fx.EMBER : Fx.VIOLET, 2.2f), at.add(Math.cos(a) * r, 0.2 + t * 0.06 * (i % 3), Math.sin(a) * r), 2, 0.1, 0);
			}
			if (t % 4 == 0) Fx.puff(level, ParticleTypes.LARGE_SMOKE, at, 14, 1.4, 0.03);
			if (t % 20 == 0) Fx.sound(level, at, "entity.warden.heartbeat", 3, 0.5f + t * 0.006f);
			if (t < 80) return true;
			EclipseSovereign boss = ModEntities.ECLIPSE_SOVEREIGN.create(level, EntitySpawnReason.TRIGGERED);
			if (boss == null) return false;
			float yaw = (float) Math.toDegrees(Math.atan2(p.getZ() - at.z, p.getX() - at.x)) - 90;
			boss.snapTo(at.x, at.y, at.z, yaw, 0);
			boss.yBodyRot = boss.yHeadRot = yaw;
			boss.setPersistenceRequired();
			level.addFreshEntity(boss);
			boss.rise();
			for (ServerPlayer near : level.players()) if (near.distanceToSqr(at) < 128 * 128) near.sendSystemMessage(Component.literal("The Eclipse Sovereign has risen.").withColor(Fx.EMBER));
			return false;
		});
		return InteractionResult.SUCCESS;
	}
}
