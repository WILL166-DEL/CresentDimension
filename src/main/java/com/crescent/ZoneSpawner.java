package com.crescent;

import java.util.List;

import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps all 11 Crescent species populated around players in the Crescent Dimension. */
public final class ZoneSpawner {
	private record Def(String id, String kind, int weight, int cap, int minR, int maxR) {}

	private static final List<Def> DEFS = List.of(
			new Def("moon_grazer", "land", 12, 5, 12, 40), new Def("lunar_moth", "fly", 10, 5, 12, 40),
			new Def("glimmer_fin", "water", 12, 6, 10, 48), new Def("pebble_shell", "land", 10, 4, 12, 40),
			new Def("crescent_wisp", "fly", 6, 3, 12, 40), new Def("eclipse_stag", "land", 6, 3, 14, 40),
			new Def("dusk_kin", "land", 3, 2, 14, 36), new Def("umbral_stalker", "land", 12, 5, 18, 44),
			new Def("spore_hulk", "land", 5, 2, 22, 46), new Def("rift_weaver", "land", 10, 4, 16, 42));
	private static final Def WARDEN = new Def("crescent_warden", "land", 0, 1, 48, 62);
	private static final Random RNG = new Random();

	private ZoneSpawner() {}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 != 0) return;
			ServerLevel level = server.getLevel(CrescentPortal.CRESCENT);
			if (level == null || !level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
			for (ServerPlayer p : level.players()) spawnAround(server, level, p);
		});
	}

	private static void spawnAround(MinecraftServer server, ServerLevel level, ServerPlayer p) {
		List<Mob> near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80),
				m -> "crescent".equals(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace()));
		if (near.size() >= 28) return;
		for (int n = 0; n < 2; n++) {
			List<Def> pool = DEFS.stream().filter(d -> near.stream().filter(m ->
					BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals(d.id())).count() < d.cap()).toList();
			if (pool.isEmpty()) break;
			int total = pool.stream().mapToInt(Def::weight).sum();
			int roll = RNG.nextInt(total);
			Def pick = pool.get(0);
			for (Def d : pool) { roll -= d.weight(); if (roll < 0) { pick = d; break; } }
			trySpawn(server, level, p, pick);
		}
		// the mini-boss reappears rarely, and only if none is within 160 blocks
		boolean wardenNear = !level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(160),
				m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals("crescent_warden")).isEmpty();
		if (!wardenNear && RNG.nextDouble() < 0.015) trySpawn(server, level, p, WARDEN);
	}

	private static void trySpawn(MinecraftServer server, ServerLevel level, ServerPlayer p, Def def) {
		for (int a = 0; a < 14; a++) {
			double ang = RNG.nextDouble() * Math.PI * 2, dist = def.minR() + RNG.nextDouble() * (def.maxR() - def.minR());
			int x = (int) Math.floor(p.getX() + Math.cos(ang) * dist), z = (int) Math.floor(p.getZ() + Math.sin(ang) * dist);
			Integer y = findY(level, x, z, (int) p.getY(), def.kind().equals("water"));
			if (y == null) continue;
			EntityType<? extends Mob> type = ModEntities.ALL.get(def.id());
			Mob mob = type.create(level, EntitySpawnReason.NATURAL);
			if (mob == null) return;
			mob.snapTo(x + 0.5, def.kind().equals("fly") ? y + 3 : y, z + 0.5, RNG.nextFloat() * 360, 0);
			if (level.noCollision(mob)) level.addFreshEntity(mob);
			return;
		}
	}

	private static Integer findY(ServerLevel level, int x, int z, int cy, boolean water) {
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int y = cy + 24; y >= cy - 30; y--) {
			m.set(x, y, z);
			if (!level.hasChunkAt(m)) return null;
			BlockState s = level.getBlockState(m);
			if (water) {
				if (s.is(Blocks.WATER)) return y;
				continue;
			}
			if (s.is(ModBlocks.PALE_REGOLITH) || s.is(ModBlocks.MOONLIT_TURF) || s.is(ModBlocks.UMBRAL_SLATE)) {
				if (level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty() && level.getBlockState(m.above(2)).isAir()) return y + 1;
			}
		}
		return null;
	}
}
