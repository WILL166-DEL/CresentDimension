package com.crescent.entity;

import com.crescent.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Climbs walls like a spider, always hunts, and steps through rifts to flank its prey. */
public class RiftWeaver extends Spider {
	private int riftCooldown = 60;

	public RiftWeaver(EntityType<? extends Spider> type, Level level) {
		super(type, level);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity target = getTarget();
		if (target == null || --riftCooldown > 0 || distanceToSqr(target) < 16 || distanceToSqr(target) > 400) return;
		riftCooldown = 100 + getRandom().nextInt(60);
		Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
		if (!level.noCollision(this, getBoundingBox().move(behind.subtract(position())))) return;
		Fx.puff(level, ParticleTypes.REVERSE_PORTAL, position().add(0, 0.5, 0), 50, 0.6, 0.1);
		teleportTo(behind.x, behind.y, behind.z);
		Fx.puff(level, ParticleTypes.PORTAL, behind.add(0, 0.5, 0), 50, 0.6, 0.4);
		Fx.sound(level, behind, "entity.enderman.teleport", 0.8f, 1.6f);
	}
}
