package com.crescent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Flint & Steel on a Crystalline Block frame opens a way between any dimension and the Crescent Dimension. */
public final class CrescentPortal {
	public static final ResourceKey<Level> CRESCENT = ResourceKey.create(Registries.DIMENSION, CrescentMod.id("crescent"));
	/** Players standing in a portal they already used. They must step out before it works again. */
	private static final Set<UUID> INSIDE = new HashSet<>();

	private CrescentPortal() {}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!player.getItemInHand(hand).is(Items.FLINT_AND_STEEL) || !level.getBlockState(hit.getBlockPos()).is(ModBlocks.CRYSTALLINE_BLOCK)) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;
			BlockPos start = hit.getBlockPos().relative(hit.getDirection());
			if (!ignite(server, start)) return InteractionResult.PASS;
			Vec3 at = Vec3.atCenterOf(start);
			Fx.sound(server, at, "block.end_portal.spawn", 0.7f, 1.4f);
			Fx.puff(server, ParticleTypes.END_ROD, at, 60, 1, 0.15);
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
				BlockPos feet = p.blockPosition();
				boolean in = p.isAlive() && (p.level().getBlockState(feet).is(ModBlocks.CRESCENT_PORTAL) || p.level().getBlockState(feet.above()).is(ModBlocks.CRESCENT_PORTAL));
				if (!in) INSIDE.remove(p.getUUID());
				else if (INSIDE.add(p.getUUID())) travel(p);
			}
		});
	}

	private static boolean empty(Level level, BlockPos pos) {
		BlockState s = level.getBlockState(pos);
		return s.isAir() || s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE);
	}

	private static boolean frame(Level level, BlockPos pos) { return level.getBlockState(pos).is(ModBlocks.CRYSTALLINE_BLOCK); }

	public static boolean ignite(ServerLevel level, BlockPos start) {
		if (!empty(level, start)) return false;
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			List<BlockPos> inside = scan(level, start, axis);
			if (inside.isEmpty()) continue;
			BlockState portal = ModBlocks.CRESCENT_PORTAL.defaultBlockState().setValue(PortalBlock.AXIS, axis);
			for (BlockPos p : inside) level.setBlock(p, portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			return true;
		}
		return false;
	}

	/** The empty rectangle around the start, if Crystalline Blocks fully enclose it. Corners are optional. */
	private static List<BlockPos> scan(Level level, BlockPos start, Direction.Axis axis) {
		Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
		BlockPos corner = start;
		for (int i = 0; i < 22 && empty(level, corner.below()); i++) corner = corner.below();
		for (int i = 0; i < 22 && empty(level, corner.relative(side, -1)); i++) corner = corner.relative(side, -1);
		int width = 0, height = 0;
		while (width < 22 && empty(level, corner.relative(side, width))) width++;
		while (height < 22 && empty(level, corner.above(height))) height++;
		if (width < 2 || height < 3 || width > 21 || height > 21) return List.of();
		List<BlockPos> inside = new ArrayList<>();
		for (int y = -1; y <= height; y++) for (int w = -1; w <= width; w++) {
			boolean edgeY = y == -1 || y == height, edgeW = w == -1 || w == width;
			if (edgeY && edgeW) continue;
			BlockPos p = corner.relative(side, w).above(y);
			if (edgeY || edgeW ? !frame(level, p) : !empty(level, p)) return List.of();
			if (!edgeY && !edgeW) inside.add(p);
		}
		return inside;
	}

	private static void travel(ServerPlayer p) {
		boolean leaving = p.level().dimension() == CRESCENT;
		ServerLevel from = p.level(), to = leaving ? from.getServer().overworld() : from.getServer().getLevel(CRESCENT);
		if (to == null) {
			p.sendSystemMessage(Component.literal("The Crescent Dimension did not load. Check the server log."));
			return;
		}
		Vec3 target = findOrBuild(to, p.blockPosition());
		Fx.sound(from, p.position(), "block.portal.travel", 0.25f, 1.5f);
		if (!leaving) CrescentData.get(to.getServer()).addGate(BlockPos.containing(target));
		p.teleportTo(to, target.x, target.y, target.z, Set.of(), p.getYRot(), p.getXRot(), true);
		p.resetFallDistance();
		Fx.effect(p, MobEffects.SLOW_FALLING, 60, 0);
		Fx.sound(to, target, "block.amethyst_block.resonate", 1, 0.8f);
	}

	private static Vec3 findOrBuild(ServerLevel level, BlockPos near) {
		int x = near.getX(), z = near.getZ();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int r = 0; r <= 8; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
			if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
			for (int y = level.getMinY(); y <= level.getMaxY(); y++) {
				if (level.getBlockState(m.set(x + dx, y, z + dz)).is(ModBlocks.CRESCENT_PORTAL)) return Vec3.atBottomCenterOf(m);
			}
		}
		level.getChunk(x >> 4, z >> 4);
		int y = Math.clamp(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), level.getMinY() + 8, level.getMaxY() - 12);
		BlockState floor = level.dimension() == CRESCENT ? ModBlocks.UMBRAL_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState();
		for (int dx = -2; dx <= 5; dx++) for (int dz = -3; dz <= 3; dz++) {
			level.setBlock(new BlockPos(x + dx, y - 1, z + dz), floor, Block.UPDATE_ALL);
			for (int dy = 0; dy <= 5; dy++) level.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (int dx = 0; dx <= 3; dx++) for (int dy = 0; dy <= 4; dy++) {
			if (dx == 0 || dx == 3 || dy == 0 || dy == 4) level.setBlock(new BlockPos(x + dx, y - 1 + dy, z), ModBlocks.CRYSTALLINE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		}
		ignite(level, new BlockPos(x + 1, y, z));
		return new Vec3(x + 2, y, z + 1.8);
	}
}
