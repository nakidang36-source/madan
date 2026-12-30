package com.example.madan;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

public class GunItem extends Item {
    enum Kind { HUNTING, DEALER, CURSED }

    private static final float CURSED_DAMAGE = 40F;
    private static final double RANGE = 64;
    private final Kind kind;

    public GunItem(Kind kind) {
        super(new Item.Properties().stacksTo(1));
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            switch (kind) {
                case HUNTING -> hunting(sp);
                case DEALER -> dealer(sp);
                case CURSED -> cursed(sp);
            }
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    private void hunting(ServerPlayer p) {
        ItemStack magic = Util.find(p, MaDan.MAGIC_BULLET.get());
        // Ngẩng gần thẳng lên trời + có đạn ma thuật = triệu hồi
        if (p.getXRot() < -70 && !magic.isEmpty()) {
            if (DealerEntity.summon(p)) {
                magic.shrink(1);
                bang(p);
                for (int i = 1; i < 40; i++) {
                    p.serverLevel().sendParticles(ParticleTypes.END_ROD,
                            p.getX(), p.getEyeY() + i * 0.5, p.getZ(), 1, 0, 0, 0, 0);
                }
            }
            return;
        }
        ItemStack devil = Util.find(p, MaDan.DEVIL_BULLET.get());
        if (devil.isEmpty()) { msg(p, "Súng trống."); return; }
        devil.shrink(1);
        Entity hit = shoot(p);
        if (hit != null) Util.damage(hit, Util.source(p, Util.TRUE_SHOT), Util.LETHAL);
    }

    private void dealer(ServerPlayer p) {
        ItemStack last = Util.find(p, MaDan.BULLET_12.get());
        DealerEntity waiting = DealerEntity.find(p);
        if (waiting != null && waiting.awaitingShot()) {
            if (shoot(p) == waiting) waiting.getShot(p);
            return;
        }
        if (last.isEmpty()) { msg(p, "Súng trống."); return; }
        last.shrink(1);
        Entity hit = shoot(p);
        if (hit != null) Util.damage(hit, Util.source(p, Util.TRUE_SHOT), Util.LETHAL);
        Util.damage(p, Util.source(p, Util.BACKFIRE), Util.LETHAL);
    }

    private void cursed(ServerPlayer p) {
        ItemStack box = Util.find(p, MaDan.AMMO_BOX.get());
        if (box.isEmpty()) { msg(p, "Không có hộp đạn."); return; }
        int used = box.getOrCreateTag().getInt("Used") + 1;
        box.getOrCreateTag().putInt("Used", used);
        Entity hit = shoot(p);
        if (hit != null) Util.damage(hit, Util.source(p, Util.TRUE_SHOT), CURSED_DAMAGE);
        msg(p, "Viên đạn thứ " + used + "/" + AmmoBoxItem.SIZE);
        if (used >= AmmoBoxItem.SIZE) {
            box.shrink(1);
            Util.damage(p, Util.source(p, Util.BACKFIRE), Util.BACKFIRE_LAST);
        }
    }

    private static void msg(Player p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static void bang(Entity e) {
        e.level().playSound(null, e.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    /** Bắn tức thời; trả về thực thể trúng đạn hoặc null. Tường chặn được đạn. */
    private static Entity shoot(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 start = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = start.add(look.scale(RANGE));
        HitResult wall = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, p, start, end,
                p.getBoundingBox().expandTowards(end.subtract(start)).inflate(2),
                e -> (e instanceof LivingEntity || e instanceof PartEntity<?>) && e.isAlive() && !e.isSpectator());
        double length = start.distanceTo(hit != null ? hit.getLocation() : end);
        for (double d = 1; d < length; d += 0.5) {
            Vec3 v = start.add(look.scale(d));
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
        bang(p);
        return hit == null ? null : hit.getEntity();
    }
}
