package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.sea.ShipBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 0.45.0: blocks of Lights Out (own designs, drawn in {@code tools/gen_0450.py}); the rest of the yard is vanilla. */
public final class LightsOutBlocks {

    private LightsOutBlocks() {
    }

    public static final List<String> NAMES = new ArrayList<>();

    /** One tile of the 4 x 2 works sign at the gates (part 0..3 top row left to right, 4..7 bottom row). */
    public static class SignPart extends CinemaBlocks.Turned {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);

        public SignPart(Properties p) {
            super(p, 0, 0, 14, 16, 16, 16);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART);
        }
    }

    static BlockBehaviour.Properties props(MapColor c, SoundType st, float hard, int light) {
        return Block.Properties.of().mapColor(c).strength(hard, hard * 4).sound(st).lightLevel(s -> light);
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        NAMES.add(name);
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    /** Floodlight: goes out at STOP. */
    public static final DeferredHolder<Block, Block> FLOODLIGHT = reg("lights_out_floodlight",
            () -> new ShipBlocks.Lamp(props(MapColor.SNOW, SoundType.METAL, 2F, 0).lightLevel(s -> s.getValue(ShipBlocks.Lamp.LIT) ? 15 : 0)));
    /** Caged light of the covered walkway: never goes out. */
    public static final DeferredHolder<Block, Block> CAGE_LIGHT = reg("lights_out_cage_light",
            () -> new Block(props(MapColor.COLOR_YELLOW, SoundType.METAL, 2F, 12)));
    public static final DeferredHolder<Block, Block> SIGN = reg("lights_out_sign",
            () -> new SignPart(props(MapColor.COLOR_YELLOW, SoundType.METAL, 3F, 0).noOcclusion()));
    public static final DeferredHolder<Block, Block> HORN = reg("lights_out_horn",
            () -> new CinemaBlocks.Turned(props(MapColor.COLOR_GRAY, SoundType.METAL, 2F, 0).noOcclusion(), 3, 2, 0, 13, 14, 12));
    public static final DeferredHolder<Block, Block> CONSOLE = reg("lights_out_console",
            () -> new CinemaBlocks.Turned(props(MapColor.COLOR_GRAY, SoundType.METAL, 2F, 3).noOcclusion(), 0, 0, 2, 16, 14, 16));
    public static final DeferredHolder<Block, Block> SWITCHBOARD = reg("lights_out_switchboard",
            () -> new CinemaBlocks.Turned(props(MapColor.COLOR_GRAY, SoundType.METAL, 3F, 2).noOcclusion(), 0, 0, 10, 16, 16, 16));

    // --- 0.46.0: the cavern ---------------------------------------------------------------------------------------------
    /** Red working light of the cavern: dim red at GO and WAIT, out at STOP. */
    public static final DeferredHolder<Block, Block> RED_LAMP = reg("lights_out_red_lamp",
            () -> new ShipBlocks.Lamp(props(MapColor.COLOR_RED, SoundType.METAL, 2F, 0).lightLevel(s -> s.getValue(ShipBlocks.Lamp.LIT) ? 7 : 0)));
    /** Dim caged light of the walkway in the cavern (never goes out). */
    public static final DeferredHolder<Block, Block> DIM_CAGE = reg("lights_out_dim_cage", () -> new Block(props(MapColor.COLOR_ORANGE, SoundType.METAL, 2F, 8)));
    public static final DeferredHolder<Block, Block> MACHINE = reg("lights_out_machine", () -> new Block(props(MapColor.COLOR_GRAY, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> VENT = reg("lights_out_vent", () -> new Block(props(MapColor.COLOR_GRAY, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> GAUGES = reg("lights_out_gauges", () -> new Block(props(MapColor.COLOR_GRAY, SoundType.METAL, 4F, 1)));
    public static final DeferredHolder<Block, Block> CONVEYOR = reg("lights_out_conveyor",
            () -> new DecorBlock(props(MapColor.COLOR_BLACK, SoundType.METAL, 3F, 0).noOcclusion(), Block.box(0, 0, 0, 16, 11, 16)));
    public static final DeferredHolder<Block, Block> TANK = reg("lights_out_tank", () -> new Block(props(MapColor.COLOR_LIGHT_GRAY, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> TANK_BAND = reg("lights_out_tank_band", () -> new Block(props(MapColor.COLOR_YELLOW, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> CONT_RED = reg("lights_out_container_red", () -> new Block(props(MapColor.COLOR_RED, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> CONT_BLUE = reg("lights_out_container_blue", () -> new Block(props(MapColor.COLOR_BLUE, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> CONT_GREEN = reg("lights_out_container_green", () -> new Block(props(MapColor.COLOR_GREEN, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> CONT_ORANGE = reg("lights_out_container_orange", () -> new Block(props(MapColor.COLOR_ORANGE, SoundType.METAL, 4F, 0)));
    public static final DeferredHolder<Block, Block> CONT_GRAY = reg("lights_out_container_gray", () -> new Block(props(MapColor.COLOR_GRAY, SoundType.METAL, 4F, 0)));

    public static void init() {
    }

    /** 0.46.0: block of a part in the cavern (cave = true) or the old yard. */
    public static BlockState state(LightsOut.Part part, boolean cave) {
        if (!cave) {
            return state(part);
        }
        return switch (part) {
            case SOLID, VOID_CEIL, RING, CAVE_SOLID -> Blocks.DEEPSLATE.defaultBlockState();
            case LAMP -> RED_LAMP.get().defaultBlockState();
            case PERIM_LAMP -> DIM_CAGE.get().defaultBlockState();
            case PERIM_CEIL -> ShipBlocks.STEEL_FRAME.get().defaultBlockState();
            case CONT_RED -> CONT_RED.get().defaultBlockState();
            case CONT_BLUE -> CONT_BLUE.get().defaultBlockState();
            case CONT_GREEN -> CONT_GREEN.get().defaultBlockState();
            case CONT_ORANGE -> CONT_ORANGE.get().defaultBlockState();
            case CONT_GRAY -> CONT_GRAY.get().defaultBlockState();
            case TANK -> TANK.get().defaultBlockState();
            case BUILDING_FLOOR -> ModBlocks.INDUSTRIAL_FLOOR.get().defaultBlockState();
            case STEEL, POLE -> MACHINE.get().defaultBlockState();
            default -> state(part);
        };
    }

    public static BlockState sign(int part, Direction front) {
        return SIGN.get().defaultBlockState().setValue(DecorBlock.FACING, front).setValue(SignPart.PART, part);
    }

    public static BlockState state(LightsOut.Part part) {
        return switch (part) {
            case AIR, OFFICE -> Blocks.AIR.defaultBlockState();
            case RING -> Blocks.SMOOTH_STONE.defaultBlockState();
            case SOLID -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case PERIM_FLOOR -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            case PERIM_CEIL -> Blocks.GRAY_CONCRETE.defaultBlockState();
            case PERIM_LAMP -> CAGE_LIGHT.get().defaultBlockState();
            case FENCE -> Blocks.IRON_BARS.defaultBlockState();
            case ASPHALT -> Blocks.GRAY_CONCRETE.defaultBlockState();
            case LINE -> Blocks.YELLOW_CONCRETE.defaultBlockState();
            case LOT -> Blocks.ANDESITE.defaultBlockState();
            case CRACK -> Blocks.TUFF.defaultBlockState();
            case VOID_CEIL -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case POLE -> Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            case LAMP -> FLOODLIGHT.get().defaultBlockState();
            case BRICK -> Blocks.BRICKS.defaultBlockState();
            case BUILDING_FLOOR -> Blocks.SMOOTH_STONE.defaultBlockState();
            case WINDOW -> Blocks.TINTED_GLASS.defaultBlockState();
            case STAIRS -> Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            case VAULT_WALL -> ModBlocks.SECURITY_WALL.get().defaultBlockState();
            case SHED_WALL -> Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
            case SHED_ROOF -> Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
            case SHED_FLOOR -> Blocks.SMOOTH_STONE.defaultBlockState();
            case CRATE -> Blocks.BARREL.defaultBlockState();
            case RACK -> Blocks.DARK_OAK_FENCE.defaultBlockState();
            case SHELF -> Blocks.SPRUCE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                    net.minecraft.world.level.block.state.properties.SlabType.TOP);
            case CONT_RED -> Blocks.RED_TERRACOTTA.defaultBlockState();
            case CONT_BLUE -> Blocks.BLUE_TERRACOTTA.defaultBlockState();
            case CONT_GREEN -> Blocks.GREEN_TERRACOTTA.defaultBlockState();
            case CONT_ORANGE -> Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            case CONT_GRAY -> Blocks.CYAN_TERRACOTTA.defaultBlockState();
            case TANK -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
            case PIPE -> Blocks.WAXED_EXPOSED_COPPER.defaultBlockState();
            case ROCK, CAVE_SOLID -> Blocks.DEEPSLATE.defaultBlockState();
            case ROCK_DARK -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            case ROCK_TUFF -> Blocks.TUFF.defaultBlockState();
            case RUBBLE -> Blocks.GRAVEL.defaultBlockState();
            case PUDDLE -> Blocks.WATER.defaultBlockState();
            case PLATE -> ModBlocks.INDUSTRIAL_FLOOR.get().defaultBlockState();
            case HAZARD -> de.officerooms.outpost.OutpostBlocks.HAZARD_FLOOR.get().defaultBlockState();
            case MACHINE -> MACHINE.get().defaultBlockState();
            case VENT -> VENT.get().defaultBlockState();
            case GAUGES -> GAUGES.get().defaultBlockState();
            case CONVEYOR -> CONVEYOR.get().defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH);
            case TANK_BAND -> TANK_BAND.get().defaultBlockState();
            case CATWALK -> ModBlocks.GRATE.get().defaultBlockState();
            case RAILING -> Blocks.IRON_BARS.defaultBlockState();
            case STEEL -> ShipBlocks.STEEL_FRAME.get().defaultBlockState();
            case PIPES -> ShipBlocks.PIPES.get().defaultBlockState();
            case CHAIN -> Blocks.CHAIN.defaultBlockState();
        };
    }

    /** Iron bars of the fence, joined along the fence line. */
    public static BlockState fence(boolean alongX) {
        BlockState b = Blocks.IRON_BARS.defaultBlockState();
        return alongX ? b.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true)
                : b.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
    }
}
