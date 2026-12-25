package com.hp.jei_gateways.client;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayEntityCache;
import com.hp.jei_gateways.gateway.GatewayLootCache;
import com.hp.jei_gateways.jei.JeiGatewaysPlugin;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = JeiGateways.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        JeiGateways.LOGGER.debug(
                "Rebuilding gateway caches on RecipesReceivedEvent. levelPresent={}, integratedServerPresent={}",
                minecraft.level != null,
                minecraft.getSingleplayerServer() != null
        );
        GatewayEntityCache.rebuild();
        GatewayLootCache.rebuild();
        JeiGatewaysPlugin.refreshRuntimeRecipes();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        runOnClientThread(() -> {
            JeiGateways.LOGGER.debug("Clearing gateway caches on ServerStoppedEvent.");
            GatewayEntityCache.clear();
            GatewayLootCache.clear();
        });
    }

    private static void runOnClientThread(Runnable action) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            action.run();
        } else {
            minecraft.execute(action);
        }
    }
}
