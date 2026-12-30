package com.kalapath.pioneercore;

import com.kalapath.pioneercore.block.DepositBlock;
import com.kalapath.pioneercore.block.FactoryBlock;
import com.kalapath.pioneercore.block.TerminalBlockEntity;
import com.kalapath.pioneercore.machine.MachineBlockEntity;
import com.kalapath.pioneercore.power.GeneratorBlockEntity;
import com.kalapath.pioneercore.power.PylonBlockEntity;
import com.kalapath.pioneercore.world.FactoryProgress;
import com.kalapath.pioneercore.world.Milestone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-world tests. Run them with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(PioneerCore.MOD_ID)
@PrefixGameTestTemplate(false)
public class PioneerCoreTests {
    private static final String ARENA = "arena";

    private static void place(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(FactoryBlock.FACING, facing));
    }

    private static void insert(GameTestHelper helper, BlockPos pos, Direction side, ItemStack stack) {
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), side);
        helper.assertTrue(handler != null, "no item handler at " + pos);
        helper.assertTrue(handler.insertItem(0, stack, false).getCount() < stack.getCount(), "nothing was accepted at " + pos);
    }

    private static void generator(GameTestHelper helper, BlockPos pos, int coal) {
        place(helper, pos, ModRegistry.GENERATOR.get(), Direction.NORTH);
        insert(helper, pos, Direction.UP, new ItemStack(Items.COAL, coal));
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos, Block block, String recipe) {
        place(helper, pos, block, Direction.EAST);
        MachineBlockEntity machine = helper.getBlockEntity(pos);
        machine.setRecipe(PioneerCore.id(recipe));
        helper.assertTrue(machine.recipe() != null, "recipe did not load: " + recipe);
        return machine;
    }

    @GameTest(template = ARENA)
    public static void beltTurnsCornerIntoChest(GameTestHelper helper) {
        place(helper, new BlockPos(1, 1, 1), ModRegistry.CONVEYOR.get(), Direction.EAST);
        place(helper, new BlockPos(2, 1, 1), ModRegistry.CONVEYOR.get(), Direction.SOUTH);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.CHEST);
        insert(helper, new BlockPos(1, 1, 1), Direction.WEST, new ItemStack(Items.DIAMOND));
        helper.succeedWhen(() -> helper.assertContainerContains(new BlockPos(2, 1, 2), Items.DIAMOND));
    }

    @GameTest(template = ARENA)
    public static void liftCarriesItemsUp(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            place(helper, new BlockPos(2, y, 2), ModRegistry.LIFT.get(), Direction.EAST);
        }
        helper.setBlock(new BlockPos(3, 3, 2), Blocks.CHEST);
        insert(helper, new BlockPos(2, 1, 2), Direction.WEST, new ItemStack(Items.DIAMOND));
        helper.succeedWhen(() -> helper.assertContainerContains(new BlockPos(3, 3, 2), Items.DIAMOND));
    }

    @GameTest(template = ARENA)
    public static void splitterSharesEvenly(GameTestHelper helper) {
        BlockPos splitter = new BlockPos(4, 1, 4);
        place(helper, splitter, ModRegistry.SPLITTER.get(), Direction.NORTH);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(splitter.relative(side), Blocks.BARREL);
        }
        for (int i = 0; i < 6; i++) {
            helper.runAtTickTime(2 + i * 4, () -> insert(helper, splitter, Direction.WEST, new ItemStack(Items.DIAMOND)));
        }
        helper.runAtTickTime(40, () -> {
            for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST}) {
                BarrelBlockEntity barrel = helper.getBlockEntity(splitter.relative(side));
                helper.assertTrue(barrel.countItem(Items.DIAMOND) == 2, side + " got " + barrel.countItem(Items.DIAMOND) + " of 2 items");
            }
            helper.succeed();
        });
    }

    /** The whole early game in one line: deposit, drill, belt, smelter, belt, chest. */
    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void drillFeedsSmelter(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), ModRegistry.IRON_DEPOSIT.get().defaultBlockState().setValue(DepositBlock.RICHNESS, DepositBlock.Richness.RICH));
        place(helper, new BlockPos(1, 2, 2), ModRegistry.DRILL.get(), Direction.EAST);
        place(helper, new BlockPos(2, 2, 2), ModRegistry.CONVEYOR.get(), Direction.EAST);
        machine(helper, new BlockPos(3, 2, 2), ModRegistry.SMELTER.get(), "smelter/iron_ingot");
        place(helper, new BlockPos(4, 2, 2), ModRegistry.CONVEYOR.get(), Direction.EAST);
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.CHEST);
        generator(helper, new BlockPos(3, 1, 5), 4);
        place(helper, new BlockPos(3, 1, 4), ModRegistry.PYLON.get(), Direction.NORTH);
        helper.succeedWhen(() -> helper.assertContainerContains(new BlockPos(5, 2, 2), Items.IRON_INGOT));
    }

    @GameTest(template = ARENA)
    public static void machineNeedsPower(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        MachineBlockEntity machine = machine(helper, pos, ModRegistry.FABRICATOR.get(), "fabricator/iron_rod");
        insert(helper, pos, Direction.UP, new ItemStack(Items.IRON_INGOT));
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(machine.progress() == 0, "ran without power");
            helper.succeed();
        });
    }

    /** Seven 5 kW drills on a 30 kW generator must blow the fuse; removing one and resetting must fix it. */
    @GameTest(template = ARENA)
    public static void overloadTripsFuse(GameTestHelper helper) {
        for (int x = 1; x <= 7; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), ModRegistry.COAL_DEPOSIT.get());
            place(helper, new BlockPos(x, 2, 1), ModRegistry.DRILL.get(), Direction.NORTH);
        }
        generator(helper, new BlockPos(4, 1, 5), 4);
        BlockPos pylonPos = new BlockPos(4, 1, 3);
        place(helper, pylonPos, ModRegistry.PYLON.get(), Direction.NORTH);
        PylonBlockEntity pylon = helper.getBlockEntity(pylonPos);
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(pylon.isTripped(), "35 kW on 30 kW did not trip");
            helper.destroyBlock(new BlockPos(7, 2, 1));
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(pylon.isTripped(), "fuse reset itself");
            pylon.network().resetFuse();
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(!pylon.isTripped() && pylon.network().powered(), "30 kW on 30 kW should run");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void idleGeneratorKeepsFuel(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        generator(helper, pos, 1);
        place(helper, new BlockPos(3, 1, 5), ModRegistry.PYLON.get(), Direction.NORTH);
        helper.runAtTickTime(40, () -> {
            GeneratorBlockEntity generator = helper.getBlockEntity(pos);
            helper.assertTrue(generator.contents().getFirst().getCount() == 1, "burned fuel without demand");
            helper.succeed();
        });
    }

    /** Runs in its own batch because milestone progress is shared by the whole world. */
    @GameTest(template = ARENA, batch = "progress")
    public static void milestoneUnlocksRecipes(GameTestHelper helper) {
        FactoryProgress progress = FactoryProgress.get(helper.getLevel().getServer());
        progress.setTier(0);
        BlockPos pos = new BlockPos(3, 1, 3);
        MachineBlockEntity fabricator = machine(helper, pos, ModRegistry.FABRICATOR.get(), "fabricator/bolts");
        insert(helper, pos, Direction.UP, new ItemStack(ModRegistry.IRON_ROD.get()));
        BlockPos terminalPos = new BlockPos(5, 1, 5);
        place(helper, terminalPos, ModRegistry.TERMINAL.get(), Direction.NORTH);

        helper.runAtTickTime(5, () -> {
            helper.assertTrue(fabricator.demand() == 0, "locked recipe is running");
            TerminalBlockEntity terminal = helper.getBlockEntity(terminalPos);
            for (Milestone.Goal goal : Milestone.ALL.getFirst().goals()) {
                Item item = goal.item().get();
                ItemStack rest = terminal.automation().insertItem(0, new ItemStack(item, 64), false);
                helper.assertTrue(rest.getCount() == 64 - goal.count(), "terminal took the wrong amount of " + item);
            }
            helper.assertTrue(progress.tier() == 1, "milestone did not complete");
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(fabricator.demand() > 0, "unlocked recipe does not run");
            progress.setTier(0);
            helper.succeed();
        });
    }
}
