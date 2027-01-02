package com.thirteenalter.eternalfriends;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A bounded, read-only expedition to inspect an observed source and return. */
final class ScoutMission {
    record Target(Item sample, GlobalPos source, BlockPos vantage) {}

    enum Result {
        LOCATED("message.eternalfriends.scout_located"),
        MISSING("message.eternalfriends.scout_missing"),
        TIMED_OUT("message.eternalfriends.scout_timed_out"),
        CANCELED("message.eternalfriends.scout_canceled");

        private final String translation;
        Result(String translation) { this.translation = translation; }

        Component message() {
            return Component.translatable(translation);
        }
    }

    private static final int ACTIVE_TICK_LIMIT = 600;
    private static final int ROUTE_INTERVAL = 20;
    private final Target target;
    private final BlockPos rendezvous;
    private int remaining;
    private int routeCooldown;
    private @Nullable Result observation;

    private ScoutMission(Target target, BlockPos rendezvous, int remaining) {
        this.target = target;
        this.rendezvous = rendezvous;
        this.remaining = remaining;
    }

    static @Nullable ScoutMission start(Companion companion, ServerPlayer owner, Target target) {
        ServerLevel level = owner.serverLevel();
        BlockPos source = target.source().pos();
        if (!target.source().dimension().equals(level.dimension())
                || !ExpeditionProtection.canScoutAt(level, companion, source)) {
            return null;
        }
        BlockPos approach = findApproach(companion, level, target);
        if (approach == null) {
            return null;
        }
        BlockPos rendezvous = CovenantItem.safeNear(level, owner, companion);
        if (rendezvous == null && CovenantItem.canLand(level, companion, companion.blockPosition())) {
            rendezvous = companion.blockPosition().immutable();
        }
        return rendezvous == null ? null
                : new ScoutMission(new Target(target.sample(), target.source(), approach), rendezvous, ACTIVE_TICK_LIMIT);
    }

    private static @Nullable BlockPos findApproach(Companion companion, ServerLevel level, Target target) {
        BlockPos preferred = target.vantage();
        if (isApproach(companion, level, target.source().pos(), preferred)) {
            return preferred;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighboring = preferred.relative(direction);
            if (isApproach(companion, level, target.source().pos(), neighboring)) {
                return neighboring;
            }
        }
        return null;
    }

    private static boolean isApproach(Companion companion, ServerLevel level, BlockPos source, BlockPos candidate) {
        Vec3 feet = Vec3.atBottomCenterOf(candidate);
        return ExpeditionProtection.canScoutAt(level, companion, candidate) && companion.distanceToSqr(feet) <= 24 * 24
                && CovenantItem.canLand(level, companion, candidate)
                && canSeeBlock(companion, level, feet.add(0, companion.getEyeHeight(), 0), source);
    }

    Target target() { return target; }

    Component status() {
        return Component.translatable(observation == null ? "message.eternalfriends.scout_approach"
                : "message.eternalfriends.scout_return", target.sample().getDescription());
    }

    boolean routeLoaded(Companion companion, ServerLevel level) {
        BlockPos waypoint = observation == null ? target.vantage() : rendezvous;
        return CovenantItem.chunksLoaded(level, target.source().pos(), target.source().pos(), 1)
                && ResourceJournal.rayChunksLoaded(level, companion.position(), Vec3.atBottomCenterOf(waypoint));
    }

    @Nullable Result tick(Companion companion, ServerLevel level) {
        if (--remaining <= 0) {
            return Result.TIMED_OUT;
        }
        if (!target.source().dimension().equals(level.dimension())
                || !ExpeditionProtection.canScoutAt(level, companion, target.source().pos())
                || !ExpeditionProtection.canScoutAt(level, companion, target.vantage())) {
            return Result.CANCELED;
        }
        BlockPos waypoint = observation == null ? target.vantage() : rendezvous;
        Vec3 destination = Vec3.atBottomCenterOf(waypoint);
        if (companion.distanceToSqr(destination) <= 1) {
            if (observation != null) {
                return observation;
            }
            observation = canSeeSource(companion, level) ? Result.LOCATED : Result.MISSING;
            companion.getNavigation().stop();
            routeCooldown = 0;
            return null;
        }
        if (routeCooldown-- <= 0) {
            routeCooldown = ROUTE_INTERVAL;
            if (CovenantItem.canLand(level, companion, waypoint)) {
                companion.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.05);
            } else {
                companion.getNavigation().stop();
            }
        }
        return null;
    }

    private boolean canSeeSource(Companion companion, ServerLevel level) {
        BlockPos source = target.source().pos();
        return canSeeBlock(companion, level, companion.getEyePosition(), source)
                && ResourceJournal.profile(target.sample()).matches(level.getBlockState(source));
    }

    private static boolean canSeeBlock(Companion companion, ServerLevel level, Vec3 eye, BlockPos source) {
        Vec3 center = Vec3.atCenterOf(source);
        if (eye.distanceToSqr(center) > 36 || !ResourceJournal.rayChunksLoaded(level, eye, center)) {
            return false;
        }
        var hit = level.clip(new ClipContext(eye, center, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, companion));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(source);
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("Sample", BuiltInRegistries.ITEM.getKey(target.sample()).toString());
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, target.source()).result().ifPresent(value -> tag.put("Source", value));
        tag.putLong("Vantage", target.vantage().asLong());
        tag.putLong("Rendezvous", rendezvous.asLong());
        tag.putInt("Remaining", remaining);
        if (observation != null) {
            tag.putString("Observation", observation.name());
        }
        return tag;
    }

    static @Nullable ScoutMission load(CompoundTag tag) {
        var resource = ResourceLocation.tryParse(tag.getString("Sample"));
        Item item = BuiltInRegistries.ITEM.getOptional(resource).orElse(null);
        if (item == null || ResourceJournal.profile(item) == null || !tag.contains("Source")
                || !tag.contains("Vantage", Tag.TAG_LONG) || !tag.contains("Rendezvous", Tag.TAG_LONG)) {
            return null;
        }
        int remaining = tag.getInt("Remaining");
        GlobalPos source = GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Source")).result().orElse(null);
        if (source == null || remaining <= 0 || remaining > ACTIVE_TICK_LIMIT) {
            return null;
        }
        var target = new Target(item, source, BlockPos.of(tag.getLong("Vantage")));
        var mission = new ScoutMission(target, BlockPos.of(tag.getLong("Rendezvous")), remaining);
        if (tag.contains("Observation")) {
            mission.observation = switch (tag.getString("Observation")) {
                case "LOCATED" -> Result.LOCATED;
                case "MISSING" -> Result.MISSING;
                default -> null;
            };
            if (mission.observation == null) {
                return null;
            }
        }
        return mission;
    }
}
