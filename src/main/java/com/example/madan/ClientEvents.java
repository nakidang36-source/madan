package com.example.madan;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ClientEvents {
    @Mod.EventBusSubscriber(modid = MaDan.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(MaDan.DEALER.get(), ctx -> new HumanoidMobRenderer<DealerEntity, HumanoidModel<DealerEntity>>(
                    ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F) {
                @Override
                public ResourceLocation getTextureLocation(DealerEntity entity) {
                    return new ResourceLocation(MaDan.ID, "textures/entity/dealer.png");
                }
            });
        }
    }

    // Người bị nguyền đứng dưới nắng thì không đi hay nhảy được
    @Mod.EventBusSubscriber(modid = MaDan.ID, value = Dist.CLIENT)
    public static class Game {
        @SubscribeEvent
        public static void movement(MovementInputUpdateEvent e) {
            Player p = e.getEntity();
            if (!p.hasEffect(MaDan.CURSE.get()) || !inSunlight(p)) return;
            var input = e.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.jumping = false;
            p.setSprinting(false);
        }

        private static boolean inSunlight(Player p) {
            Level level = p.level();
            BlockPos head = BlockPos.containing(p.getEyePosition());
            return level.dimensionType().hasSkyLight() && level.getDayTime() % 24000 < 12500
                    && !level.isRaining() && level.canSeeSky(head);
        }
    }
}
