package com.vectorga.entity;

import com.vectorga.trade.TraderRole;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Comerciante de un puesto: quieto, invulnerable (salvo /kill) y nunca desaparece solo. */
public class TraderEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> ROLE =
            SynchedEntityData.defineId(TraderEntity.class, EntityDataSerializers.STRING);
    private int outpostId = -1;

    public TraderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        updateName();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, TraderRole.GENERAL.id());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public TraderRole role() {
        return TraderRole.byId(entityData.get(ROLE));
    }

    public void setRole(TraderRole role) {
        entityData.set(ROLE, role.id());
        updateName();
    }

    public int outpostId() {
        return outpostId;
    }

    public void setOutpostId(int id) {
        this.outpostId = id;
    }

    private void updateName() {
        setCustomName(Component.translatable("entity.vectorga.comerciante." + role().id()));
        setCustomNameVisible(true);
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (level().isClientSide) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (!(player instanceof net.minecraft.server.level.ServerPlayer sp)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        var outpost = com.vectorga.outpost.OutpostData.get(sp.serverLevel()).byId(outpostId);
        if (outpost.isEmpty()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!com.vectorga.trade.TradeService.isOpen(sp.serverLevel())) {
            sp.displayClientMessage(Component.translatable("vectorga.puesto.cerrado",
                    com.vectorga.VectorgaConfig.OPEN_HOUR.get()), true);
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        if (com.vectorga.siege.SiegeService.blocksTrade(sp.serverLevel(), outpostId)) {
            sp.displayClientMessage(Component.translatable("vectorga.asedio.no_atiende"), true);
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        com.vectorga.network.ModNetwork.send(sp, com.vectorga.network.TradeStatePacket.of(sp, outpost.get(), role()));
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Rol", role().id());
        tag.putInt("Puesto", outpostId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRole(TraderRole.byId(tag.getString("Rol")));
        outpostId = tag.contains("Puesto") ? tag.getInt("Puesto") : -1;
    }
}
