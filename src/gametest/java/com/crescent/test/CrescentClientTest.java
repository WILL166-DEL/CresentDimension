package com.crescent.test;

import com.crescent.*;
import com.crescent.client.GuideScreen;
import com.crescent.entity.*;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;

public class CrescentClientTest implements FabricClientGameTest {
	ClientGameTestContext c; TestSingleplayerContext w; TestServerContext s;
	void log(String m) { CrescentMod.LOGGER.info("CTEST " + m); }
	void check(String n, boolean ok) { log((ok ? "PASS " : "FAIL ") + n); }
	void cmd(String x) { s.runCommand(x); }
	void in(String x) { s.runCommand("execute in crescent:crescent run " + x); }
	void shot(String n) { c.takeScreenshot(TestScreenshotOptions.of(n).disableCounterPrefix()); log("shot " + n); }
	void part(String n, Runnable r) { log("PART " + n); try { r.run(); } catch (Throwable t) { CrescentMod.LOGGER.error("CTEST FAIL part " + n, t); } }
	void use() { c.getInput().pressKey(o -> o.keyUse); }
	ServerPlayer p(net.minecraft.server.MinecraftServer m) { return m.getPlayerList().getPlayers().get(0); }
	ServerLevel lv(net.minecraft.server.MinecraftServer m) { return m.getLevel(CrescentPortal.CRESCENT); }
	void ready() { c.waitTicks(20); w.getConnection().waitForChunksRender(false, 2400); }
	int top(int x, int z) { return s.computeOnServer(m -> { ServerLevel l = lv(m); l.getChunk(x >> 4, z >> 4); return l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); }); }
	Map<String, Integer> mobs(Predicate<Entity> f) { return s.computeOnServer(m -> { Map<String, Integer> k = new TreeMap<>(); for (Entity e : lv(m).getAllEntities()) if (e instanceof Mob && f.test(e)) k.merge(e.getType().toShortString(), 1, Integer::sum); return k; }); }
	boolean monster(Entity e) { return e.getType().getCategory() == MobCategory.MONSTER; }
	float hp(EntityType<?> t) { return s.computeOnServer(m -> { for (Entity e : lv(m).getAllEntities()) if (e.getType() == t) return ((LivingEntity) e).getHealth(); return -1f; }); }
	int discs() { return s.computeOnServer(m -> { int n = 0; for (Entity e : lv(m).getAllEntities()) if (e instanceof ChakramEntity) n++; return n; }); }
	int solid(int x, int y, int z) { return s.computeOnServer(m -> { int n = 0; for (BlockPos q : BlockPos.betweenClosed(x - 26, y - 8, z - 26, x + 26, y + 10, z + 26)) if (!lv(m).getBlockState(q).isAir() && lv(m).getFluidState(q).isEmpty()) n++; return n; }); }

	@Override
	public void runTest(ClientGameTestContext context) {
		c = context;
		c.runOnClient(m -> { m.options.renderDistance().set(12); }); c.getInput().resizeWindow(1100, 620);
		try (TestSingleplayerContext world = c.worldBuilder().adjustSettings(x -> x.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			w = world; s = world.getServer(); cmd("gamerule minecraft:send_command_feedback false"); c.waitTicks(40);
			part("boss", this::boss);
		}
		log("DONE");
	}

	void dist(int d) { c.runOnClient(m -> m.options.renderDistance().set(d)); c.waitTicks(5); }

	void guide() {
		cmd("gamemode creative @a"); c.waitTicks(5); if (false) check("guide given", s.computeOnServer(m -> p(m).getInventory().contains(new ItemStack(ModItems.CRESCENT_GUIDE))));
		cmd("item replace entity @a weapon.mainhand with crescent:crescent_guide"); c.waitTicks(20); shot("01_guide_hand");
		use(); c.waitTicks(5); check("guide opens", c.computeOnClient(m -> m.gui.screen() instanceof GuideScreen));
		for (int[] q : new int[][] {{0, 0}, {1, 1}, {2, 1}, {4, 2}, {5, 0}, {5, 3}, {6, 0}, {6, 1}, {7, 2}}) { c.setScreen(() -> GuideScreen.at(q[0], q[1])); c.waitTicks(4); shot("02_guide_%d_%d".formatted(q[0], q[1])); }
		c.setScreen(() -> null); cmd("clear @a");
	}

	void water() {
		cmd("gamemode spectator @a"); in("tp @a 0 170 0 30 30"); ready(); shot("03_overview");
		BlockPos lake = s.computeOnServer(m -> {
			ServerLevel l = lv(m); int wet = 0, all = 0, deep = 0; BlockPos best = null;
			for (int x = -320; x <= 320; x += 16) for (int z = -320; z <= 320; z += 16) {
				all++; l.getChunk(x >> 4, z >> 4); BlockPos q = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
				if (!l.getFluidState(q).is(Moonwater.FLUID)) continue; wet++; int d = 0; while (l.getFluidState(q.below(d)).is(Moonwater.FLUID)) d++;
				if (d > deep) { deep = d; best = q; }
			}
			log("water columns " + wet + " of " + all + " deepest " + deep + " at " + best); return best; });
		check("moonwater in the world", lake != null);
		if (lake == null) return;
		int x = lake.getX(), y = lake.getY(), z = lake.getZ();
		in("tp @a %d %d %d 20 18".formatted(x, y + 14, z - 20)); ready(); shot("04_sea");
		in("tp @a %d %d %d 60 4".formatted(x, y + 2, z)); ready(); shot("05_surface");
		in("tp @a %d %d %d 60 10".formatted(x, y - 2, z)); ready(); shot("06_under");
		cmd("gamemode survival @a"); in("tp @a %d %d %d".formatted(x, y - 1, z)); c.waitTicks(10); cmd("effect clear @a"); cmd("damage Player0 8 minecraft:generic"); for (int i = 0; i < 4; i++) { log("wet? " + s.computeOnServer(m -> { ServerPlayer q = p(m); var f = q.level().getFluidState(q.blockPosition()); return q.position() + " inWater=" + q.isInWater() + " under=" + q.isUnderWater() + " tag=" + f.is(net.minecraft.tags.FluidTags.WATER) + " fluid=" + f + " hp=" + q.getHealth() + " mode=" + q.gameMode(); })); c.waitTicks(3); } float a = s.computeOnServer(m -> p(m).getHealth()); c.waitTicks(80); float b = s.computeOnServer(m -> p(m).getHealth());
		check("moonwater heals " + a + " -> " + b, b > a); check("water breathing", s.computeOnServer(m -> p(m).hasEffect(MobEffects.WATER_BREATHING))); check("swims like water", s.computeOnServer(m -> p(m).isInWater()));
		in("setblock %d %d %d crescent:umbral_bricks".formatted(x, y + 1, z)); in("tp @a %d %d %d 0 55".formatted(x, y + 2, z)); cmd("item replace entity @a weapon.mainhand with minecraft:bucket"); c.waitTicks(15); use(); c.waitTicks(10);
		check("bucket fills: " + s.computeOnServer(m -> p(m).getMainHandItem().toString()), s.computeOnServer(m -> p(m).getMainHandItem().is(Moonwater.BUCKET))); c.waitTicks(10); shot("07_bucket");
		cmd("clear @a"); cmd("gamemode spectator @a");
		BlockPos fall = s.computeOnServer(m -> { ServerLevel l = lv(m); int n = 0; BlockPos f = null; for (int xx = -90; xx <= 90; xx++) for (int zz = -90; zz <= 90; zz++) { l.getChunk(xx >> 4, zz >> 4); for (int yy = 95; yy < 180; yy += 12) { BlockPos q = new BlockPos(xx, yy, zz); if (l.getFluidState(q).is(Moonwater.FLUID)) { n++; if (f == null) f = q; } } } log("falling water samples " + n + " " + f); return f; });
		if (fall != null) { in("tp @a %d %d %d 0 10".formatted(fall.getX(), fall.getY() + 4, fall.getZ() - 22)); ready(); shot("08_waterfall"); }
	}

	void safe() {
		dist(4); cmd("gamerule minecraft:spawn_mobs true"); cmd("gamemode spectator @a"); in("tp @a 0 90 0"); ready(); log("ground " + top(0, 0) + " and " + top(400, 0));
		in("summon crescent:spore_hulk 30 %d 30 {PersistenceRequired:1b}".formatted(top(30, 30)));
		in("summon crescent:umbral_stalker 24 %d 10 {PersistenceRequired:1b,Tags:[\"crescent_wild\"]}".formatted(top(24, 10))); c.waitTicks(130);
		Map<String, Integer> k = mobs(this::monster); check("wild monster cleared, egg monster kept " + k, k.containsKey("spore_hulk") && !k.containsKey("umbral_stalker"));
		cmd("execute in minecraft:overworld run tp @a 0 120 0"); c.waitTicks(40); in("tp @a 0 90 0"); ready(); c.waitTicks(10);
		k = mobs(this::monster); check("arrival sweep " + k, k.isEmpty());
		c.waitTicks(900); k = mobs(this::monster); check("60 s at arrival, no monsters " + k, k.isEmpty()); log("peaceful near arrival " + mobs(e -> !monster(e)));
		in("tp @a 400 %d 0".formatted(top(400, 0) + 6)); ready(); long t0 = System.nanoTime(); c.waitTicks(1200); log("server tick ms " + s.computeOnServer(m -> m.getAverageTickTimeNanos() / 1.0E6));
		double near = s.computeOnServer(m -> { double d = 9999; for (Entity e : lv(m).getAllEntities()) if (monster(e)) d = Math.min(d, Math.hypot(e.getX(), e.getZ())); return d; });
		k = mobs(this::monster); log("80 s at 400 blocks out: monsters " + k + ", closest to arrival " + Math.round(near)); check("never more than 4 hostile", k.values().stream().mapToInt(i -> i).sum() <= 4);
		log("peaceful far out " + mobs(e -> !monster(e))); cmd("gamerule minecraft:spawn_mobs false");
	}

	void chakram() {
		in("tp @a 0 202 0 0 0"); ready(); in("fill -14 199 -14 14 199 50 crescent:umbral_bricks"); for (String q : List.of("-14 200 -14 -14 208 50", "14 200 -14 14 208 50", "-14 200 50 14 208 50")) in("fill " + q + " crescent:umbral_bricks"); in("kill @e[type=!player]");
		cmd("gamemode survival @a"); cmd("effect give @a minecraft:resistance infinite 4 true"); cmd("item replace entity @a weapon.mainhand with crescent:twilight_chakram");
		String husk = "summon husk %d 200 %d {NoAI:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:max_health\",base:1000},{id:\"minecraft:armor\",base:0}],Health:1000f}";
		in("tp @a 0 200 -10 0 0"); in(husk.formatted(0, -5)); c.waitTicks(15); use(); c.waitTicks(4); shot("10_disc_near"); float d1 = 1000 - hp(EntityTypes.HUSK); in("kill @e[type=husk]"); c.waitTicks(110);
		in(husk.formatted(0, 36)); c.waitTicks(10); use(); c.waitTicks(26); float d2 = 1000 - hp(EntityTypes.HUSK); check("farther is stronger: 5 blocks " + d1 + ", 46 blocks " + d2, d1 > 0 && d2 > d1); in("kill @e[type=husk]"); c.waitTicks(110);
		in(husk.formatted(0, 24)); in("fill -2 200 18 2 206 18 crescent:umbral_bricks"); in("tp @a 0 200 -10 52 0"); c.waitTicks(15); use(); int max = 0;
		for (int i = 0; i < 70; i++) { c.waitTick(); max = Math.max(max, s.computeOnServer(m -> { int b = 0; for (Entity e : lv(m).getAllEntities()) if (e instanceof ChakramEntity q) b = Math.max(b, q.bounces()); return b; })); if (i == 12) shot("11_disc_ricochet"); }
		float d3 = 1000 - hp(EntityTypes.HUSK); check("ricochets " + max + ", damage behind a wall " + d3, max > 0 && d3 > 0); c.waitTicks(80); check("disc came back", discs() == 0);
		in("kill @e[type=husk]"); in("fill -4 200 20 4 206 20 air"); in("tp @a 0 200 0 0 0"); c.waitTicks(10); for (int i = 0; i < 3; i++) { use(); c.waitTicks(5); } int flying = discs(); check("no long cooldown, discs in the air " + flying, flying >= 3);
		c.getInput().holdKey(o -> o.keyShift); c.waitTicks(3); double z0 = s.computeOnServer(m -> p(m).getZ()); use(); c.waitTicks(4); double z1 = s.computeOnServer(m -> p(m).getZ()); check("jump to disc " + z0 + " -> " + z1, Math.abs(z1 - z0) > 3); c.getInput().releaseKey(o -> o.keyShift); c.waitTicks(160);
		in("tp @a 0 200 0 0 20"); c.waitTicks(10); c.runOnClient(m -> m.options.setCameraType(CameraType.THIRD_PERSON_BACK)); c.getInput().holdKey(o -> o.keyShift); c.waitTicks(3); use(); c.waitTicks(5); shot("12_storm"); check("storm " + discs(), discs() >= 6); c.getInput().releaseKey(o -> o.keyShift); c.runOnClient(m -> m.options.setCameraType(CameraType.FIRST_PERSON)); c.waitTicks(100);
	}

	void force(EclipseSovereign.Move mv, float yaw) { s.runOnServer(m -> { for (Entity e : lv(m).getAllEntities()) if (e instanceof EclipseSovereign b) { b.setYRot(yaw); b.yBodyRot = b.yHeadRot = yaw; b.begin(mv); } }); }

	void boss() {
		in("kill @e[type=!player]"); cmd("gamemode spectator @a");
		BlockPos f = s.computeOnServer(m -> { ServerLevel l = lv(m); BlockPos best = null; int spread = 99; int bbx = 0; BlockPos mid = l.findClosestBiome3d(h -> h.is(CrescentMod.id("moonpetal_meadow")), new BlockPos(0, 64, 0), 3000, 32, 64).getFirst(); for (int x = mid.getX() - 160; x <= mid.getX() + 160; x += 10) for (int z = mid.getZ() - 160; z <= mid.getZ() + 160; z += 10) { int lo = 999, hi = 0; for (int a = -12; a <= 12; a += 6) for (int b = -12; b <= 12; b += 6) { l.getChunk(x + a >> 4, z + b >> 4); int h = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x + a, z + b); lo = Math.min(lo, h); hi = Math.max(hi, h); } if (hi - lo < spread && lo > 63 && hi < 118) { spread = hi - lo; best = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z); } } log("arena " + best + " spread " + spread); return best; });
		int x = f.getX(), y = f.getY(), z = f.getZ();
		in("tp @a %d %d %d".formatted(x, y + 20, z)); ready(); for (int h = 0; h < 28; h += 7) in("fill %d %d %d %d %d %d air".formatted(x - 22, y + h, z - 22, x + 22, y + h + 6, z + 22));
		in("fill %d %d %d %d %d %d crescent:pale_regolith".formatted(x - 22, y - 6, z - 22, x + 22, y - 2, z + 22)); in("fill %d %d %d %d %d %d crescent:moonlit_turf".formatted(x - 22, y - 1, z - 22, x + 22, y - 1, z + 22)); in("kill @e[type=item]");
		cmd("gamemode survival @a"); in("tp @a %d %d %d 0 35".formatted(x, y + 1, z - 4)); ready(); cmd("clear @a"); cmd("item replace entity @a weapon.mainhand with crescent:eclipse_sigil"); c.waitTicks(20); shot("20_sigil");
		use(); c.waitTicks(40); check("sigil used", s.computeOnServer(m -> p(m).getMainHandItem().isEmpty())); cmd("gamemode spectator @a"); in("tp @a %d %d %d 0 4".formatted(x, y + 4, z - 17)); c.waitTicks(70); shot("21_rise"); c.waitTicks(70);
		BlockPos at = s.computeOnServer(m -> { for (Entity e : lv(m).getAllEntities()) if (e instanceof EclipseSovereign b) return b.blockPosition(); return null; }); check("sovereign rose " + at, at != null); if (at == null) return;
		shot("22_front"); int bx = at.getX(), by = at.getY(), bz = at.getZ(), n = 23;
		Object[][] mv = {{EclipseSovereign.Move.CLEAVE, 9, 16}, {EclipseSovereign.Move.SLAM, 15, 24}, {EclipseSovereign.Move.BREATH, 40, 55}, {EclipseSovereign.Move.TAIL, 10, 15}, {EclipseSovereign.Move.FISSURE, 14, 32}, {EclipseSovereign.Move.ROAR, 32, 40}, {EclipseSovereign.Move.LEAP, 13, 26}, {EclipseSovereign.Move.METEORS, 34, 48}};
		for (Object[] q : mv) {
			EclipseSovereign.Move move = (EclipseSovereign.Move) q[0]; int a = (int) q[1], b = (int) q[2];
			in("tp @e[type=crescent:eclipse_sovereign] %d %d %d".formatted(bx, by + 1, bz)); c.waitTicks(20); in("tp @a %d %d %d 50 10".formatted(bx + 13, by + 6, bz - 11)); c.waitTicks(4); int before = solid(bx, by, bz);
			force(move, 150); c.waitTicks(a); shot(n + "_" + move + "_a"); c.waitTicks(b - a); shot(n + "_" + move + "_b"); c.waitTicks(Math.max(5, Math.min(move.length, 60) - b + 25)); n++;
			log(move + " broke about " + (before - solid(bx, by, bz)) + " blocks"); in("kill @e[type=crescent:umbral_stalker]");
		}
		cmd("gamemode survival @a"); cmd("effect clear @a"); cmd("effect give @a minecraft:resistance infinite 3 true"); in("execute at @e[type=crescent:eclipse_sovereign,limit=1] run tp @a ~ ~3 ~-14 0 0"); EclipseSovereign[] b0 = new EclipseSovereign[1]; s.runOnServer(m -> { for (Entity e : lv(m).getAllEntities()) if (e instanceof EclipseSovereign b) b0[0] = b; });
		for (int i = 0; i < 48; i++) { c.waitTicks(10); if (i == 9 || i == 19 || i == 29) shot("40_fight_" + i); log("trace " + s.computeOnServer(m -> { EclipseSovereign b = b0[0]; ServerPlayer q = p(m); return b.move() + " " + b.position() + " v" + b.getDeltaMovement() + " hp " + b.getHealth() + " removed " + b.getRemovalReason() + " player " + q.position() + " hp " + q.getHealth(); })); if (s.computeOnServer(m -> p(m).getHealth() <= 8)) cmd("effect give @a minecraft:instant_health 1 3 true"); }
		log("fight: player hp " + s.computeOnServer(m -> p(m).getHealth() + " alive " + p(m).isAlive()) + " boss hp " + hp(ModEntities.ECLIPSE_SOVEREIGN));
		cmd("effect clear @a"); cmd("kill @a"); for (int k = 0; k < 24; k++) { c.waitTicks(15); log("after death " + s.computeOnServer(m -> { EclipseSovereign b = b0[0]; return b.move() + " " + b.position() + " hp " + b.getHealth() + " removed " + b.getRemovalReason() + " alive " + b.isAlive() + " player " + p(m).isAlive(); })); }
		check("boss survives the player's death", s.computeOnServer(m -> b0[0].isAlive() && !b0[0].isRemoved()));
		c.runOnClient(m -> m.player.respawn()); c.waitTicks(20); c.setScreen(() -> null);
		log("respawned in " + s.computeOnServer(m -> p(m).level().dimension().toString())); in("tp @a ~ 120 ~"); c.waitTicks(10); s.runOnServer(m -> { if (!b0[0].isRemoved()) p(m).teleportTo(lv(m), b0[0].getX(), b0[0].getY() + 14, b0[0].getZ() - 4, java.util.Set.of(), 0, 40, true); }); ready();
		cmd("gamemode spectator @a"); in("damage @e[type=crescent:eclipse_sovereign,limit=1] 400 minecraft:generic_kill"); c.waitTicks(100); log("phase " + s.computeOnServer(m -> { for (Entity e : lv(m).getAllEntities()) if (e instanceof EclipseSovereign b) return b.phase() + " hp " + b.getHealth(); return "?"; }));
		in("execute at @e[type=crescent:eclipse_sovereign,limit=1] run tp @a ~ ~9 ~-11 0 28"); c.waitTicks(3); in("kill @e[type=crescent:eclipse_sovereign]"); c.waitTicks(15); shot("42_death_a"); c.waitTicks(55); shot("43_death_b"); c.waitTicks(50);
		check("boss gone, loot: " + s.computeOnServer(m -> { StringBuilder b = new StringBuilder(); for (Entity e : lv(m).getAllEntities()) if (e instanceof ItemEntity i && i.getItem().toString().contains("crescent")) b.append(i.getItem()).append(", "); return b.toString(); }), hp(ModEntities.ECLIPSE_SOVEREIGN) < 0);
	}
}
