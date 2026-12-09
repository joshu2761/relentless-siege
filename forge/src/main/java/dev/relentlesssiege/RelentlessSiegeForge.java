package dev.relentlesssiege;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Constants.MOD_ID)
public final class RelentlessSiegeForge {
    public RelentlessSiegeForge(FMLJavaModLoadingContext context) {
        SiegeCore.init();
        EntityJoinLevelEvent.BUS.addListener(event -> {
            if (event.getLevel() instanceof ServerLevel level) {
                SiegeCore.onEntityJoin(event.getEntity(), level);
            }
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> SiegeCore.onServerTick(event.server()));
    }
}
