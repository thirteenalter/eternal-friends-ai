package com.thirteenalter.eternalfriends;

import com.thirteenalter.eternalfriends.core.Progression;
import com.thirteenalter.eternalfriends.core.Recovery;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Server-owned entity. Missing chunks are never loaded or replaced speculatively. */
public final class Companion extends PathfinderMob implements software.bernie.geckolib.animatable.GeoEntity {
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache animationCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);
    @Override public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache(){return animationCache;}
    @Override public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this,"movement",5,state -> state.setAndContinue(software.bernie.geckolib.animation.RawAnimation.begin().thenLoop(downed()?"animation.royal.downed":state.isMoving()?"animation.royal.walk":"animation.royal.idle"))));
    }

    private static final EntityDataAccessor<Integer> SKIN=SynchedEntityData.defineId(Companion.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOWN=SynchedEntityData.defineId(Companion.class,EntityDataSerializers.BOOLEAN);
    private static final double OWNER_COMBAT_DISTANCE_SQUARED = 400;
    private UUID owner;
    private Progression progress=new Progression(1,0);
    private Recovery recovery=new Recovery(0,900,0);
    private final ResourceJournal resourceJournal = new ResourceJournal();
    private boolean stay;
    private @Nullable GlobalPos home;
    private @Nullable GlobalPos worksite;
    private @Nullable ScoutMission scout;
    private int pulseCooldown, combatCooldown, distress;
    private float pendingLoss;
    private ServerPlayer pulseRecipient;
    private Monster meleeTarget;
    private boolean meleeKillConfirmed;
    public Companion(EntityType<? extends PathfinderMob> type,Level level){super(type,level);setPersistenceRequired();}
    public static AttributeSupplier.Builder attributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,40).add(Attributes.ATTACK_DAMAGE,6).add(Attributes.MOVEMENT_SPEED,.29).add(Attributes.FOLLOW_RANGE,24);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(SKIN,0);builder.define(DOWN,false);}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true) {
            @Override public boolean canUse() { return !stay && super.canUse(); }
            @Override public boolean canContinueToUse() { return !stay && super.canContinueToUse(); }
        });
        goalSelector.addGoal(2,new ScoutGoal());
        goalSelector.addGoal(3,new FollowOwner());
        goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
    }
    public UUID ownerId(){return owner;}
    public int skin(){return entityData.get(SKIN);}
    public boolean downed(){return entityData.get(DOWN);}
    int progressionLevel() { return progress.level(); }
    ResourceJournal resourceJournal() { return resourceJournal; }
    @Nullable GlobalPos home() { return home; }
    @Nullable GlobalPos worksite() { return worksite; }
    int recoveryTicks() { return recovery.remaining(); }
    long recoveryCycle() { return recovery.cycle(); }
    int soulDistress() { return downed() ? 0 : distress; }

    boolean isRecoveryPaused(ServerPlayer player) {
        return downed() && (player == null || !player.isAlive() || player.level() != level() || getY() <= voidRescueHeight()
                || (recovery.remaining() == 1 && level() instanceof ServerLevel level && !canWakeHere(level)));
    }

    public void setStay(boolean value){stay=value;if(value)getNavigation().stop();}

    boolean setHome(ServerPlayer player) {
        if (!canInteract(player) || player.isSpectator() || downed() || player.distanceToSqr(this) > 36) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        BlockPos spot = CovenantItem.safeNear(level, player, this);
        if (spot == null) {
            return false;
        }
        home = GlobalPos.of(level.dimension(), spot.immutable());
        return true;
    }

    boolean recallHome(ServerPlayer player) {
        if (!canInteract(player) || player.isSpectator() || home == null || !home.dimension().equals(level().dimension())
                || !CovenantItem.canLand(player.serverLevel(), this, home.pos())) {
            return false;
        }
        cancelScout(player);
        moveToLanding(home.pos(), getYRot());
        setStay(true);
        return true;
    }

    boolean setWorksite(ServerPlayer player) {
        if (!ExpeditionProtection.canSetWorksite(player, this)) {
            return false;
        }
        worksite = GlobalPos.of(player.level().dimension(), player.blockPosition().immutable());
        return true;
    }

    boolean startScout(ServerPlayer player) {
        if (scout != null || !canInteract(player) || player.isSpectator() || downed() || player.distanceToSqr(this) > 36) {
            return false;
        }
        ScoutMission.Target target = resourceJournal.scoutTarget(player);
        if (target == null) {
            return false;
        }
        scout = ScoutMission.start(this, player, target);
        if (scout == null) {
            return false;
        }
        setStay(false);
        return true;
    }

    boolean hasScout() { return scout != null; }

    Component scoutStatus() {
        if (scout == null) {
            return Component.translatable("message.eternalfriends.scout_idle");
        }
        return downed() || stay || level() instanceof ServerLevel level && !scout.routeLoaded(this, level)
                ? Component.translatable("message.eternalfriends.scout_paused") : scout.status();
    }

    boolean cancelScout(ServerPlayer player) {
        if (scout == null || !canInteract(player) || player.isSpectator()) {
            return false;
        }
        finishScout(ScoutMission.Result.CANCELED);
        return true;
    }

    private void finishScout(ScoutMission.Result result) {
        ScoutMission completed = scout;
        scout = null;
        getNavigation().stop();
        if (completed != null) {
            resourceJournal.recordScout(completed.target(), result, level().getGameTime());
        }
        ServerPlayer owner = ownerPlayer();
        if (owner != null) {
            owner.sendSystemMessage(result.message());
        }
    }

    void moveToLanding(BlockPos pos, float yaw) {
        getNavigation().stop();
        setTarget(null);
        moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, yaw, 0);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
    }
    public void initialize(ServerPlayer p,boolean female){
        owner=p.getUUID();int skin=p.getRandom().nextInt(6)+(female?6:0);entityData.set(SKIN,skin);
        String[] names={"Aurel","Caelum","Riven","Eiran","Sylvan","Noctis","Aurielle","Selene","Ruby","Eira","Sylva","Nyx"};
        setCustomName(Component.literal(names[skin]));setCustomNameVisible(true);setHealth(getMaxHealth());
    }
    private ServerPlayer ownerPlayer(){return owner!=null&&level() instanceof ServerLevel sl?sl.getServer().getPlayerList().getPlayer(owner):null;}
    private boolean authorized(){
        return owner != null && level() instanceof ServerLevel sl
                && CovenantData.get(sl.getServer()).loaded(sl.getServer(), owner) == this;
    }

    boolean canInteract(ServerPlayer player) {
        return player.isAlive() && player.level() == level() && player.getUUID().equals(owner) && authorized();
    }
    @Override public boolean removeWhenFarAway(double distance){return false;}

    @Override
    public void remove(RemovalReason reason) {
        // Keep the canonical entity in its level when an ordinary discard would strand the bond.
        // Chunk unloads still follow Minecraft's save and unload path.
        if (reason.shouldDestroy() && !isRemoved() && authorized()) {
            return;
        }
        super.remove(reason);
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public Entity changeDimension(DimensionTransition transition) {
        // Vanilla removes the source before the destination accepts the copy.
        return transition.newLevel() == level() ? super.changeDimension(transition) : null;
    }

    @Override
    public boolean teleportTo(ServerLevel destination, double x, double y, double z,
                              Set<RelativeMovement> relativeMovement, float yaw, float pitch) {
        return destination == level() && super.teleportTo(destination, x, y, z, relativeMovement, yaw, pitch);
    }

    @Override
    public boolean isControlledByLocalInstance() {
        // Vanilla Mob ties unmounted physics to effective AI. Keep gravity and block collision
        // on the server so a companion with paused goals can still land.
        if (!level().isClientSide && getControllingPassenger() == null) {
            return true;
        }
        return super.isControlledByLocalInstance();
    }

    @Override public boolean canAttack(LivingEntity target){
        ServerPlayer p=ownerPlayer();
        return target instanceof Monster && !(target instanceof OwnableEntity pet && pet.getOwnerUUID() != null)
                && target.level()==level() && !downed() && getY() > voidRescueHeight() && authorized()
                && p!=null && p.isAlive() && p.level()==level() && distanceToSqr(p) <= OWNER_COMBAT_DISTANCE_SQUARED
                && (!stay || isWithinMeleeAttackRange(target)) && Settings.COMBAT.get() && super.canAttack(target);
    }

    private double voidRescueHeight() {
        return level().getMinBuildHeight() - 8.0;
    }

    private static boolean isFriendlyAttacker(Entity entity) {
        return entity instanceof Player || entity instanceof Companion;
    }

    @Override public boolean hurt(DamageSource source,float amount){
        if(level().isClientSide)return super.hurt(source,amount);
        if(downed()||!authorized()||!Float.isFinite(amount)||amount<=0)return false;
        Entity direct = source.getDirectEntity();
        if (isFriendlyAttacker(source.getEntity()) || isFriendlyAttacker(direct)
                || direct instanceof Projectile projectile && isFriendlyAttacker(projectile.getOwner())) {
            return false;
        }
        float before=getHealth();boolean hit=super.hurt(source,amount*(float)(1-Progression.reduction(progress.level())));
        if(!downed()&&hit&&getHealth()<before){
            ServerPlayer recipient = ownerPlayer();
            if (recipient != null && recipient.isAlive()) {
                if (pulseRecipient != recipient) {
                    pendingLoss = 0;
                    pulseRecipient = recipient;
                }
                pendingLoss = Math.min(getMaxHealth(), pendingLoss + before - getHealth());
            }
            if(source.getEntity() instanceof Monster m && canAttack(m))setTarget(m);
        }
        return hit;
    }
    @Override public void die(DamageSource source){
        if(level().isClientSide || isRemoved())return;
        if (!authorized() || !recovery.collapse(Settings.RECOVERY.get())) {
            // An orphan or ambiguous bond must not drop equipment or enter vanilla death.
            setHealth(Math.max(1, getHealth()));
            return;
        }
        entityData.set(DOWN,true);setHealth(1);setNoAi(true);setTarget(null);getNavigation().stop();setDeltaMovement(Vec3.ZERO);clearPendingLoss();distress=0;
        ServerPlayer p=ownerPlayer();if(p!=null){
            int ticks=Settings.DARKNESS.get();var existing=p.getEffect(MobEffects.DARKNESS);
            if(ticks>0&&(existing==null||(existing.getAmplifier()==0&&existing.getDuration()<ticks)))p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,ticks,0));
            notifyOwner(p, Resonance.COLLAPSE, 1, "message.eternalfriends.collapse");
        }
    }

    @Override
    protected void tickDeath() {
        if (level().isClientSide) {
            super.tickDeath();
        } else {
            // Some integrations set health directly and skip hurt() and die().
            die(damageSources().generic());
        }
    }

    private void notifyOwner(ServerPlayer owner, int kind, float intensity, String message) {
        if (!Resonance.send(this, owner, kind, intensity)) {
            owner.sendSystemMessage(Component.translatable(message));
        }
    }
    @Override public void tick(){
        // Clear stale combat targets before vanilla AI gets a chance to act.
        if(level() instanceof ServerLevel){
            ServerPlayer activeOwner=ownerPlayer();
            boolean active=authorized() && activeOwner!=null && activeOwner.isAlive()
                    && activeOwner.level()==level() && getY() > voidRescueHeight();
            setNoAi(downed() || !active);
            if(!active || downed() || (getTarget()!=null && !canAttack(getTarget()))){
                setTarget(null);getNavigation().stop();
            }
        }
        super.tick();if(!(level() instanceof ServerLevel sl)||!authorized())return;
        ServerPlayer p=ownerPlayer();
        double rescueHeight = voidRescueHeight();
        if (getY() <= rescueHeight) {
            BlockPos landing = p != null && p.level() == sl ? CovenantItem.safeNear(sl, p, this) : null;
            if (landing == null) {
                // Keep the existing entity within reach of a later rescue and pause recovery here.
                setNoAi(true);
                getNavigation().stop();
                setTarget(null);
                setPos(getX(), rescueHeight, getZ());
                setDeltaMovement(Vec3.ZERO);
                fallDistance = 0;
                clearPendingLoss();
                return;
            }
            if (scout != null) {
                finishScout(ScoutMission.Result.CANCELED);
            }
            moveToLanding(landing, getYRot());
        }
        if(downed()){
            setTarget(null);getNavigation().stop();setNoAi(true);setDeltaMovement(0,getDeltaMovement().y,0);
            if (isRecoveryPaused(p)) {
                return;
            }
            boolean complete=recovery.tick(true);setHealth(Math.max(1,getMaxHealth()*recovery.fraction()));
            if(complete){entityData.set(DOWN,false);setNoAi(false);setHealth(getMaxHealth());notifyOwner(p,Resonance.RECOVERED,.7f,"message.eternalfriends.recovered");}
            return;
        }
        if(pulseCooldown>0)pulseCooldown--;if(combatCooldown>0)combatCooldown--;
        flushDamagePulse(p);
        if (tickCount % 20 == 0) {
            updateDistress();
        }
        if(p==null||!p.isAlive()||p.level()!=sl){setTarget(null);getNavigation().stop();return;}
        if (stay && tickCount % 20 == 0 && getTarget() != null && doHurtTarget(getTarget())) {
            swing(InteractionHand.MAIN_HAND);
        }
        if(tickCount%20==0){
            if(getHealth()<getMaxHealth()&&getTarget()==null)heal(1);
            if(p.level()==sl&&distanceToSqr(p)<=144&&Settings.AURA.get()){
                if(progress.level()>=10)p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,45,0,true,false));
                if(progress.level()>=20)p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,45,0,true,false));
                if(progress.level()>=30)p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,45,0,true,false));
                if(progress.level()>=40)p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED,45,0,true,false));
                if(progress.level()>=50)p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,45,0,true,false));
            }
            if(!Settings.COMBAT.get()||distanceToSqr(p)>OWNER_COMBAT_DISTANCE_SQUARED)setTarget(null);
            else if(p.getLastHurtByMob() instanceof Monster m && p.tickCount-p.getLastHurtByMobTimestamp()<100 && m.isAlive() && distanceToSqr(m)<144 && canAttack(m) && tickCount%40==0)setTarget(m);
        }
    }

    private void updateDistress() {
        float fraction = getHealth() / getMaxHealth();
        int next = Recovery.distress(fraction);
        float recoveryThreshold = switch (distress) { case 3 -> .13f; case 2 -> .28f; default -> .53f; };
        if (next > distress || (next < distress && fraction >= recoveryThreshold)) {
            distress = next;
        }
    }

    private void flushDamagePulse(ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner != pulseRecipient) {
            clearPendingLoss();
        } else if (pendingLoss > 0 && pulseCooldown == 0) {
            Resonance.send(this, owner, Resonance.DAMAGE, Recovery.pulse(pendingLoss, getMaxHealth()));
            clearPendingLoss();
            pulseCooldown = 12;
        }
    }

    private void clearPendingLoss() {
        pendingLoss = 0;
        pulseRecipient = null;
    }

    private boolean canWakeHere(ServerLevel level) {
        if (!onGround() || isOnFire() || isInWater() || isInLava()) {
            return false;
        }
        var bounds = getBoundingBox();
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos max = BlockPos.containing(Math.nextDown(bounds.maxX), Math.nextDown(bounds.maxY), Math.nextDown(bounds.maxZ));
        if (level.isOutsideBuildHeight(min.below()) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(bounds)
                || !CovenantItem.chunksLoaded(level, min, max, 1) || isInWall()) {
            return false;
        }
        var path = new PathfindingContext(level, this);
        for (BlockPos foot : BlockPos.betweenClosed(min, max.atY(min.getY()))) {
            if (dangerousForWake(path.getPathTypeFromState(foot.getX(), foot.getY() - 1, foot.getZ()))
                    || dangerousForWake(WalkNodeEvaluator.getPathTypeStatic(path, foot.mutable()))
                    || dangerousForWake(WalkNodeEvaluator.checkNeighbourBlocks(
                            path, foot.getX(), foot.getY(), foot.getZ(), PathType.WALKABLE))) {
                return false;
            }
        }
        return true;
    }

    private static boolean dangerousForWake(PathType type) {
        return switch (type) {
            case LAVA, WATER, WATER_BORDER, DAMAGE_FIRE, DANGER_FIRE, DAMAGE_OTHER, DANGER_OTHER,
                    DAMAGE_CAUTIOUS, POWDER_SNOW, DANGER_POWDER_SNOW -> true;
            default -> false;
        };
    }
    @Override
    public boolean doHurtTarget(Entity target) {
        if (meleeTarget != null || !(target instanceof Monster mob) || !mob.isAlive() || !canAttack(mob)
                || !isWithinMeleeAttackRange(mob) || !hasLineOfSight(mob)) {
            return false;
        }
        meleeTarget = mob;
        boolean hit;
        boolean killed;
        try {
            hit = super.doHurtTarget(target);
            killed = meleeKillConfirmed;
        } finally {
            meleeTarget = null;
            meleeKillConfirmed = false;
        }
        if (hit && killed && combatCooldown == 0) {
            combatCooldown = 100;
            if (progress.award(15) > 0) {
                applyStats();
                ServerPlayer player = ownerPlayer();
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.eternalfriends.level", progress.level()));
                    if (Settings.SOUL_AUDIO.get()) {
                        player.playNotifySound(EternalFriends.LEVEL.get(), SoundSource.PLAYERS, .65f, 1);
                    }
                }
            }
        }
        return hit;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        boolean allowLoot = super.killedEntity(level, victim);
        // Vanilla calls this after NeoForge has had a chance to cancel the death.
        if (allowLoot && victim == meleeTarget) {
            meleeKillConfirmed = true;
        }
        return allowLoot;
    }
    private void applyStats(){getAttribute(Attributes.MAX_HEALTH).setBaseValue(Progression.health(progress.level()));getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Progression.attack(progress.level()));}
    public void status(ServerPlayer p){p.displayClientMessage(Component.translatable("message.eternalfriends.status",getName(),progress.level(),progress.xp(),Progression.required(progress.level()),(int)getHealth(),(int)getMaxHealth(),(recovery.remaining()+19)/20),true);}
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand){
        if(!(player instanceof ServerPlayer p))return InteractionResult.sidedSuccess(level().isClientSide);
        if(!canInteract(p))return InteractionResult.PASS;
        if(p.isShiftKeyDown()&&!downed()){setStay(!stay);p.displayClientMessage(Component.translatable(stay?"message.eternalfriends.stay":"message.eternalfriends.follow"),true);}else status(p);
        return InteractionResult.SUCCESS;
    }
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("Skin", skin());
        tag.putInt("Level", progress.level());
        tag.putInt("XP", progress.xp());
        tag.putInt("Recovery", recovery.remaining());
        tag.putInt("RecoveryDuration", recovery.duration());
        tag.putLong("Cycle", recovery.cycle());
        tag.putBoolean("Stay", stay);
        tag.putInt("CombatCooldown", combatCooldown);
        tag.put("ResourceJournal", resourceJournal.save());
        if (home != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, home).result().ifPresent(value -> tag.put("Home", value));
        }
        if (worksite != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, worksite).result().ifPresent(value -> tag.put("Worksite", value));
        }
        if (scout != null) {
            tag.put("Scout", scout.save());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        entityData.set(SKIN, Math.clamp(tag.getInt("Skin"), 0, 11));
        progress = new Progression(tag.getInt("Level"), tag.getInt("XP"));
        recovery = new Recovery(tag.getInt("Recovery"), tag.getInt("RecoveryDuration"), tag.getLong("Cycle"));
        entityData.set(DOWN, recovery.downed());
        setNoAi(recovery.downed());
        stay = tag.getBoolean("Stay");
        combatCooldown = Math.clamp(tag.getInt("CombatCooldown"), 0, 100);
        resourceJournal.load(tag.getCompound("ResourceJournal"));
        home = tag.contains("Home") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Home")).result().orElse(null) : null;
        worksite = tag.contains("Worksite") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Worksite")).result().orElse(null) : null;
        scout = ScoutMission.load(tag.getCompound("Scout"));
        applyStats();
        setHealth(Math.clamp(getHealth(), 1, getMaxHealth()));
    }

    private final class ScoutGoal extends Goal {
        ScoutGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            ServerPlayer player = ownerPlayer();
            return scout != null && !stay && !downed() && getTarget() == null && player != null && canInteract(player)
                    && level() instanceof ServerLevel level && scout.routeLoaded(Companion.this, level);
        }

        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            if (scout != null && level() instanceof ServerLevel level) {
                ScoutMission.Result result = scout.tick(Companion.this, level);
                if (result != null) {
                    finishScout(result);
                }
            }
        }

        @Override public void stop() { getNavigation().stop(); }
    }

    private final class FollowOwner extends Goal {
        FollowOwner(){setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){var p=ownerPlayer();return scout==null&&!stay&&!downed()&&authorized()&&p!=null&&p.isAlive()&&p.level()==level()&&distanceToSqr(p)>16;}
        @Override public boolean canContinueToUse(){var p=ownerPlayer();return scout==null&&!stay&&!downed()&&authorized()&&p!=null&&p.isAlive()&&p.level()==level()&&distanceToSqr(p)>6;}
        @Override public void tick(){var p=ownerPlayer();if(p!=null&&tickCount%10==0){getLookControl().setLookAt(p,30,30);getNavigation().moveTo(p,1.1);}}
        @Override public void stop(){getNavigation().stop();}
    }
}
