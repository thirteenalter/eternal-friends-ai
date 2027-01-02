package com.thirteenalter.eternalfriends;

import static java.util.Map.entry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Knowledge learned from samples actually held by a player on the server. */
final class ResourceJournal {
    record Profile(@Nullable Block block, @Nullable TagKey<Block> tag, Item tool, boolean highRisk) {
        Component sourceLabel() {
            return block != null ? block.getName() : Component.literal("#" + tag.location());
        }

        boolean matches(BlockState state) { return block != null ? state.is(block) : state.is(tag); }
    }

    private record Observation(ResourceLocation block, ResourceLocation dimension, @Nullable ResourceLocation biome,
                               BlockPos position, @Nullable BlockPos vantage) {}
    private record ScoutReport(ResourceLocation dimension, BlockPos source, ScoutMission.Result result, long recordedAt) {}
    private record Lesson(ResourceLocation dimension, @Nullable ResourceLocation biome, long learnedAt,
                          List<Observation> observations, List<ScoutReport> reports) {}
    enum SurveyResult { RECORDED, ALREADY_RECORDED, SAMPLE_UNKNOWN, SOURCE_NOT_VISIBLE }

    private static final int OBSERVATION_LIMIT = 8;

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
        ResourceLocation biome = CovenantItem.chunksLoaded(level, position, position, 0)
                ? level.getBiome(position).unwrapKey().map(key -> key.location()).orElse(null) : null;
        learned.put(item, new Lesson(level.dimension().location(), biome, level.getGameTime(), new ArrayList<>(), new ArrayList<>()));
        return true;
    }

    SurveyResult survey(ServerPlayer owner) {
        Item sample = owner.getMainHandItem().getItem();
        Lesson lesson = learned.get(sample);
        if (lesson == null || owner.isCreative() || owner.isSpectator()) {
            return SurveyResult.SAMPLE_UNKNOWN;
        }
        BlockPos position = visibleBlock(owner);
        if (position == null) {
            return SurveyResult.SOURCE_NOT_VISIBLE;
        }
        var level = owner.serverLevel();
        BlockState state = level.getBlockState(position);
        if (!level.getWorldBorder().isWithinBounds(position) || !PROFILES.get(sample).matches(state)) {
            return SurveyResult.SOURCE_NOT_VISIBLE;
        }

        var biome = level.getBiome(position).unwrapKey().map(key -> key.location()).orElse(null);
        var observation = new Observation(BuiltInRegistries.BLOCK.getKey(state.getBlock()), level.dimension().location(),
                biome, position.immutable(), owner.blockPosition().immutable());
        List<Observation> observations = lesson.observations();
        for (int index = 0; index < observations.size(); index++) {
            Observation previous = observations.get(index);
            if (previous.dimension().equals(observation.dimension()) && previous.position().equals(observation.position())
                    && previous.block().equals(observation.block())) {
                if (previous.vantage() == null) {
                    observations.set(index, observation);
                    return SurveyResult.RECORDED;
                }
                return SurveyResult.ALREADY_RECORDED;
            }
        }
        if (observations.size() >= OBSERVATION_LIMIT) {
            observations.removeFirst();
        }
        observations.add(observation);
        return SurveyResult.RECORDED;
    }

    boolean matchesLearnedHeld(ServerPlayer owner, BlockState state) {
        Item sample = owner.getMainHandItem().getItem();
        return learned.containsKey(sample) && PROFILES.get(sample).matches(state);
    }

    static @Nullable BlockPos visibleBlock(ServerPlayer owner) {
        var level = owner.serverLevel();
        double reach = Math.min(6, owner.blockInteractionRange());
        Vec3 eye = owner.getEyePosition(1);
        Vec3 end = eye.add(owner.getViewVector(1).scale(reach));
        if (!rayChunksLoaded(level, eye, end)
                || !(owner.pick(reach, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        return hit.getBlockPos();
    }

    static boolean rayChunksLoaded(ServerLevel level, Vec3 eye, Vec3 end) {
        BlockPos min = BlockPos.containing(Math.min(eye.x, end.x), Math.min(eye.y, end.y), Math.min(eye.z, end.z));
        BlockPos max = BlockPos.containing(Math.max(eye.x, end.x), Math.max(eye.y, end.y), Math.max(eye.z, end.z));
        return CovenantItem.chunksLoaded(level, min, max, 1);
    }

    @Nullable ScoutMission.Target scoutTarget(ServerPlayer owner) {
        Item sample = owner.getMainHandItem().getItem();
        Lesson lesson = learned.get(sample);
        if (lesson == null) {
            return null;
        }
        var dimension = owner.level().dimension();
        for (Observation observation : lesson.observations().reversed()) {
            if (observation.vantage() != null && observation.dimension().equals(dimension.location())) {
                return new ScoutMission.Target(sample, GlobalPos.of(dimension, observation.position()), observation.vantage());
            }
        }
        return null;
    }

    void recordScout(ScoutMission.Target target, ScoutMission.Result result, long recordedAt) {
        Lesson lesson = learned.get(target.sample());
        if (lesson == null) {
            return;
        }
        List<ScoutReport> reports = lesson.reports();
        if (reports.size() >= OBSERVATION_LIMIT) {
            reports.removeFirst();
        }
        reports.add(new ScoutReport(target.source().dimension().location(), target.source().pos(), result, recordedAt));
    }

    Component summary() {
        if (learned.isEmpty()) {
            return Component.translatable("message.eternalfriends.journal_empty");
        }
        var items = learned.keySet().stream().sorted(Comparator.comparing(BuiltInRegistries.ITEM::getKey)).toList();
        return Component.translatable("message.eternalfriends.journal", ComponentUtils.formatList(items, Item::getDescription));
    }

    Component observationSummary(Item sample) {
        Lesson lesson = learned.get(sample);
        if (lesson == null || lesson.observations().isEmpty()) {
            return Component.translatable("message.eternalfriends.journal_no_observations");
        }
        Observation last = lesson.observations().getLast();
        int min = last.position().getY();
        int max = min;
        for (Observation observation : lesson.observations()) {
            if (observation.dimension().equals(last.dimension())) {
                min = Math.min(min, observation.position().getY());
                max = Math.max(max, observation.position().getY());
            }
        }
        Component block = BuiltInRegistries.BLOCK.getOptional(last.block()).map(Block::getName)
                .orElse(Component.literal(last.block().toString()));
        String biome = last.biome() == null ? "?" : last.biome().toString();
        var summary = Component.translatable("message.eternalfriends.journal_observation", block, last.dimension().toString(), biome,
                last.position().getX(), last.position().getY(), last.position().getZ(), min, max);
        if (!lesson.reports().isEmpty()) {
            summary.append(Component.literal(" ")).append(lesson.reports().getLast().result().message());
        }
        return summary;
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
            var observations = new ListTag();
            for (Observation observation : lesson.observations()) {
                var note = new CompoundTag();
                note.putString("Block", observation.block().toString());
                note.putString("Dimension", observation.dimension().toString());
                if (observation.biome() != null) {
                    note.putString("Biome", observation.biome().toString());
                }
                note.putLong("Position", observation.position().asLong());
                if (observation.vantage() != null) {
                    note.putLong("Vantage", observation.vantage().asLong());
                }
                observations.add(note);
            }
            entry.put("Observations", observations);
            var reports = new ListTag();
            for (ScoutReport report : lesson.reports()) {
                var note = new CompoundTag();
                note.putString("Dimension", report.dimension().toString());
                note.putLong("Source", report.source().asLong());
                note.putString("Result", report.result().name());
                note.putLong("RecordedAt", report.recordedAt());
                reports.add(note);
            }
            entry.put("ScoutReports", reports);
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
            ResourceLocation dimension = readLocation(entry, "Dimension");
            if (dimension == null || !entry.contains("LearnedAt", Tag.TAG_LONG) || entry.getLong("LearnedAt") < 0) {
                continue;
            }
            ListTag entries = entry.getList("Observations", Tag.TAG_COMPOUND);
            var observations = new ArrayList<Observation>();
            for (int index = 0; index < Math.min(entries.size(), OBSERVATION_LIMIT); index++) {
                CompoundTag note = entries.getCompound(index);
                ResourceLocation block = readLocation(note, "Block");
                ResourceLocation world = readLocation(note, "Dimension");
                if (block != null && world != null && note.contains("Position", Tag.TAG_LONG)) {
                    BlockPos vantage = note.contains("Vantage", Tag.TAG_LONG) ? BlockPos.of(note.getLong("Vantage")) : null;
                    observations.add(new Observation(block, world, readLocation(note, "Biome"), BlockPos.of(note.getLong("Position")), vantage));
                }
            }
            learned.put(item, new Lesson(dimension, readLocation(entry, "Biome"), entry.getLong("LearnedAt"), observations, readReports(entry)));
        }
    }

    private static List<ScoutReport> readReports(CompoundTag entry) {
        ListTag entries = entry.getList("ScoutReports", Tag.TAG_COMPOUND);
        var reports = new ArrayList<ScoutReport>();
        for (int index = 0; index < Math.min(entries.size(), OBSERVATION_LIMIT); index++) {
            CompoundTag note = entries.getCompound(index);
            ResourceLocation world = readLocation(note, "Dimension");
            if (world == null || !note.contains("Source", Tag.TAG_LONG) || !note.contains("RecordedAt", Tag.TAG_LONG)) {
                continue;
            }
            for (ScoutMission.Result result : ScoutMission.Result.values()) {
                if (result.name().equals(note.getString("Result"))) {
                    reports.add(new ScoutReport(world, BlockPos.of(note.getLong("Source")), result, note.getLong("RecordedAt")));
                    break;
                }
            }
        }
        return reports;
    }

    private static @Nullable ResourceLocation readLocation(CompoundTag tag, String key) {
        String raw = tag.getString(key);
        ResourceLocation location = ResourceLocation.tryParse(raw);
        return location != null && location.toString().equals(raw) ? location : null;
    }
}
