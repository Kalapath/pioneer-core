package com.kalapath.pioneercore.client;

import com.kalapath.pioneercore.ModRegistry;
import com.kalapath.pioneercore.PioneerCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = PioneerCore.MOD_ID, dist = Dist.CLIENT)
public class PioneerCoreClient {
    public PioneerCoreClient(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModRegistry.MACHINE_MENU.get(), MachineScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModRegistry.CONVEYOR_BE.get(), ConveyorRenderer::new);
            event.registerBlockEntityRenderer(ModRegistry.PYLON_BE.get(), PylonRenderer::new);
        });
    }
}
