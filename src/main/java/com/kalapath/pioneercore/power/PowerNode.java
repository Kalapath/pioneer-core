package com.kalapath.pioneercore.power;

import net.minecraft.core.BlockPos;

/** Anything that draws from or feeds a power network. */
public interface PowerNode {
    BlockPos nodePos();

    /** Power currently wanted, in kW. Counted even while unpowered, so an overload stays visible. */
    default int demand() {
        return 0;
    }

    /** Power currently available from this node, in kW. */
    default int capacity() {
        return 0;
    }

    /** Called once per tick with the state of the node's network. */
    void updatePower(PowerNetwork network);
}
