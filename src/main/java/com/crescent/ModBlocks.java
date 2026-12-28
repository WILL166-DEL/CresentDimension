package com.crescent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
	public static final Map<String, Block> ALL = new LinkedHashMap<>();

	public static final Block CRYSTALLINE_BLOCK = metal("crystalline_block", 4);
	public static final Block CELESTITE_BLOCK = metal("celestite_block", 6);
	public static final Block ECLIPSE_BLOCK = metal("eclipse_block", 5);
	public static final Block STARFORGED_BLOCK = metal("starforged_block", 9);
	public static final Block CRYSTALLINE_ORE = ore("crystalline_ore", 3, 4);
	public static final Block AXOLOTL_GEODE_ORE = ore("axolotl_geode_ore", 9, 6);
	public static final Block CELESTITE_ORE = ore("celestite_ore", 4, 7);
	public static final Block ECLIPSE_ORE = ore("eclipse_ore", 7, 6);
	public static final Block PALE_REGOLITH = reg("pale_regolith", Block::new, p().strength(0.8f, 1).sound(BlockSoundSets.SAND));
	public static final Block MOONLIT_TURF = reg("moonlit_turf", Block::new, p().strength(0.7f, 1).sound(BlockSoundSets.GRASS));
	public static final Block UMBRAL_SLATE = reg("umbral_slate", Block::new, p().strength(2, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE));
	public static final Block UMBRAL_BRICKS = reg("umbral_bricks", Block::new, p().strength(2, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE_BRICKS));
	public static final Block LUNAR_LOG = reg("lunar_log", RotatedPillarBlock::new, p().strength(2).sound(BlockSoundSets.CHERRY_WOOD));
	public static final Block LUNAR_PLANKS = reg("lunar_planks", Block::new, p().strength(2, 3).sound(BlockSoundSets.CHERRY_WOOD));
	public static final Block LUNAR_LEAVES = reg("lunar_leaves", Block::new, p().strength(0.2f).noOcclusion().lightLevel(s -> 7).sound(BlockSoundSets.CHERRY_LEAVES));
	public static final Block MOON_LANTERN = reg("moon_lantern", b -> new DecorBlock(b, 4, 13), p().strength(1.5f).noOcclusion().lightLevel(s -> 15).sound(BlockSoundSets.LANTERN));
	public static final Block LUNAR_CRYSTAL = reg("lunar_crystal", b -> new DecorBlock(b, 3, 12), p().strength(1).noOcclusion().lightLevel(s -> 11).sound(BlockSoundSets.AMETHYST_CLUSTER));
	public static final Block MOONPETAL = plant("moonpetal", 6);
	public static final Block STARBLOOM = plant("starbloom", 9);
	public static final Block CRESCENT_GRASS = plant("crescent_grass", 0);
	public static final Block CRESCENT_PORTAL = reg("crescent_portal", PortalBlock::new,
			p().strength(-1, 3600000).noCollision().noOcclusion().lightLevel(s -> 13).noLootTable().sound(BlockSoundSets.GLASS));

	private ModBlocks() {}

	private static BlockBehaviour.Properties p() { return BlockBehaviour.Properties.of(); }

	private static Block metal(String name, int light) {
		return reg(name, Block::new, p().strength(5, 30).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> light).sound(BlockSoundSets.AMETHYST_BLOCK));
	}

	private static Block ore(String name, float hardness, int light) {
		return reg(name, Block::new, p().strength(hardness, 6).requiresCorrectToolForDrops().lightLevel(s -> light).sound(BlockSoundSets.AMETHYST_BLOCK));
	}

	private static Block plant(String name, int light) {
		return reg(name, b -> new DecorBlock(b, 3, 10), p().instabreak().noCollision().noOcclusion().lightLevel(s -> light).sound(BlockSoundSets.GRASS));
	}

	private static Block reg(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CrescentMod.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, CrescentMod.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		ALL.put(name, block);
		return block;
	}

	public static void initialize() {}
}
