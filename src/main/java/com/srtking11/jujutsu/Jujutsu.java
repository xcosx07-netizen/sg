package com.srtking11.jujutsu;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class Jujutsu implements ModInitializer {
    public static Item FINGER, GOJO_CLOTHES;

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath("jujutsu", path); }

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
    }

    @Override
    public void onInitialize() {
        FINGER = register("sukuna_finger", FingerItem::new, new Item.Properties().stacksTo(20)
                .food(new FoodProperties.Builder().alwaysEdible().build()));
        GOJO_CLOTHES = register("gojo_clothes", Item::new,
                new Item.Properties().stacksTo(1).equippable(EquipmentSlot.CHEST));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(tab -> {
            tab.accept(FINGER);
            tab.accept(GOJO_CLOTHES);
        });

        PayloadTypeRegistry.playC2S().register(Net.Action.TYPE, Net.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Look.TYPE, Net.Look.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE,
                (payload, context) -> Powers.action(context.player(), payload.id()));
        Powers.init();
    }
}
