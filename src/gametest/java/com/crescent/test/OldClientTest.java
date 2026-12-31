package com.crescent.test;

import com.crescent.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;

public class OldClientTest implements FabricClientGameTest {
	ClientGameTestContext c; TestSingleplayerContext w; TestServerContext s;
	void log(String m) { CrescentMod.LOGGER.info("CTEST " + m); }
	void check(String n, boolean ok) { log((ok ? "PASS " : "FAIL ") + n); }
	void cmd(String x) { s.runCommand(x); }
	void in(String x) { s.runCommand("execute in crescent:crescent run " + x); }
	void shot(String n) { c.waitTicks(6); c.takeScreenshot(TestScreenshotOptions.of(n).disableCounterPrefix()); log("shot " + n); }
	void part(String n, Runnable r) { try { r.run(); } catch (Throwable t) { CrescentMod.LOGGER.error("CTEST FAIL part " + n, t); } }
	ServerPlayer p(net.minecraft.server.MinecraftServer m) { return m.getPlayerList().getPlayers().get(0); }
	void ready() { c.waitTicks(20); w.getConnection().waitForChunksRender(false, 2400); }

	@Override
	public void runTest(ClientGameTestContext context) {
		c = context;
		c.runOnClient(m -> { m.options.renderDistance().set(12); }); c.getInput().resizeWindow(1100, 620);
		try (TestSingleplayerContext world = c.worldBuilder().adjustSettings(x -> x.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			w = world; s = world.getServer(); cmd("gamerule minecraft:send_command_feedback false");
			part("portal", this::portal);
			
			part("biomes", this::biomes);
			part("stage", this::stage);
			part("powers", this::powers);
			
		}
		log("DONE");
	}

	void portal() {
		check("dimension loaded", s.computeOnServer(m -> m.getLevel(CrescentPortal.CRESCENT) != null));
		BlockPos o = s.computeOnServer(m -> p(m).blockPosition().offset(4, 0, 0));
		int x = o.getX(), y = o.getY() + 1, z = o.getZ();
		cmd("fill %d %d %d %d %d %d air".formatted(x - 3, y, z - 3, x + 6, y + 6, z + 6));
		cmd("fill %d %d %d %d %d %d stone".formatted(x - 3, y - 1, z - 3, x + 6, y - 1, z + 6));
		cmd("fill %d %d %d %d %d %d crescent:crystalline_block".formatted(x, y - 1, z, x + 3, y + 3, z));
		cmd("fill %d %d %d %d %d %d air".formatted(x + 1, y, z, x + 2, y + 2, z));
		check("portal lights", s.computeOnServer(m -> CrescentPortal.ignite(m.overworld(), new BlockPos(x + 1, y, z))));
		cmd("tp @a %d %d %d 180 0".formatted(x + 2, y, z + 5)); ready(); shot("01_portal");
		cmd("tp @a %.1f %d %.1f".formatted(x + 2.0, y, z + 0.5)); c.waitTicks(60);
		check("portal travel", s.computeOnServer(m -> p(m).level().dimension() == CrescentPortal.CRESCENT));
		ready(); shot("02_arrival");
		BlockPos here = s.computeOnServer(m -> p(m).blockPosition());
		check("return portal exists", s.computeOnServer(m -> { ServerLevel l = m.getLevel(CrescentPortal.CRESCENT); for (BlockPos q : BlockPos.betweenClosed(here.offset(-6, -4, -6), here.offset(6, 6, 6))) if (l.getBlockState(q).is(ModBlocks.CRESCENT_PORTAL)) return true; return false; }));
	}

	int top(int x, int z) { return s.computeOnServer(m -> { ServerLevel l = m.getLevel(CrescentPortal.CRESCENT); l.getChunk(x >> 4, z >> 4); return l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); }); }

	void sky() {
		cmd("gamemode spectator @a");
		in("tp @a 0 170 0 -157 -24"); ready(); shot("03_sky");
		in("tp @a 0 170 0 30 -30"); c.waitTicks(20); shot("04_aurora");
		in("tp @a 0 190 0 200 35"); ready(); shot("05_overview");
		check("bloom applied", c.computeOnClient(m -> m.gameRenderer.getAppliedPostEffects().toString().contains("moonlight")));
	}

	void biomes() {
		int n = 6;
		for (String b : List.of("crystal_wilds", "moonpetal_meadow", "lunar_grove", "umbral_barrens")) {
			int k = n++;
			BlockPos f = s.computeOnServer(m -> { var r = m.getLevel(CrescentPortal.CRESCENT).findClosestBiome3d(h -> h.is(ResourceKey.create(Registries.BIOME, CrescentMod.id(b))), new BlockPos(0, 64, 0), 3000, 32, 64); return r == null ? null : r.getFirst(); });
			check("biome " + b + " " + f, f != null);
			if (f == null) continue;
			int y = top(f.getX(), f.getZ());
			in("tp @a %d %d %d -157 8".formatted(f.getX(), Math.min(y, 118) + 7, f.getZ())); ready(); shot("0" + k + "_" + b);
		}
		in("tp @a 306 120 286 0 12"); ready(); for (String feature : List.of("moon_shrine")) {
			int y = top(300, 300);
			in("place feature crescent:%s 300 %d 300".formatted(feature, y - 1)); in("tp @a 306 %d 286 0 12".formatted(y + 5)); ready(); shot("10_shrine");
			in("tp @a 306 %d 288 0 30".formatted(y + 13)); ready(); shot("10_shrine_top"); log("shrine blocks " + s.computeOnServer(m -> { ServerLevel l = m.getLevel(CrescentPortal.CRESCENT); Map<String, Integer> k = new TreeMap<>(); for (BlockPos q : BlockPos.betweenClosed(284, y - 6, 284, 322, y + 14, 322)) { String b = l.getBlockState(q).getBlock().toString(); if (b.contains("chest") || b.contains("lantern") || b.contains("bricks") || b.contains("celestite_block")) k.merge(b, 1, Integer::sum); } return k; }));
			c.runOnClient(m -> {}); cmd("gamerule minecraft:send_command_feedback true"); in("execute positioned 306 %d 306 run data get block 306 %d 305 LootTable".formatted(y, y)); cmd("gamerule minecraft:send_command_feedback false");
			log("shrine lantern " + s.computeOnServer(m -> m.getLevel(CrescentPortal.CRESCENT).getBlockState(new BlockPos(306, y + 1, 307)).toString()));
		}
	}

	void stage() {
		cmd("gamerule minecraft:spawn_mobs false");
		cmd("gamemode spectator @a"); in("tp @a 0 202 -14 0 8"); ready(); in("fill -20 199 -20 20 199 20 crescent:umbral_bricks"); c.waitTicks(10); check("stage", s.computeOnServer(m -> m.getLevel(CrescentPortal.CRESCENT).getBlockState(new BlockPos(0, 199, 0)).is(ModBlocks.UMBRAL_BRICKS)));
		in("kill @e[type=!player]");
		String[][] rows = {{"moon_grazer", "eclipse_stag", "dusk_kin", "pebble_shell", "lunar_moth", "crescent_wisp"}, {"umbral_stalker", "spore_hulk", "rift_weaver", "crescent_warden", "glimmer_fin"}};
		for (int r = 0; r < 2; r++) {
			for (int i = 0; i < rows[r].length; i++) { String id = rows[r][i]; in("summon crescent:%s %.1f %d 2 {NoAI:1b,Silent:1b,PersistenceRequired:1b,NoGravity:1b,Rotation:[180f,0f]}".formatted(id, (i - (rows[r].length - 1) / 2.0) * (r == 0 ? 2.4 : 3.6), id.contains("moth") || id.contains("wisp") || id.contains("fin") ? 201 : 200)); }
			in("tp @a 0 %d %s 0 %d".formatted(r == 0 ? 201 : 202, r == 0 ? "-6" : "-8", r == 0 ? 8 : 6)); c.waitTicks(20); shot(r == 0 ? "11_mobs_a" : "12_mobs_b");
			in("kill @e[type=!player]"); c.waitTicks(25);
		}
		int i = 0;
		for (ArmorSet set : ArmorSet.values()) {
			in("summon armor_stand %.1f 200 2 {ShowArms:1b,NoBasePlate:1b,Rotation:[%df,0f],equipment:{head:{id:\"crescent:%5$s_helmet\"},chest:{id:\"crescent:%5$s_chestplate\"},legs:{id:\"crescent:%5$s_leggings\"},feet:{id:\"crescent:%5$s_boots\"},mainhand:{id:\"crescent:%3$s\"},offhand:{id:\"crescent:%4$s\"}}}".formatted((i - 2) * 2.1, 180, List.of("comet_spear", "aurora_blade", "eclipse_katana", "tidal_fang_sword", "gravity_maul").get(i), List.of("crescent_scythe", "starcaller_staff", "twilight_chakram", "leviathans_gill_trident", "moonbreaker_axe").get(i), set.id));
			i++;
		}
		in("tp @a 0 200 -4.5 0 8"); c.waitTicks(20); shot("13_armor_front"); in("tp @a 0 200 8.5 180 8"); c.waitTicks(20); shot("14_armor_back"); in("kill @e[type=!player]"); c.waitTicks(25);
		cmd("gamemode creative @a"); i = 0;
		List<String> bl = new ArrayList<>(ModBlocks.ALL.keySet()); bl.remove("crescent_portal");
		for (String b : bl) { in("setblock %d %d %d crescent:%s".formatted((i % 7 - 3) * 2, 200 + 0, 2 + i / 7 * 2, b)); i++; }
		in("tp @a 0 203 -4 0 32"); c.waitTicks(20); shot("15_blocks"); in("fill -8 200 0 8 201 8 air");
		
		int slot = 0; for (String it : List.of("tidal_fang_sword", "crescent_scythe", "starfall_warhammer", "lunar_phase_bow", "aurora_blade", "twilight_chakram", "starcaller_staff", "crystalline_ingot", "starforged_helmet")) cmd("item replace entity @a hotbar.%d with crescent:%s".formatted(slot++, it));
		in("tp @a 0 200 -10 -157 -8"); c.waitTicks(20); shot("16_hand_sword"); int h = 1; for (String it : List.of("crescent_scythe", "lunar_phase_bow", "starfall_warhammer")) { cmd("item replace entity @a weapon.mainhand with crescent:" + it); c.waitTicks(20); shot("16_hand_" + it); }
		slot = 9; for (Item it : ModItems.ALL.values()) { if (slot >= 36) break; int q = slot++; s.runOnServer(m -> p(m).getInventory().setItem(q, new ItemStack(it))); }
		c.runOnClient(m -> m.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL)); cmd("gamemode survival @a"); c.waitTicks(10); c.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player)); c.waitTicks(5); shot("17_items");
		c.setScreen(() -> null); 
	}

	void powers() {
		cmd("gamemode survival @a"); in("tp @a 0 200 0 0 0"); cmd("effect give @a minecraft:resistance infinite 4 true"); c.waitTicks(20);
		for (ArmorSet set : ArmorSet.values()) {
			for (String[] q : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) cmd("item replace entity @a armor.%s with crescent:%s_%s".formatted(q[0], set.id, q[1]));
			c.waitTicks(25);
			log("armor " + set.id + " " + s.computeOnServer(m -> "maxHealth=" + p(m).getMaxHealth() + " armor=" + p(m).getArmorValue() + " fly=" + p(m).getAbilities().mayfly + " effects=" + p(m).getActiveEffects().stream().map(e -> e.getEffect().getRegisteredName() + (e.getAmplifier() + 1)).toList()));
		}
		cmd("item replace entity @a armor.head with air"); c.waitTicks(25);
		check("flight ends", s.computeOnServer(m -> !p(m).getAbilities().mayfly));
		for (String it : List.of("leviathans_gill_trident", "eclipse_glaive", "rift_silk_daggers", "void_siphon_staff", "comet_spear", "eclipse_katana", "moonbreaker_axe", "starcaller_staff", "aurora_blade", "gravity_maul", "twilight_chakram")) {
			in("kill @e[type=!player]"); in("tp @a 0 200 -8 0 0"); c.waitTicks(3);
			in("summon iron_golem 0 200 -4 {NoAI:1b}"); cmd("item replace entity @a weapon.mainhand with crescent:" + it); c.waitTicks(12);
			c.getInput().pressKey(o -> o.keyUse); c.waitTicks(it.equals("gravity_maul") ? 40 : 6);
			if (List.of("aurora_blade", "gravity_maul", "moonbreaker_axe").contains(it)) shot("18_power_" + it);
			c.waitTicks(70);
			float hp = s.computeOnServer(m -> { for (Entity e : m.getLevel(CrescentPortal.CRESCENT).getAllEntities()) if (e.getType() == EntityTypes.IRON_GOLEM) return ((LivingEntity) e).getHealth(); return 0f; });
			check(it + " golem hp " + hp, hp < 100);
		}
		for (String it : List.of("bubble_stream_bow", "lunar_phase_bow")) {
			in("kill @e[type=!player]"); in("tp @a 0 200 -8 0 0"); cmd("clear @a"); cmd("item replace entity @a hotbar.8 with arrow 8"); in("summon husk 0 200 -2 {NoAI:1b,attributes:[{id:\"minecraft:max_health\",base:200}],Health:200f}"); cmd("item replace entity @a weapon.mainhand with crescent:" + it); c.waitTicks(10);
			c.getInput().holdKey(o -> o.keyUse); c.waitTicks(25); log("drawing " + s.computeOnServer(m -> p(m).isUsingItem() + " " + p(m).getMainHandItem())); c.getInput().releaseKey(o -> o.keyUse); c.waitTicks(4); log("arrows " + s.computeOnServer(m -> { StringBuilder b = new StringBuilder(); for (Entity e : m.getLevel(CrescentPortal.CRESCENT).getAllEntities()) if (e instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow || e.getType() == EntityTypes.HUSK) b.append(e.getType().toShortString()).append(e.position()).append(e.entityTags()).append(" "); return b.toString(); })); shot("18_power_" + it); c.waitTicks(50);
			float hp = s.computeOnServer(m -> { for (Entity e : m.getLevel(CrescentPortal.CRESCENT).getAllEntities()) if (e.getType() == EntityTypes.HUSK) return ((LivingEntity) e).getHealth(); return 0f; });
			check(it + " husk hp " + hp, hp < 200);
		}
	}

	void boss() {
		in("kill @e[type=!player]"); in("tp @a 0 200 -8 0 0");  c.waitTicks(5);
		in("summon crescent:crescent_warden 0 200 0"); c.waitTicks(40); shot("19_boss");
		in("damage @e[type=crescent:crescent_warden,limit=1] 220 minecraft:generic_kill"); c.waitTicks(200); shot("20_boss_fight");
		log("boss " + s.computeOnServer(m -> { int st = 0; float hp = -1; for (Entity e : m.getLevel(CrescentPortal.CRESCENT).getAllEntities()) { if (e.getType() == ModEntities.UMBRAL_STALKER) st++; if (e.getType() == ModEntities.CRESCENT_WARDEN) hp = ((LivingEntity) e).getHealth(); } return "hp=" + hp + " stalkers=" + st + " playerHp=" + p(m).getHealth(); }));
		cmd("gamerule minecraft:spawn_mobs true"); in("kill @e[type=!player]"); int y = top(60, 60); in("tp @a 60 %d 60".formatted(y)); cmd("gamemode spectator @a"); c.waitTicks(700);
		log("natural spawns " + s.computeOnServer(m -> { Map<String, Integer> k = new TreeMap<>(); for (Entity e : m.getLevel(CrescentPortal.CRESCENT).getAllEntities()) if (e instanceof Mob) k.merge(e.getType().toString(), 1, Integer::sum); return k; }));
	}
}
