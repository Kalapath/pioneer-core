package com.kalapath.pioneercore.power;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Tracks the loaded pylons and power nodes of a level and groups them into networks. Networks are derived
 * purely from positions and are only recomputed after something was added or removed.
 */
public final class PowerGrid {
    /** Farthest distance between two pylons that still link up. */
    public static final int PYLON_RANGE = 16;
    /** Farthest distance between a pylon and a machine or generator. */
    public static final int NODE_RANGE = 8;

    private static final Map<ServerLevel, PowerGrid> GRIDS = new HashMap<>();

    private final ServerLevel level;
    private final Set<PylonBlockEntity> pylons = new LinkedHashSet<>();
    private final Set<PowerNode> nodes = new LinkedHashSet<>();
    private final List<PowerNetwork> networks = new ArrayList<>();
    private boolean dirty;

    private PowerGrid(ServerLevel level) {
        this.level = level;
    }

    public static PowerGrid get(ServerLevel level) {
        return GRIDS.computeIfAbsent(level, PowerGrid::new);
    }

    public static void clearAll() {
        GRIDS.clear();
    }

    public void add(PowerNode node) {
        dirty |= nodes.add(node);
    }

    public void remove(PowerNode node) {
        dirty |= nodes.remove(node);
    }

    void addPylon(PylonBlockEntity pylon) {
        dirty |= pylons.add(pylon);
    }

    void removePylon(PylonBlockEntity pylon) {
        dirty |= pylons.remove(pylon);
    }

    public void tick() {
        if (dirty) {
            dirty = false;
            rebuild();
        }
        networks.forEach(network -> network.tick(level));
    }

    private void rebuild() {
        networks.clear();
        PylonBlockEntity[] all = pylons.toArray(PylonBlockEntity[]::new);
        Map<PylonBlockEntity, List<BlockPos>> wires = new HashMap<>();
        Map<PylonBlockEntity, List<PowerNode>> attached = new HashMap<>();
        for (PylonBlockEntity pylon : all) {
            wires.put(pylon, new ArrayList<>());
            attached.put(pylon, new ArrayList<>());
        }

        for (PowerNode node : nodes) {
            PylonBlockEntity nearest = null;
            double best = NODE_RANGE * NODE_RANGE;
            for (PylonBlockEntity pylon : all) {
                double distance = pylon.getBlockPos().distSqr(node.nodePos());
                if (distance <= best) {
                    best = distance;
                    nearest = pylon;
                }
            }
            if (nearest == null) {
                node.updatePower(PowerNetwork.NONE);
            } else {
                attached.get(nearest).add(node);
                wires.get(nearest).add(node.nodePos());
            }
        }

        // Prim's algorithm: every network becomes a tree with the shortest possible wires.
        boolean[] visited = new boolean[all.length];
        for (int start = 0; start < all.length; start++) {
            if (visited[start]) {
                continue;
            }
            List<PylonBlockEntity> members = new ArrayList<>();
            List<PowerNode> memberNodes = new ArrayList<>();
            double[] distance = new double[all.length];
            int[] parent = new int[all.length];
            Arrays.fill(distance, Double.MAX_VALUE);
            Arrays.fill(parent, -1);
            for (int current = start; current >= 0; ) {
                visited[current] = true;
                members.add(all[current]);
                memberNodes.addAll(attached.get(all[current]));
                if (parent[current] >= 0) {
                    wires.get(all[parent[current]]).add(all[current].getBlockPos());
                }
                int next = -1;
                for (int i = 0; i < all.length; i++) {
                    if (visited[i]) {
                        continue;
                    }
                    double d = all[current].getBlockPos().distSqr(all[i].getBlockPos());
                    if (d <= PYLON_RANGE * PYLON_RANGE && d < distance[i]) {
                        distance[i] = d;
                        parent[i] = current;
                    }
                    if (parent[i] >= 0 && (next < 0 || distance[i] < distance[next])) {
                        next = i;
                    }
                }
                current = next;
            }
            networks.add(new PowerNetwork(members, memberNodes));
        }
        wires.forEach(PylonBlockEntity::setWires);
    }
}
