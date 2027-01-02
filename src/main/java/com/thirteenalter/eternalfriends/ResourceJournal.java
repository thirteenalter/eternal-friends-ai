package com.thirteenalter.eternalfriends;

import static java.util.Map.entry;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** Knowledge learned from samples actually held by a player on the server. */
final class ResourceJournal {
    record Profile(@Nullable Block block, @Nullable TagKey<Block> tag, Item tool, boolean highRisk) {
        Component sourceLabel() {
            return block != null ? block.getName() : Component.literal("#" + tag.location());
        }
    }

    private record Lesson(ResourceLocation dimension, @Nullable ResourceLocation biome, long learnedAt) {}

    private static final Map<Item, Profile> PROFILES = Map.ofEntries(
            entry(Items.OAK_LOG, source(BlockTags.OAK_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.SPRUCE_LOG, source(BlockTags.SPRUCE_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.BIRCH_LOG, source(BlockTags.BIRCH_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.JUNGLE_LOG, source(BlockTags.JUNGLE_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.ACACIA_LOG, source(BlockTags.ACACIA_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.DARK_OAK_LOG, source(BlockTags.DARK_OAK_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.MANGROVE_LOG, source(BlockTags.MANGROVE_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.CHERRY_LOG, source(BlockTags.CHERRY_LOGS, Items.WOODEN_AXE, false)),
            entry(Items.CRIMSON_STEM, source(BlockTags.CRIMSON_STEMS, Items.WOODEN_AXE, true)),
            entry(Items.WARPED_STEM, source(BlockTags.WARPED_STEMS, Items.WOODEN_AXE, true)),
            entry(Items.COBBLESTONE, source(Blocks.STONE, Items.WOODEN_PICKAXE, false)),
            entry(Items.STONE, source(Blocks.STONE, Items.WOODEN_PICKAXE, false)),
            entry(Items.COAL, source(BlockTags.COAL_ORES, Items.WOODEN_PICKAXE, false)),
            entry(Items.RAW_COPPER, source(BlockTags.COPPER_ORES, Items.STONE_PICKAXE, false)),
            entry(Items.RAW_IRON, source(BlockTags.IRON_ORES, Items.STONE_PICKAXE, false)),
            entry(Items.RAW_GOLD, source(BlockTags.GOLD_ORES, Items.IRON_PICKAXE, true)),
            entry(Items.REDSTONE, source(BlockTags.REDSTONE_ORES, Items.IRON_PICKAXE, true)),
            entry(Items.LAPIS_LAZULI, source(BlockTags.LAPIS_ORES, Items.STONE_PICKAXE, false)),
            entry(Items.DIAMOND, source(BlockTags.DIAMOND_ORES, Items.IRON_PICKAXE, true)),
            entry(Items.EMERALD, source(BlockTags.EMERALD_ORES, Items.IRON_PICKAXE, true)),
            entry(Items.ANCIENT_DEBRIS, source(Blocks.ANCIENT_DEBRIS, Items.DIAMOND_PICKAXE, true)),
            entry(Items.SAND, source(Blocks.SAND, Items.WOODEN_SHOVEL, false)),
            entry(Items.RED_SAND, source(Blocks.RED_SAND, Items.WOODEN_SHOVEL, false)),
            entry(Items.GRAVEL, source(Blocks.GRAVEL, Items.WOODEN_SHOVEL, false)),
            entry(Items.CLAY_BALL, source(Blocks.CLAY, Items.WOODEN_SHOVEL, false)),
            entry(Items.OBSIDIAN, source(Blocks.OBSIDIAN, Items.DIAMOND_PICKAXE, true)),
            entry(Items.WHEAT, source(Blocks.WHEAT, Items.AIR, false)),
            entry(Items.CARROT, source(Blocks.CARROTS, Items.AIR, false)),
            entry(Items.POTATO, source(Blocks.POTATOES, Items.AIR, false)),
            entry(Items.BEETROOT, source(Blocks.BEETROOTS, Items.AIR, false)),
            entry(Items.SUGAR_CANE, source(Blocks.SUGAR_CANE, Items.AIR, false)),
            entry(Items.BAMBOO, source(Blocks.BAMBOO, Items.WOODEN_AXE, false)),
            entry(Items.MELON_SLICE, source(Blocks.MELON, Items.AIR, false)),
            entry(Items.PUMPKIN, source(Blocks.PUMPKIN, Items.WOODEN_AXE, false)),
            entry(Items.COCOA_BEANS, source(Blocks.COCOA, Items.AIR, false)),
            entry(Items.NETHER_WART, source(Blocks.NETHER_WART, Items.AIR, true))
    );

    private final Map<Item, Lesson> learned = new LinkedHashMap<>();

    private static Profile source(Block block, Item tool, boolean highRisk) {
        return new Profile(block, null, tool, highRisk);
    }

    private static Profile source(TagKey<Block> tag, Item tool, boolean highRisk) {
        return new Profile(null, tag, tool, highRisk);
    }

    static @Nullable Profile profile(Item item) { return PROFILES.get(item); }

    boolean learnHeldSample(ServerPlayer owner) {
        Item item = owner.getMainHandItem().getItem();
        if (owner.isCreative() || owner.isSpectator() || !PROFILES.containsKey(item) || learned.containsKey(item)) {
            return false;
        }
        var level = owner.serverLevel();
        var position = owner.blockPosition();
        ResourceLocation biome = level.hasChunkAt(position)
                ? level.getBiome(position).unwrapKey().map(key -> key.location()).orElse(null) : null;
        learned.put(item, new Lesson(level.dimension().location(), biome, level.getGameTime()));
        return true;
    }

    Component summary() {
        if (learned.isEmpty()) {
            return Component.translatable("message.eternalfriends.journal_empty");
        }
        var items = learned.keySet().stream().sorted(Comparator.comparing(BuiltInRegistries.ITEM::getKey)).toList();
        return Component.translatable("message.eternalfriends.journal", ComponentUtils.formatList(items, Item::getDescription));
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        learned.forEach((item, lesson) -> {
            var entry = new CompoundTag();
            entry.putString("Dimension", lesson.dimension().toString());
            if (lesson.biome() != null) {
                entry.putString("Biome", lesson.biome().toString());
            }
            entry.putLong("LearnedAt", lesson.learnedAt());
            tag.put(BuiltInRegistries.ITEM.getKey(item).toString(), entry);
        });
        return tag;
    }

    void load(CompoundTag tag) {
        learned.clear();
        // Iterate the supported samples to bound journal size even when loading external NBT.
        for (Item item : PROFILES.keySet()) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (!tag.contains(id, Tag.TAG_COMPOUND)) {
                continue;
            }
            CompoundTag entry = tag.getCompound(id);
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (dimension == null || !dimension.toString().equals(entry.getString("Dimension"))
                    || !entry.contains("LearnedAt", Tag.TAG_LONG) || entry.getLong("LearnedAt") < 0) {
                continue;
            }
            String biomeKey = entry.getString("Biome");
            ResourceLocation biome = ResourceLocation.tryParse(biomeKey);
            learned.put(item, new Lesson(dimension, biome != null && biome.toString().equals(biomeKey) ? biome : null,
                    entry.getLong("LearnedAt")));
        }
    }
}
