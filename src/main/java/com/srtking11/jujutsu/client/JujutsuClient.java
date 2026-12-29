package com.srtking11.jujutsu.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.srtking11.jujutsu.Jujutsu;
import com.srtking11.jujutsu.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class JujutsuClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Jujutsu.id("main"));
        KeyMapping[] keys = {
                key("domain", GLFW.GLFW_KEY_G, category),
                key("revert", GLFW.GLFW_KEY_R, category),
                key("skin", GLFW.GLFW_KEY_Z, category)
        };
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            for (int i = 0; i < keys.length; i++) {
                while (keys[i].consumeClick()) {
                    if (client.player != null) ClientPlayNetworking.send(new Net.Action(i));
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.Look.TYPE,
                (payload, context) -> Looks.MAP.put(payload.player(), payload.look()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Looks.MAP.clear());
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.jujutsu." + name, InputConstants.Type.KEYSYM, code, category));
    }
}
