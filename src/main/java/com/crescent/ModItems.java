package com.crescent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorType;

public final class ModItems {
	public static final Map<String, Item> ALL = new LinkedHashMap<>();
	public static final Map<ArmorSet, Map<ArmorType, Item>> ARMOR = new EnumMap<>(ArmorSet.class);

	static {
		for (String name : List.of("raw_crystalline", "crystalline_ingot", "raw_celestite", "celestite_ingot", "raw_eclipse", "eclipse_ingot",
				"raw_axolotl", "axolotl_ingot", "starforged_ingot", "axolotl_upgrade_smithing_template", "starforged_upgrade_smithing_template",
				"crescent_shard", "crescent_dust", "shimmering_fleece", "shadow_pelt", "phase_silk")) reg(name, Item::new, new Item.Properties());
		reg("eclipse_core", Item::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
		reg("moonwater_bucket", p -> new BucketItem(Moonwater.FLUID, p), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
	}

	public static final Item CRESCENT_SHARD = ALL.get("crescent_shard"), SHIMMERING_FLEECE = ALL.get("shimmering_fleece");
	public static final Item CRESCENT_GUIDE = reg("crescent_guide", GuideItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
			.component(DataComponents.LORE, lore("Right-click to read")));
	public static final Item ECLIPSE_SIGIL = reg("eclipse_sigil", SigilItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()
			.component(DataComponents.LORE, lore("Use on open ground in the Crescent Dimension to call its ruler")));
	public static final Item SOVEREIGN_HEART = reg("sovereign_heart", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
			.component(DataComponents.LORE, lore("Right-click: one minute of Strength, Resistance and Regeneration")));

	// name, total damage, attack speed, durability, repair material, what it does
	public static final Item TIDAL_FANG_SWORD = weapon("tidal_fang_sword", 14, 1.6f, 2800, "axolotl", "Every 3rd hit: tidal wave and healing");
	public static final Item LEVIATHANS_GILL_TRIDENT = weapon("leviathans_gill_trident", 13, 1.4f, 2500, "axolotl", "Right-click: riptide dash that drags mobs in");
	public static final Item CRESCENT_SCYTHE = weapon("crescent_scythe", 11, 1.2f, 2200, "crystalline", "Hits reap everything nearby and pull it closer");
	public static final Item ECLIPSE_GLAIVE = weapon("eclipse_glaive", 12, 1.6f, 2200, "eclipse", "Right-click: shadow dash");
	public static final Item STARFALL_WARHAMMER = weapon("starfall_warhammer", 16, 0.8f, 3000, "crystalline", "Hits send out a shockwave");
	public static final Item RIFT_SILK_DAGGERS = weapon("rift_silk_daggers", 9, 2.6f, 1800, "crystalline", "Hits poison. Right-click: blink behind your target");
	public static final Item VOID_SIPHON_STAFF = weapon("void_siphon_staff", 6, 1.6f, 1500, "crystalline", "Right-click: drain life from everything nearby");
	public static final Item COMET_SPEAR = weapon("comet_spear", 12, 1.4f, 2000, "celestite", "Right-click: become a comet");
	public static final Item ECLIPSE_KATANA = weapon("eclipse_katana", 13, 2.0f, 2300, "eclipse", "Right-click: Blackout Slash through every enemy ahead");
	public static final Item MOONBREAKER_AXE = weapon("moonbreaker_axe", 17, 0.9f, 2600, "celestite", "Right-click: hurl a crescent wave");
	public static final Item STARCALLER_STAFF = weapon("starcaller_staff", 7, 1.6f, 1600, "celestite", "Right-click: call down a meteor shower");
	public static final Item AURORA_BLADE = weapon("aurora_blade", 16, 1.7f, 4000, "starforged", "Right-click: aurora beam. Hits grant a random blessing");
	public static final Item GRAVITY_MAUL = weapon("gravity_maul", 19, 0.7f, 3200, "eclipse", "Right-click: open a black hole that collapses");
	public static final Item TWILIGHT_CHAKRAM = weapon("twilight_chakram", 10, 2.0f, 1900, "crystalline", "Throw: ricochets off blocks. Distance and bounces add damage. Sneak: Twilight Storm, or jump to your disc");
	public static final Item BUBBLE_STREAM_BOW = bow("bubble_stream_bow", "axolotl", "Arrows trap targets in rising bubbles");
	public static final Item LUNAR_PHASE_BOW = bow("lunar_phase_bow", "crystalline", "Arrows home in and hit harder near a full moon");

	private static final Map<ArmorSet, String> SET_BONUS = Map.of(
			ArmorSet.MOONWEAVE, "Full set: vanish while sneaking, regenerate in moonlight",
			ArmorSet.CELESTITE, "Full set: sneak to leap into the sky, glide down safely",
			ArmorSet.ECLIPSE, "Full set: Strength II and a burning corona",
			ArmorSet.AXOLOTL, "Full set: +20 hearts and Resistance III",
			ArmorSet.STARFORGED, "Full set: flight, +20 hearts, and a rebirth before death");

	static {
		for (ArmorSet set : ArmorSet.values()) {
			Map<ArmorType, Item> pieces = new EnumMap<>(ArmorType.class);
			for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
				Item.Properties props = new Item.Properties().humanoidArmor(set.material, type).durability(type.getDurability(set.durability))
						.component(DataComponents.LORE, lore(SET_BONUS.get(set)));
				if (set == ArmorSet.STARFORGED) props.rarity(Rarity.EPIC).fireResistant();
				else if (set != ArmorSet.MOONWEAVE) props.rarity(Rarity.RARE).fireResistant();
				pieces.put(type, reg(set.id + "_" + type.getName(), Item::new, props));
			}
			ARMOR.put(set, pieces);
		}
		ModEntities.ALL.forEach((name, type) -> reg(name + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG)));
	}

	private ModItems() {}

	private static ItemLore lore(String text) {
		return new ItemLore(List.of(Component.literal(text).withStyle(style -> style.withColor(ChatFormatting.AQUA).withItalic(false))));
	}

	private static TagKey<Item> repair(String id) { return TagKey.create(Registries.ITEM, CrescentMod.id("repairs_" + id)); }

	private static Item weapon(String name, float damage, float speed, int durability, String repair, String power) {
		ToolMaterial material = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, durability, 9, damage - 4, 20, repair(repair));
		return reg(name, Item::new, new Item.Properties().sword(material, 3, speed - 4).fireResistant().rarity(Rarity.RARE)
				.component(DataComponents.LORE, lore(power)));
	}

	private static Item bow(String name, String repair, String power) {
		return reg(name, BowItem::new, new Item.Properties().durability(1800).enchantable(18).repairable(repair(repair)).fireResistant()
				.rarity(Rarity.RARE).component(DataComponents.LORE, lore(power)));
	}

	private static Item reg(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CrescentMod.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
		ALL.put(name, item);
		return item;
	}

	public static void initialize() {
		CreativeModeTab tab = FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.crescent"))
				.icon(() -> new ItemStack(ALL.get("starforged_helmet")))
				.displayItems((parameters, output) -> {
					List<Item> items = new ArrayList<>(ALL.values());
					ModBlocks.ALL.forEach((name, block) -> { if (block != ModBlocks.CRESCENT_PORTAL) items.add(block.asItem()); });
					items.forEach(output::accept);
				}).build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CrescentMod.id("crescent"), tab);
	}
}
