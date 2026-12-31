package com.crescent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Terrain destruction for the main boss. It obeys the mob griefing game rule. */
public final class Ruin {
	private Ruin() {}

	/** Gates, chests, machines, bedrock and obsidian always survive. */
	private static boolean breakable(ServerLevel level, BlockPos pos, BlockState s) {
		if (s.isAir() || !level.getFluidState(pos).isEmpty() || s.hasBlockEntity() || s.is(ModBlocks.CRESCENT_PORTAL) || s.is(ModBlocks.CRYSTALLINE_BLOCK)) return false;
		float hardness = s.getDestroySpeed(level, pos);
		return hardness >= 0 && hardness < 50;
	}

	/** Digs a bowl and throws some of the blocks out as rubble. Returns how many blocks were broken. */
	public static int crater(ServerLevel level, Vec3 center, double radius, int rubble) {
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return 0;
		RandomSource random = level.getRandom();
		int r = (int) Math.ceil(radius), broken = 0;
		BlockPos mid = BlockPos.containing(center);
		for (BlockPos p : BlockPos.betweenClosed(mid.offset(-r, -r, -r), mid.offset(r, r, r))) {
			Vec3 at = Vec3.atCenterOf(p);
			double dx = at.x - center.x, dy = (at.y - center.y) * (at.y < center.y ? 1.7 : 1), dz = at.z - center.z;
			if (Math.sqrt(dx * dx + dy * dy + dz * dz) + random.nextDouble() * 0.8 > radius) continue;
			BlockState s = level.getBlockState(p);
			if (!breakable(level, p, s)) continue;
			broken++;
			BlockPos pos = p.immutable();
			if (rubble > 0 && random.nextInt(5) == 0 && !s.getCollisionShape(level, pos).isEmpty()) {
				rubble--;
				FallingBlockEntity f = FallingBlockEntity.fall(level, pos, s);
				f.disableDrop();
				f.setPos(at.x, at.y + 0.6, at.z);
				Vec3 out = new Vec3(dx, 0, dz).normalize().scale(0.18 + random.nextDouble() * 0.3);
				f.setDeltaMovement(out.x, 0.45 + random.nextDouble() * 0.55, out.z);
				f.syncVelocity = true;
			} else {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				if (random.nextInt(6) == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y, at.z, 8, 0.4, 0.4, 0.4, 0.1);
			}
		}
		return broken;
	}

	/** Clears everything the boss walks through, so it can never be trapped or hidden from. */
	public static void clear(ServerLevel level, AABB box) {
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
		boolean any = false;
		for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			BlockState s = level.getBlockState(p);
			if (!breakable(level, p, s)) continue;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.05);
			level.setBlock(p.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			any = true;
		}
		if (any) Fx.sound(level, box.getCenter(), "block.deepslate.break", 1.5f, 0.6f);
	}
}
