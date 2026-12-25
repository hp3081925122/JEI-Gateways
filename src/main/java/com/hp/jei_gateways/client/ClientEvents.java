package com.hp.jei_gateways.client;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayEntityCache;
import com.hp.jei_gateways.gateway.GatewayLootCache;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JeiGateways.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        JeiGateways.LOGGER.debug(
                "Rebuilding gateway caches on RecipesUpdatedEvent. levelPresent={}, integratedServerPresent={}",
                minecraft.level != null,
                minecraft.getSingleplayerServer() != null
        );
        GatewayEntityCache.rebuild();
        GatewayLootCache.rebuild();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (!event.shouldUpdateStaticData()) {
            return;
        }
        TagsUpdatedEvent.UpdateCause updateCause = event.getUpdateCause();
        // TagsUpdatedEvent 可能在创建世界界面或集成服务端线程触发，统一回切客户端线程并跳过无活动世界/服务端的提前构建。
        runOnClientThread(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null && minecraft.getSingleplayerServer() == null) {
                GatewayEntityCache.clear();
                GatewayLootCache.clear();
                JeiGateways.LOGGER.debug(
                        "Skipping gateway cache rebuild on TagsUpdatedEvent ({}) because neither client level nor integrated server is active.",
                        updateCause
                );
                return;
            }
            JeiGateways.LOGGER.debug(
                    "Rebuilding gateway caches on TagsUpdatedEvent ({}). levelPresent={}, integratedServerPresent={}",
                    updateCause,
                    minecraft.level != null,
                    minecraft.getSingleplayerServer() != null
            );
            GatewayEntityCache.rebuild();
            GatewayLootCache.rebuild();
        });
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
