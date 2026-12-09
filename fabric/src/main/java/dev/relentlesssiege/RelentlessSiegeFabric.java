package dev.relentlesssiege;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class RelentlessSiegeFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SiegeCore.init();
        ServerEntityEvents.ENTITY_LOAD.register(SiegeCore::onEntityJoin);
        ServerTickEvents.END_SERVER_TICK.register(SiegeCore::onServerTick);
    }
}
