# Pioneer Core

A factory automation mod for **Minecraft 1.21.1** on **NeoForge**. Drill endless deposits, move parts on
conveyor belts, run machines from a shared power grid, and deliver goods to unlock better recipes.

It is an original mod in the first-person factory genre. It is not affiliated with any other game and uses
none of their names or art.

## Getting started in the game

1. Craft a **Deposit Scanner** and right-click to find the nearest iron, copper and coal deposits.
2. Right-click a deposit with a pickaxe to chip off ore by hand, then hand-craft plates and wire.
3. Place a **Deposit Drill** on top of a deposit.
4. Load a **Combustion Generator** with coal and place a **Power Pylon** near it. Pylons link to each other
   within 16 blocks and to machines within 8 blocks.
5. Machines unload through their **front**, the side with the yellow chute. Put a **Conveyor** there.
6. Right-click an **Arc Smelter** or **Fabricator** and pick a recipe.
7. Feed parts to a **Command Terminal**, by hand or by belt. An empty hand shows the current milestone.

| Milestone | Deliver | Unlocks |
| --- | --- | --- |
| Foothold | 48 iron plates, 48 iron rods, 64 copper wire | Bolts, insulated cable, braced plates |
| Production Line | 48 braced plates, 96 insulated cable | Steel, steel beams, drive rotors |
| Heavy Industry | 96 steel beams, 48 drive rotors | Motors, logic boards, guidance units |
| Signal Home | 48 compact motors, 24 guidance units | Factory complete |

Good to know:

- If machines need more power than the generators supply, the **fuse blows** and the wires turn red. Remove load
  or add generators, then right-click any pylon to reset it.
- Belts accept items from behind and from both sides, so two belts can merge into one. A **Splitter** divides them.
- **Conveyor Lifts** carry items up. To bring items down, let a belt run into a vanilla hopper.
- Milestones are shared by everyone in the world.

## Development

Needs Java 21.

| Command | Does |
| --- | --- |
| `./gradlew build` | Builds the mod jar into `build/libs` |
| `./gradlew runClient` | Starts Minecraft with the mod |
| `./gradlew runGameTestServer` | Runs the in-world tests |
| `python3 tools/generate_assets.py` | Regenerates everything in `src/main/resources` (needs Pillow) |

Textures, models, recipes and worldgen are generated: change `tools/generate_assets.py`, not the files in
`src/main/resources`.
