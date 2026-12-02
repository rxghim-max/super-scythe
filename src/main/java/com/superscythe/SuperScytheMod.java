package com.superscythe;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public class SuperScytheMod implements ModInitializer {
    public static final String MOD_ID = "super_scythe";

    @Override
    public void onInitialize() {
        ModItems.register();

        // Dark Tracker: remember every player each player kills
        ServerLivingEntityEvents.AFTER_DEATH.register(DarkTracker::onDeath);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                ScytheTicker.tick(p);
            }
            if (server.getTicks() % 100 == 0) {
                Grapple.retainOnline(server);
            }
        });
    }
}
