package com.example.madan;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.entity.PartEntity;

public class Util {
    public static final float LETHAL = 9999999F;
    public static final float BACKFIRE_LAST = 99999999F;
    public static final ResourceKey<DamageType> TRUE_SHOT = key("true_shot");
    public static final ResourceKey<DamageType> BACKFIRE = key("backfire");
    private static final String CURSED = "madan_cursed";

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(MaDan.ID, name));
    }

    public static DamageSource source(Entity attacker, ResourceKey<DamageType> type) {
        return new DamageSource(attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), attacker);
    }

    public static void damage(Entity target, DamageSource source, float amount) {
        Entity owner = target instanceof PartEntity<?> part ? part.getParent() : target;
        if (owner instanceof LivingEntity living) {
            living.setAbsorptionAmount(0);
            living.invulnerableTime = 0;
        }
        target.hurt(source, amount);
    }

    // Lưu trong PERSISTED_NBT_TAG nên lời nguyền còn nguyên sau khi hồi sinh
    public static boolean isCursed(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(CURSED);
    }

    public static void curse(Player p) {
        var tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        tag.putBoolean(CURSED, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
    }

    public static ItemStack find(Player p, Item item) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) return s;
        }
        return ItemStack.EMPTY;
    }

    public static void give(Player p, Item item) {
        ItemStack s = new ItemStack(item);
        if (!p.getInventory().add(s)) p.drop(s, false);
    }
}
