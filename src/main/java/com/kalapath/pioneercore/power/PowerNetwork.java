package com.kalapath.pioneercore.power;

import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** A set of linked pylons and everything attached to them. */
public final class PowerNetwork {
    /** The network of a node that has no pylon in reach. */
    static final PowerNetwork NONE = new PowerNetwork(List.of(), List.of());

    private final List<PylonBlockEntity> pylons;
    private final List<PowerNode> nodes;
    private int demand;
    private int capacity;

    PowerNetwork(List<PylonBlockEntity> pylons, List<PowerNode> nodes) {
        this.pylons = pylons;
        this.nodes = nodes;
    }

    public int demand() {
        return demand;
    }

    public int capacity() {
        return capacity;
    }

    /** One blown fuse disables the whole network, so merging with a tripped network trips both. */
    public boolean tripped() {
        return pylons.stream().anyMatch(PylonBlockEntity::isTripped);
    }

    public boolean powered() {
        return capacity > 0 && demand <= capacity && !tripped();
    }

    public void resetFuse() {
        pylons.forEach(pylon -> pylon.setTripped(false));
    }

    void tick(Level level) {
        demand = nodes.stream().mapToInt(PowerNode::demand).sum();
        capacity = nodes.stream().mapToInt(PowerNode::capacity).sum();
        if (capacity > 0 && demand > capacity && !tripped()) {
            pylons.forEach(pylon -> pylon.setTripped(true));
            level.playSound(null, pylons.getFirst().getBlockPos(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
        nodes.forEach(node -> node.updatePower(this));
        pylons.forEach(pylon -> pylon.setNetwork(this));
    }
}
