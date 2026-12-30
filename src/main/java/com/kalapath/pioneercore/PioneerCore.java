package com.kalapath.pioneercore;

import com.kalapath.pioneercore.power.PowerGrid;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@Mod(PioneerCore.MOD_ID)
public class PioneerCore {
    public static final String MOD_ID = "pioneercore";

    public PioneerCore(IEventBus modBus) {
        ModRegistry.register(modBus);
        modBus.addListener(PioneerCore::registerCapabilities);

        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                PowerGrid.get(level).tick();
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> PowerGrid.clearAll());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Every block that holds items exposes them, so belts, hoppers and other mods can all connect. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var items = Capabilities.ItemHandler.BLOCK;
        event.registerBlockEntity(items, ModRegistry.CONVEYOR_BE.get(), (be, side) -> be.handlerFor(side));
        event.registerBlockEntity(items, ModRegistry.SPLITTER_BE.get(), (be, side) -> be.handlerFor(side));
        event.registerBlockEntity(items, ModRegistry.MACHINE_BE.get(), (be, side) -> be.automation());
        event.registerBlockEntity(items, ModRegistry.DRILL_BE.get(), (be, side) -> be.automation());
        event.registerBlockEntity(items, ModRegistry.GENERATOR_BE.get(), (be, side) -> be.automation());
        event.registerBlockEntity(items, ModRegistry.TERMINAL_BE.get(), (be, side) -> be.automation());
    }
}
