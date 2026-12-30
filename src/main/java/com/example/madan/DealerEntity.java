package com.example.madan;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.UUID;

public class DealerEntity extends PathfinderMob {
    private static final float HEART_COST = 30F; // 15 tim
    private static final int ARRIVE = 60;

    private enum Stage { ARRIVING, OFFER, FORGING, READY, CHOICE }

    private Stage stage = Stage.ARRIVING;
    private int timer;
    private UUID owner;

    public DealerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes();
    }

    public static DealerEntity find(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(DealerEntity.class, p.getBoundingBox().inflate(32),
                d -> p.getUUID().equals(d.owner)).stream().findFirst().orElse(null);
    }

    public static boolean summon(ServerPlayer p) {
        if (Util.isCursed(p)) { say(p, "Hắn đã ở trong ngươi rồi."); return false; }
        if (find(p) != null) return false;
        DealerEntity d = MaDan.DEALER.get().create(p.serverLevel());
        if (d == null) return false;
        Vec3 dir = Vec3.directionFromRotation(0, p.getYRot());
        d.moveTo(p.getX() + dir.x * 3, p.getY(), p.getZ() + dir.z * 3, p.getYRot() + 180, 0);
        d.owner = p.getUUID();
        d.setInvisible(true);
        return p.serverLevel().addFreshEntity(d);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        Player p = owner == null ? null : level.getPlayerByUUID(owner);
        if (!(p instanceof ServerPlayer sp) || !sp.isAlive() || distanceTo(sp) > 24 || tickCount > 2400) {
            if (stage == Stage.CHOICE && p != null) {
                Util.find(p, MaDan.DEALER_RIFLE.get()).shrink(1);
            }
            vanish();
            return;
        }
        lookAt(EntityAnchorArgument.Anchor.EYES, sp.getEyePosition());
        setYBodyRot(getYHeadRot());
        timer++;

        if (stage == Stage.ARRIVING) {
            circle(level);
            if (timer >= ARRIVE) {
                setInvisible(false);
                smoke(level, position().add(0, 1, 0), 60);
                setStage(Stage.OFFER);
                offer(sp);
            }
        } else if (stage == Stage.FORGING) {
            forge(level, sp);
        }
    }

    private void forge(ServerLevel level, ServerPlayer p) {
        Vec3 hand = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.6)).add(0, 1.1, 0);
        if (timer == 1) setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MaDan.DEALER_RIFLE.get()));
        if (timer == 30) {
            GunItem.bang(this);
            DamageSource src = Util.source(this, Util.TRUE_SHOT);
            p.setHealth(p.getHealth() - HEART_COST); // sát thương chuẩn
            level.broadcastDamageEvent(p, src);
            say(p, "15 trái tim. Đã nhận.");
        }
        if (timer == 50) setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (timer > 50 && timer < 70) {
            level.sendParticles(ParticleTypes.HEART, hand.x, hand.y, hand.z, 1, 0.1, 0.1, 0.1, 0);
        }
        if (timer >= 70 && timer < 130) smoke(level, hand, 6); // bóp nát, hòa khói đen
        if (timer == 130) {
            setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MaDan.DEVIL_BULLET.get()));
            setStage(Stage.READY);
            say(p, "Hắn mở bàn tay. Chuột phải vào hắn để lấy viên đạn.");
        }
    }

    public void choose(ServerPlayer p, String choice) {
        if (!p.getUUID().equals(owner)) return;
        if (stage == Stage.OFFER && choice.equals("bullet")) {
            if (p.getHealth() <= HEART_COST) {
                say(p, "Ngươi không đủ tim để trả giá (cần hơn 15 tim).");
                return;
            }
            setStage(Stage.FORGING);
        } else if (stage == Stage.OFFER && choice.equals("immortal")) {
            Util.give(p, MaDan.DEALER_RIFLE.get());
            setStage(Stage.CHOICE);
            say(p, "Cầm lấy. Bắn vào ta đi.");
            p.sendSystemMessage(button("[Tha cho hắn]", "spare"));
        } else if (stage == Stage.CHOICE && choice.equals("spare")) {
            if (Util.find(p, MaDan.DEALER_RIFLE.get()).isEmpty()) Util.give(p, MaDan.DEALER_RIFLE.get());
            Util.give(p, MaDan.BULLET_12.get());
            vanish();
        }
    }

    public boolean awaitingShot() {
        return stage == Stage.CHOICE;
    }

    public void getShot(ServerPlayer p) {
        Util.find(p, MaDan.DEALER_RIFLE.get()).shrink(1);
        Util.curse(p);
        Util.give(p, MaDan.CURSED_RIFLE.get());
        Util.give(p, MaDan.AMMO_BOX.get());
        smoke((ServerLevel) level(), p.position().add(0, 1, 0), 120);
        say(p, "The Cursed Bullet đã bám vào ngươi.");
        vanish();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (stage == Stage.READY && player.getUUID().equals(owner)) {
            if (!level().isClientSide) {
                Util.give(player, MaDan.DEVIL_BULLET.get());
                vanish();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    private void setStage(Stage next) {
        stage = next;
        timer = 0;
    }

    private void offer(ServerPlayer p) {
        say(p, "Ngươi muốn đổi lấy điều gì?");
        p.sendSystemMessage(button("[Đổi 15 tim lấy 1 viên đạn]", "bullet"));
        p.sendSystemMessage(button("[Đổi lấy sự bất tử]", "immortal"));
    }

    private static Component button(String label, String choice) {
        return Component.literal(label).withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/madan " + choice)));
    }

    private static void say(Player p, String text) {
        p.sendSystemMessage(Component.literal("<Thương Nhân Ma Đạn> " + text));
    }

    // Hai vòng tròn và một ngôi sao sáu cánh, vẽ dần rồi xoay
    private void circle(ServerLevel level) {
        if (timer % 2 != 0) return;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(0.3F, 0.2F, 1F), 1F);
        double spin = timer * 0.04;
        double shown = Math.min(1, timer / 30.0);
        for (int i = 0; i < 72 * shown; i++) {
            double a = Math.PI * 2 * i / 72 + spin;
            for (double r : new double[]{2.0, 1.6}) dot(level, dust, Math.cos(a) * r, Math.sin(a) * r);
        }
        if (timer < 30) return;
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + spin, b = a + Math.PI * 2 / 3;
            for (double t = 0; t < 1; t += 0.1) {
                dot(level, dust, 1.6 * (Math.cos(a) * (1 - t) + Math.cos(b) * t),
                        1.6 * (Math.sin(a) * (1 - t) + Math.sin(b) * t));
            }
        }
    }

    private void dot(ServerLevel level, DustParticleOptions dust, double dx, double dz) {
        level.sendParticles(dust, getX() + dx, getY() + 0.1, getZ() + dz, 1, 0, 0, 0, 0);
    }

    private static void smoke(ServerLevel level, Vec3 v, int count) {
        level.sendParticles(ParticleTypes.SQUID_INK, v.x, v.y, v.z, count, 0.2, 0.3, 0.2, 0.01);
    }

    private void vanish() {
        if (level() instanceof ServerLevel level) smoke(level, position().add(0, 1, 0), 80);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypes.GENERIC_KILL) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
}
