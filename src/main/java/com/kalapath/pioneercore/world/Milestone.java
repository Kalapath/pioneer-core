package com.kalapath.pioneercore.world;

import com.kalapath.pioneercore.ModRegistry;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** Goods to deliver to a Command Terminal. Completing milestone N unlocks tier N + 1 recipes. */
public record Milestone(String name, List<Goal> goals) {
    public record Goal(Supplier<? extends Item> item, int count) {}

    public static final List<Milestone> ALL = List.of(
            new Milestone("foothold", List.of(
                    new Goal(ModRegistry.IRON_PLATE, 48),
                    new Goal(ModRegistry.IRON_ROD, 48),
                    new Goal(ModRegistry.COPPER_WIRE, 64))),
            new Milestone("production_line", List.of(
                    new Goal(ModRegistry.BRACED_PLATE, 48),
                    new Goal(ModRegistry.INSULATED_CABLE, 96))),
            new Milestone("heavy_industry", List.of(
                    new Goal(ModRegistry.STEEL_BEAM, 96),
                    new Goal(ModRegistry.DRIVE_ROTOR, 48))),
            new Milestone("signal_home", List.of(
                    new Goal(ModRegistry.COMPACT_MOTOR, 48),
                    new Goal(ModRegistry.GUIDANCE_UNIT, 24))));

    public Component title() {
        return Component.translatable("milestone.pioneercore." + name);
    }

    public Component reward() {
        return Component.translatable("milestone.pioneercore." + name + ".reward");
    }
}
