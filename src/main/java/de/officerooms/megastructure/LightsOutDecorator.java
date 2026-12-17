package de.officerooms.megastructure;

import de.officerooms.OfficeRooms;
import de.officerooms.block.ModBlocks;
import de.officerooms.block.SecurityDoorBlock;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.room.OfficePlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * 0.45.0: fittings of Lights Out: the works signs at the four gates, loudspeaker horns, the vault (security door level 2,
 * the chest with the breaker handle), the loudspeaker console upstairs in the shift office and a few chests.
 */
public final class LightsOutDecorator {

    private LightsOutDecorator() {
    }

    public static void decorate(OfficePlanner pl, LightsOut.Site s, WorldGenLevel level, ChunkAccess chunk) {
        int bx = s.rx * pl.regionBlocks;
        int bz = s.rz * pl.regionBlocks;
        try {
            signs(s, level, chunk, bx, bz);
            office(pl, s, level, chunk, bx, bz);
            warehouses(pl, s, level, chunk, bx, bz);
        } catch (RuntimeException ex) {
            OfficeRooms.LOGGER.warn("Lights Out: decoration failed in chunk {}: {}", chunk.getPos(), ex.toString());
        }
    }

    private static boolean in(ChunkAccess c, int x, int z) {
        return (x >> 4) == c.getPos().x && (z >> 4) == c.getPos().z;
    }

    static void chest(OfficePlanner p, WorldGenLevel level, BlockPos pos, Direction facing, String table) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be) {
            be.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "chests/" + table)), p.seed ^ pos.asLong());
        }
    }

    /**
     * The 4 x 2 works sign on the walkway side of the fence, just before each gate (along coordinate 70..73), and a
     * loudspeaker horn over each gate on the yard side.
     */
    private static void signs(LightsOut.Site s, WorldGenLevel level, ChunkAccess chunk, int bx, int bz) {
        int y = s.yBase;
        // side: {fixed coordinate of the sign cells, front direction, along x?}
        Object[][] sides = {{8, Direction.WEST, false}, {152, Direction.EAST, false}, {8, Direction.NORTH, true}, {152, Direction.SOUTH, true}};
        for (Object[] sd : sides) {
            int fixed = (Integer) sd[0];
            Direction front = (Direction) sd[1];
            boolean alongX = (Boolean) sd[2];
            Direction right = front.getOpposite().getClockWise();         // the reader faces the sign: left to right
            int step = alongX ? right.getStepX() : right.getStepZ();
            for (int k = 0; k < 4; k++) {
                int along = step > 0 ? 70 + k : 73 - k;
                int x = bx + (alongX ? along : fixed);
                int z = bz + (alongX ? fixed : along);
                if (!in(chunk, x, z)) {
                    continue;
                }
                level.setBlock(new BlockPos(x, y + 3, z), LightsOutBlocks.sign(k, front), 2);
                level.setBlock(new BlockPos(x, y + 2, z), LightsOutBlocks.sign(4 + k, front), 2);
            }
            // horn above the gate, yard side, pointing into the yard
            int hx = bx + (alongX ? 79 : (fixed == 8 ? 10 : 150));
            int hz = bz + (alongX ? (fixed == 8 ? 10 : 150) : 79);
            if (in(chunk, hx, hz)) {
                level.setBlock(new BlockPos(hx, y + 7, hz), LightsOutBlocks.HORN.get().defaultBlockState()
                        .setValue(de.officerooms.block.DecorBlock.FACING, front.getOpposite()), 2);
            }
        }
    }

    private static void office(OfficePlanner p, LightsOut.Site s, WorldGenLevel level, ChunkAccess chunk, int bx, int bz) {
        int y = s.yBase + 1;
        int dx = bx + LightsOut.VAULT_DOOR_X;
        int dz = bz + LightsOut.VAULT_DOOR_Z;
        if (in(chunk, dx, dz)) {
            var lower = ModBlocks.SECURITY_DOOR.get().defaultBlockState()
                    .setValue(DoorBlock.FACING, Direction.WEST)
                    .setValue(SecurityDoorBlock.LEVEL, 2);
            level.setBlock(new BlockPos(dx, y, dz), lower, 2);
            level.setBlock(new BlockPos(dx, y + 1, dz), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        }
        if (in(chunk, dx - 1, dz + 1)) {
            MegaDecorator.sign(level, new BlockPos(dx - 1, y + 1, dz + 1), Direction.WEST, "WAGES OFFICE", "LEVEL 2", "Access card", "required");
        }
        int cx = bx + LightsOut.VAULT1 - 1;
        int cz = bz + LightsOut.VAULT1 - 1;
        if (in(chunk, cx, cz)) {
            chest(p, level, new BlockPos(cx, y, cz), Direction.WEST, "lights_out_vault");
            OfficeRooms.LOGGER.debug("Lights Out vault at {} {} {}", cx, y, cz);
        }
        if (in(chunk, cx, cz - 3)) {
            chest(p, level, new BlockPos(cx, y, cz - 3), Direction.WEST, "lights_out_supplies");
        }
        // upstairs: the loudspeaker console in the middle of the north side, the switchboard, the shift rules
        int uy = s.yBase + LightsOut.OFFICE_UP + 1;
        for (int k = -1; k <= 1; k++) {
            int x = bx + 80 + k;
            int z = bz + 68;
            if (in(chunk, x, z)) {
                level.setBlock(new BlockPos(x, uy, z), LightsOutBlocks.CONSOLE.get().defaultBlockState()
                        .setValue(de.officerooms.block.DecorBlock.FACING, Direction.SOUTH), 2);
            }
        }
        for (int k = 0; k < 4; k++) {
            int x = bx + 86 + k;
            int z = bz + 67;
            if (in(chunk, x, z)) {
                level.setBlock(new BlockPos(x, uy, z), LightsOutBlocks.SWITCHBOARD.get().defaultBlockState()
                        .setValue(de.officerooms.block.DecorBlock.FACING, Direction.SOUTH), 2);
                level.setBlock(new BlockPos(x, uy + 1, z), LightsOutBlocks.SWITCHBOARD.get().defaultBlockState()
                        .setValue(de.officerooms.block.DecorBlock.FACING, Direction.SOUTH), 2);
            }
        }
        if (in(chunk, bx + 78, bz + 67)) {
            MegaDecorator.sign(level, new BlockPos(bx + 78, uy + 1, bz + 67), Direction.SOUTH, "GO: work", "WAIT: freeze", "STOP: lights out", "nobody moves");
        }
        if (in(chunk, bx + 72, bz + 67)) {
            chest(p, level, new BlockPos(bx + 72, uy, bz + 67), Direction.SOUTH, "lights_out_office");
        }
        if (in(chunk, bx + 92, bz + 72)) {
            chest(p, level, new BlockPos(bx + 92, y, bz + 72), Direction.WEST, "lights_out_office");
        }
        // horns on the roof, one per direction
        int ry = s.yBase + LightsOut.OFFICE_ROOF + 1;
        int[][] horns = {{80, 67, 2}, {80, 93, 0}, {67, 80, 1}, {93, 80, 3}};      // facing: 0 south, 1 west, 2 north, 3 east
        Direction[] dirs = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
        for (int[] h : horns) {
            if (in(chunk, bx + h[0], bz + h[1])) {
                level.setBlock(new BlockPos(bx + h[0], ry, bz + h[1]), LightsOutBlocks.HORN.get().defaultBlockState()
                        .setValue(de.officerooms.block.DecorBlock.FACING, dirs[h[2]]), 2);
            }
        }
    }

    /** A few chests on the racks of the warehouses. */
    private static void warehouses(OfficePlanner p, LightsOut.Site s, WorldGenLevel level, ChunkAccess chunk, int bx, int bz) {
        for (int q = 0; q < 4; q++) {
            if (s.quarter(q) != LightsOut.WAREHOUSE) {
                continue;
            }
            for (int k = 0; k < 6; k++) {
                int a = 5 + (int) (s.h(0xB040, q, k) * 34);
                int b = 4 + 6 * (int) (s.h(0xB041, q, k) * 6) + 4;
                if (a % 4 == 0) {
                    a++;
                }
                if (a >= 17 && a <= 24) {
                    a = 25;
                }
                int mx = LightsOut.Site.SHED0 + a;
                int mz = LightsOut.Site.SHED0 + b;
                if (s.cave) {                                          // 0.46.0: crates in front of the machines
                    mx = LightsOut.Site.MACHINE_X[(int) (s.h(0xB042, q, k) * 4)];
                    mz = LightsOut.Site.MACHINE_Z[(int) (s.h(0xB043, q, k) * 4)] + 3;
                }
                int lx = (q & 1) == 0 ? mx : 160 - mx;
                int lz = (q & 2) == 0 ? mz : 160 - mz;
                int x = bx + lx;
                int z = bz + lz;
                if (!in(chunk, x, z)) {
                    continue;
                }
                BlockPos pos = new BlockPos(x, s.yBase + 1, z);
                chest(p, level, pos, Direction.NORTH, "lights_out_crate");
            }
        }
    }
}
