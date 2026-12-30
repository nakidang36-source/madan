package com.example.madan;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MaDan.ID)
public class Events {
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("madan");
        for (String choice : new String[]{"bullet", "immortal", "spare"}) {
            root.then(Commands.literal(choice).executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                DealerEntity d = DealerEntity.find(p);
                if (d != null) d.choose(p, choice);
                return 1;
            }));
        }
        e.getDispatcher().register(root);
    }

    // Giữ biểu tượng hiệu ứng, kể cả sau khi uống sữa hoặc hồi sinh
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        Player p = e.player;
        if (e.phase == TickEvent.Phase.END && !p.level().isClientSide && p.isAlive()
                && Util.isCursed(p) && !p.hasEffect(MaDan.CURSE.get())) {
            p.addEffect(new MobEffectInstance(MaDan.CURSE.get(), MobEffectInstance.INFINITE_DURATION,
                    0, false, false, true));
        }
    }

    @SubscribeEvent
    public static void villagers(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof AbstractVillager && e.getEntity().hasEffect(MaDan.CURSE.get())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
        }
    }

    // -95% sát thương khi đánh tay không
    @SubscribeEvent
    public static void weakHands(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof Player p && e.getSource().is(DamageTypes.PLAYER_ATTACK)
                && p.getMainHandItem().isEmpty() && Util.isCursed(p)) {
            e.setAmount(e.getAmount() * 0.05F);
        }
    }

    // Bất tử, trừ đạn phản phệ, /kill và rơi xuống hư không
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void undying(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Util.isCursed(p)
                && !e.getSource().is(Util.BACKFIRE)
                && !e.getSource().is(DamageTypes.GENERIC_KILL)
                && !e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            e.setCanceled(true);
            p.setHealth(1F);
        }
    }

    @SubscribeEvent
    public static void clone(net.minecraftforge.event.entity.player.PlayerEvent.Clone e) {
        var old = e.getOriginal().getPersistentData();
        if (old.contains(Player.PERSISTED_NBT_TAG)) {
            e.getEntity().getPersistentData().put(Player.PERSISTED_NBT_TAG,
                    old.getCompound(Player.PERSISTED_NBT_TAG));
        }
    }
}
