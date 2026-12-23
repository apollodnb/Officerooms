package de.officerooms.megastructure;

import de.officerooms.OfficeRooms;
import de.officerooms.block.ModBlocks;
import de.officerooms.block.SecurityDoorBlock;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.room.OfficePlanner;
import de.officerooms.special.SpecialDecorator;
import de.officerooms.special.Stories;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * 0.51.0: fittings of the Deep End: the warning at the well in the Poolrooms, the sign at the drained pool with the
 * stairs, the filtration room (security door level 3, the artifact, machinery, the last note), lecterns with the notes
 * of the construction crew and crates with rare loot on the ledges.
 */
public final class DeepEndDecorator {

    private static final Direction[] DIR = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    private DeepEndDecorator() {
    }

    public static void decorate(OfficePlanner p, WorldGenLevel level, ChunkAccess chunk) {
        int bx = chunk.getPos().getMinBlockX();
        int bz = chunk.getPos().getMinBlockZ();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        Poolrooms.Site ps = p.pools.site(rx, rz);
        if (ps == null || ps.deep == null) {
            return;
        }
        DeepEnd.Site s = ps.deep;
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        try {
            int hall = ps.yBase + Poolrooms.FLOOR + 1;
            standing(level, chunk, new BlockPos(baseX + ps.wellX - 1, hall, baseZ + ps.wellZ - 1), 6, "DEEP END", "NO DIVING", "", "Do not swim down");
            standing(level, chunk, new BlockPos(baseX + ps.wellX + 6, hall, baseZ + ps.wellZ + 6), 14, "DEEP END", "NO DIVING", "", "Do not swim down");
            standing(level, chunk, new BlockPos(baseX + ps.exitX + 3, hall, baseZ + ps.exitZ + 3), 10, "MAINTENANCE", "STAIRWAY", "", "Keep clear");
            int walk = s.yBase + DeepEnd.WALK;
            if (s.vault != null) {
                int dx = baseX + s.doorX;
                int dz = baseZ + s.doorZ;
                if (in(chunk, dx, dz)) {
                    var lower = ModBlocks.SECURITY_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH)
                            .setValue(SecurityDoorBlock.LEVEL, 3);
                    level.setBlock(new BlockPos(dx, walk, dz), lower, 2);
                    level.setBlock(new BlockPos(dx, walk + 1, dz), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
                }
                if (in(chunk, dx - 1, dz + 1)) {
                    MegaDecorator.sign(level, new BlockPos(dx - 1, walk + 1, dz + 1), Direction.SOUTH, "FILTRATION", "STAFF ONLY", "Level 3", "card required");
                }
                int x0 = baseX + s.vault[0] + 1, z0 = baseZ + s.vault[1] + 1, x1 = baseX + s.vault[2] - 1, z1 = baseZ + s.vault[3] - 1;
                chest(p, level, chunk, new BlockPos(x1, walk, z0), Direction.WEST, "deep_end_vault");
                chest(p, level, chunk, new BlockPos(x0, walk, z0), Direction.EAST, "deep_end_crate");
                lectern(level, chunk, new BlockPos(x1, walk, z1), Direction.WEST, 3);
                for (int x = x0 + 1; x <= x1 - 1; x++) {                      // the filters along the back wall
                    if (in(chunk, x, z0)) {
                        level.setBlock(new BlockPos(x, walk, z0), LightsOutBlocks.state(x % 2 == 0 ? LightsOut.Part.MACHINE : LightsOut.Part.TANK), 2);
                        level.setBlock(new BlockPos(x, walk + 1, z0), LightsOutBlocks.state(x % 3 == 0 ? LightsOut.Part.GAUGES : LightsOut.Part.PIPES), 2);
                    }
                }
            }
            for (DeepEnd.Spot n : s.notes) {
                lectern(level, chunk, new BlockPos(baseX + n.lx(), walk, baseZ + n.lz()), DIR[n.facing() & 3], n.index());
            }
            for (DeepEnd.Spot c : s.crates) {
                chest(p, level, chunk, new BlockPos(baseX + c.lx(), walk, baseZ + c.lz()), DIR[c.facing() & 3], "deep_end_crate");
            }
        } catch (RuntimeException ex) {
            OfficeRooms.LOGGER.warn("Deep End: decoration failed in chunk {}: {}", chunk.getPos(), ex.toString());
        }
    }

    private static boolean in(ChunkAccess c, int x, int z) {
        return (x >> 4) == c.getPos().x && (z >> 4) == c.getPos().z;
    }

    private static void chest(OfficePlanner p, WorldGenLevel level, ChunkAccess chunk, BlockPos pos, Direction f, String table) {
        if (!in(chunk, pos.getX(), pos.getZ())) {
            return;
        }
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, f), 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be) {
            be.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "chests/" + table)), p.seed ^ pos.asLong());
        }
    }

    private static void lectern(WorldGenLevel level, ChunkAccess chunk, BlockPos pos, Direction f, int index) {
        if (!in(chunk, pos.getX(), pos.getZ())) {
            return;
        }
        level.setBlock(pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, f).setValue(LecternBlock.HAS_BOOK, true), 2);
        if (level.getBlockEntity(pos) instanceof LecternBlockEntity le) {
            le.setBook(SpecialDecorator.bookStack(Stories.DEEP[Math.floorMod(index, Stories.DEEP.length)]));
        }
    }

    private static void standing(WorldGenLevel level, ChunkAccess chunk, BlockPos pos, int rotation, String... lines) {
        if (!in(chunk, pos.getX(), pos.getZ()) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isSolid()) {
            return;
        }
        level.setBlock(pos, Blocks.DARK_OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation), 2);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sb) {
            SignText t = new SignText();
            for (int i = 0; i < 4 && i < lines.length; i++) {
                t = t.setMessage(i, Component.literal(lines[i]));
            }
            CompoundTag tag = sb.saveWithoutMetadata(level.registryAccess());
            SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, t).result().ifPresent(n -> tag.put("front_text", n));
            sb.loadWithComponents(tag, level.registryAccess());
        }
    }
}
