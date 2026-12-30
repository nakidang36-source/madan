package com.example.madan;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(MaDan.ID)
public class MaDan {
    public static final String ID = "madan";

    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ID);

    // Súng của người chơi: triệu hồi và bắn đạn diệt địch
    public static final RegistryObject<Item> HUNTING_RIFLE = gun("hunting_rifle", GunItem.Kind.HUNTING);
    public static final RegistryObject<Item> DEALER_RIFLE = gun("dealer_rifle", GunItem.Kind.DEALER);
    public static final RegistryObject<Item> CURSED_RIFLE = gun("cursed_rifle", GunItem.Kind.CURSED);
    public static final RegistryObject<Item> MAGIC_BULLET = item("magic_bullet", 16);
    public static final RegistryObject<Item> DEVIL_BULLET = item("devil_bullet", 16);
    public static final RegistryObject<Item> BULLET_12 = item("bullet_12", 1);
    public static final RegistryObject<Item> AMMO_BOX = ITEMS.register("ammo_box", AmmoBoxItem::new);

    public static final RegistryObject<EntityType<DealerEntity>> DEALER = ENTITIES.register("dealer",
            () -> EntityType.Builder.of(DealerEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).build("dealer"));

    public static final RegistryObject<MobEffect> CURSE = EFFECTS.register("cursed_bullet",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x1B1030) {});

    private static RegistryObject<Item> gun(String name, GunItem.Kind kind) {
        return ITEMS.register(name, () -> new GunItem(kind));
    }

    private static RegistryObject<Item> item(String name, int stack) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(stack)));
    }

    public MaDan() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) ->
                e.put(DEALER.get(), DealerEntity.attributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) ITEMS.getEntries().forEach(i -> e.accept(i.get()));
        });
    }
}
