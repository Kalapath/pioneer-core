package com.kalapath.pioneercore;

import com.kalapath.pioneercore.block.ConveyorBlock;
import com.kalapath.pioneercore.block.ConveyorBlockEntity;
import com.kalapath.pioneercore.block.DepositBlock;
import com.kalapath.pioneercore.block.LiftBlock;
import com.kalapath.pioneercore.block.SplitterBlock;
import com.kalapath.pioneercore.block.SplitterBlockEntity;
import com.kalapath.pioneercore.block.TerminalBlock;
import com.kalapath.pioneercore.block.TerminalBlockEntity;
import com.kalapath.pioneercore.item.ScannerItem;
import com.kalapath.pioneercore.machine.DrillBlock;
import com.kalapath.pioneercore.machine.DrillBlockEntity;
import com.kalapath.pioneercore.machine.MachineBlock;
import com.kalapath.pioneercore.machine.MachineBlockEntity;
import com.kalapath.pioneercore.machine.MachineMenu;
import com.kalapath.pioneercore.machine.MachineRecipe;
import com.kalapath.pioneercore.machine.MachineType;
import com.kalapath.pioneercore.power.GeneratorBlock;
import com.kalapath.pioneercore.power.GeneratorBlockEntity;
import com.kalapath.pioneercore.power.PylonBlock;
import com.kalapath.pioneercore.power.PylonBlockEntity;
import com.kalapath.pioneercore.world.DepositFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    private static final String ID = PioneerCore.MOD_ID;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    /** Creative tab contents, in registration order. */
    private static final List<DeferredItem<?>> TAB_ITEMS = new ArrayList<>();

    // --- Blocks -------------------------------------------------------------------------------

    public static final DeferredBlock<TerminalBlock> TERMINAL = block("command_terminal", TerminalBlock::new, metal());
    public static final DeferredBlock<DrillBlock> DRILL = block("deposit_drill", DrillBlock::new, metal().noOcclusion());
    public static final DeferredBlock<MachineBlock> SMELTER = block("arc_smelter", p -> new MachineBlock(MachineType.SMELTER, p), litMetal());
    public static final DeferredBlock<MachineBlock> FABRICATOR = block("fabricator", p -> new MachineBlock(MachineType.FABRICATOR, p), litMetal());
    public static final DeferredBlock<MachineBlock> ASSEMBLER = block("assembler", p -> new MachineBlock(MachineType.ASSEMBLER, p), litMetal());
    public static final DeferredBlock<GeneratorBlock> GENERATOR = block("combustion_generator", GeneratorBlock::new, litMetal());
    public static final DeferredBlock<PylonBlock> PYLON = block("power_pylon", PylonBlock::new, metal().noOcclusion());
    public static final DeferredBlock<ConveyorBlock> CONVEYOR = block("conveyor", p -> new ConveyorBlock(0.04F, p), metal().noOcclusion());
    public static final DeferredBlock<ConveyorBlock> FAST_CONVEYOR = block("fast_conveyor", p -> new ConveyorBlock(0.1F, p), metal().noOcclusion());
    public static final DeferredBlock<LiftBlock> LIFT = block("conveyor_lift", p -> new LiftBlock(0.1F, p), metal().noOcclusion());
    public static final DeferredBlock<SplitterBlock> SPLITTER = block("splitter", SplitterBlock::new, metal());

    public static final DeferredBlock<DepositBlock> IRON_DEPOSIT = block("iron_deposit", p -> new DepositBlock(() -> Items.RAW_IRON, p), rock());
    public static final DeferredBlock<DepositBlock> COPPER_DEPOSIT = block("copper_deposit", p -> new DepositBlock(() -> Items.RAW_COPPER, p), rock());
    public static final DeferredBlock<DepositBlock> COAL_DEPOSIT = block("coal_deposit", p -> new DepositBlock(() -> Items.COAL, p), rock());

    // --- Items --------------------------------------------------------------------------------

    public static final DeferredItem<ScannerItem> SCANNER = tab(ITEMS.registerItem("deposit_scanner", ScannerItem::new, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> IRON_PLATE = part("iron_plate");
    public static final DeferredItem<Item> IRON_ROD = part("iron_rod");
    public static final DeferredItem<Item> COPPER_WIRE = part("copper_wire");
    public static final DeferredItem<Item> BOLTS = part("bolts");
    public static final DeferredItem<Item> INSULATED_CABLE = part("insulated_cable");
    public static final DeferredItem<Item> BRACED_PLATE = part("braced_plate");
    public static final DeferredItem<Item> STEEL_INGOT = part("steel_ingot");
    public static final DeferredItem<Item> STEEL_BEAM = part("steel_beam");
    public static final DeferredItem<Item> DRIVE_ROTOR = part("drive_rotor");
    public static final DeferredItem<Item> COMPACT_MOTOR = part("compact_motor");
    public static final DeferredItem<Item> LOGIC_BOARD = part("logic_board");
    public static final DeferredItem<Item> GUIDANCE_UNIT = part("guidance_unit");

    // --- Block entities -----------------------------------------------------------------------

    public static final Supplier<BlockEntityType<ConveyorBlockEntity>> CONVEYOR_BE = BLOCK_ENTITIES.register("conveyor",
            () -> BlockEntityType.Builder.of(ConveyorBlockEntity::new, CONVEYOR.get(), FAST_CONVEYOR.get(), LIFT.get()).build(null));
    public static final Supplier<BlockEntityType<SplitterBlockEntity>> SPLITTER_BE = BLOCK_ENTITIES.register("splitter",
            () -> BlockEntityType.Builder.of(SplitterBlockEntity::new, SPLITTER.get()).build(null));
    public static final Supplier<BlockEntityType<MachineBlockEntity>> MACHINE_BE = BLOCK_ENTITIES.register("machine",
            () -> BlockEntityType.Builder.of(MachineBlockEntity::new, SMELTER.get(), FABRICATOR.get(), ASSEMBLER.get()).build(null));
    public static final Supplier<BlockEntityType<DrillBlockEntity>> DRILL_BE = BLOCK_ENTITIES.register("deposit_drill",
            () -> BlockEntityType.Builder.of(DrillBlockEntity::new, DRILL.get()).build(null));
    public static final Supplier<BlockEntityType<GeneratorBlockEntity>> GENERATOR_BE = BLOCK_ENTITIES.register("combustion_generator",
            () -> BlockEntityType.Builder.of(GeneratorBlockEntity::new, GENERATOR.get()).build(null));
    public static final Supplier<BlockEntityType<PylonBlockEntity>> PYLON_BE = BLOCK_ENTITIES.register("power_pylon",
            () -> BlockEntityType.Builder.of(PylonBlockEntity::new, PYLON.get()).build(null));
    public static final Supplier<BlockEntityType<TerminalBlockEntity>> TERMINAL_BE = BLOCK_ENTITIES.register("command_terminal",
            () -> BlockEntityType.Builder.of(TerminalBlockEntity::new, TERMINAL.get()).build(null));

    // --- Everything else ----------------------------------------------------------------------

    public static final Supplier<MenuType<MachineMenu>> MACHINE_MENU = MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));

    public static final Supplier<RecipeType<MachineRecipe>> MACHINING = RECIPE_TYPES.register("machining", () -> RecipeType.simple(PioneerCore.id("machining")));
    public static final Supplier<RecipeSerializer<MachineRecipe>> MACHINING_SERIALIZER = RECIPE_SERIALIZERS.register("machining", MachineRecipe.Serializer::new);

    public static final Supplier<Feature<BlockStateConfiguration>> DEPOSIT_FEATURE = FEATURES.register("deposit", () -> new DepositFeature(BlockStateConfiguration.CODEC));

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.pioneercore"))
            .icon(() -> DRILL.get().asItem().getDefaultInstance())
            .displayItems((params, output) -> TAB_ITEMS.forEach(output::accept))
            .build());

    private ModRegistry() {}

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        FEATURES.register(bus);
        TABS.register(bus);
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, properties);
        tab(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static DeferredItem<Item> part(String name) {
        return tab(ITEMS.registerSimpleItem(name));
    }

    private static <T extends Item> DeferredItem<T> tab(DeferredItem<T> item) {
        TAB_ITEMS.add(item);
        return item;
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties litMetal() {
        return metal().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 10 : 0);
    }

    /** Deposits are endless, so they can never be broken or pushed: only drilled or chipped by hand. */
    private static BlockBehaviour.Properties rock() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE).noLootTable();
    }
}
