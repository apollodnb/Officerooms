package de.officerooms.world;

import de.officerooms.core.ModSounds;
import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.room.Extras;
import de.officerooms.room.OfficePlanner;
import de.officerooms.room.Room;
import de.officerooms.special.SpecialRooms;
import de.officerooms.special.SpecialType;
import de.officerooms.special.Stories;
import de.officerooms.worldgen.OfficeChunkGenerator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 0.49.0: small things that make the place feel inhabited and wrong.
 * <ul>
 * <li>An elevator nearby sometimes arrives by itself: the chime, the doors. Nobody gets out.</li>
 * <li>The first time someone arrives, the same note waits on a lectern next to them (Orientation).</li>
 * <li>Creatures make their sound when they appear somewhere out of sight, so you hear them before you see them.</li>
 * <li>Safe rooms (the warm break room, the survivors' camp): nothing appears while you are inside one.</li>
 * </ul>
 */
public final class Liminal {

    private static final String ORIENTED = "office_rooms.oriented";
    private static final Map<UUID, Long> PENDING = new HashMap<>();
    private static final Map<UUID, Long> DOORS = new HashMap<>();
    private static final Map<UUID, BlockPos> DOOR_POS = new HashMap<>();

    private Liminal() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(Liminal::onTick);
        MinecraftForge.EVENT_BUS.addListener(Liminal::onChangeDim);
        MinecraftForge.EVENT_BUS.addListener(Liminal::onLogin);
    }

    static OfficePlanner planner(ServerLevel level) {
        if (level.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen) {
            return gen.sampler(level.getChunkSource().randomState(), level).planner();
        }
        return null;
    }

    // --- first arrival -------------------------------------------------------------------------------------------

    private static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getTo() == OfficeRoomsDimension.LEVEL_KEY && e.getEntity() instanceof ServerPlayer p && !p.getPersistentData().getBoolean(ORIENTED)) {
            PENDING.put(p.getUUID(), p.serverLevel().getGameTime() + 60);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level().dimension() == OfficeRoomsDimension.LEVEL_KEY && !p.getPersistentData().getBoolean(ORIENTED)) {
            PENDING.put(p.getUUID(), p.serverLevel().getGameTime() + 60);
        }
    }

    static final Stories.Book ORIENTATION = new Stories.Book("orientation", "Orientation", "Facilities", new String[]{
            "WELCOME TO YOUR NEW WORKPLACE\n\nYou were not expected. Please remain calm.\n\nThe building is larger than it looks. It is larger than anything.",
            "HOUSE RULES\n\n1. Keep moving.\n2. Do not follow footsteps you cannot see.\n3. If the lights go out, stand still.\n4. Drink only Almond Water.\n5. Do not wave back.",
            "Warm rooms with yellow light are safe. So are the fires the others keep. Nothing comes in there.\n\nRest, then go on.",
            "Some places here are not offices: pools, houses, a hotel, a cinema. They can be found.\n\nServer halls keep Wayfinders.\n\nGood luck.\n- Facilities"});

    private static void orient(ServerPlayer p) {
        p.getPersistentData().putBoolean(ORIENTED, true);
        ServerLevel level = p.serverLevel();
        Direction f = p.getDirection();
        BlockPos base = p.blockPosition();
        BlockPos[] tries = {base.relative(f, 2), base.relative(f.getClockWise(), 2), base.relative(f.getCounterClockWise(), 2), base.relative(f, 1),
                base.relative(f.getOpposite(), 2)};
        for (BlockPos q : tries) {
            BlockState here = level.getBlockState(q);
            if ((here.isAir() || here.canBeReplaced()) && level.getBlockState(q.above()).isAir() && level.getBlockState(q.below()).isSolid()) {
                Direction face = Direction.fromYRot(Math.toDegrees(Math.atan2(base.getZ() - q.getZ(), base.getX() - q.getX())) - 90);
                level.setBlock(q, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, face).setValue(LecternBlock.HAS_BOOK, true), 3);
                if (level.getBlockEntity(q) instanceof LecternBlockEntity le) {
                    le.setBook(de.officerooms.special.SpecialDecorator.bookStack(ORIENTATION));
                }
                return;
            }
        }
    }

    // --- the elevator that arrives by itself --------------------------------------------------------------------

    private static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        ServerLevel level = e.getServer().getLevel(OfficeRoomsDimension.LEVEL_KEY);
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            Long due = PENDING.get(p.getUUID());
            if (due != null && now >= due) {
                PENDING.remove(p.getUUID());
                orient(p);
            }
            Long d = DOORS.get(p.getUUID());
            if (d != null && now >= d) {
                DOORS.remove(p.getUUID());
                BlockPos q = DOOR_POS.remove(p.getUUID());
                if (q != null) {
                    level.playSound(null, q, ModSounds.ELEVATOR_DOORS.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
                }
            }
        }
        if (now % 200 != 11) {
            return;
        }
        OfficePlanner pl = planner(level);
        if (pl == null) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || level.random.nextFloat() > 0.12F) {
                continue;
            }
            int rx = pl.regionOf(p.getBlockX());
            int rz = pl.regionOf(p.getBlockZ());
            Extras.Region ex = pl.extras.of(rx, rz);
            int s = pl.storeyOf(p.getBlockY());
            if (ex == null || !ex.hasElevator() || !ex.isStop(s)) {
                continue;
            }
            double cx = rx * pl.regionBlocks + ex.ex0 + Extras.SIZE / 2.0;
            double cz = rz * pl.regionBlocks + ex.ez0 + Extras.SIZE / 2.0;
            double dist = Math.hypot(cx - p.getX(), cz - p.getZ());
            if (dist < 4 || dist > 28) {
                continue;
            }
            BlockPos q = BlockPos.containing(cx, pl.floorY(s) + 2, cz);
            level.playSound(null, q, ModSounds.ELEVATOR_DING.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
            DOORS.put(p.getUUID(), now + 22);
            DOOR_POS.put(p.getUUID(), q);
        }
    }

    // --- creatures you hear first -------------------------------------------------------------------------------

    private static long lastHound = -100000;

    /** Plays the creature's own sound where it appeared, loud enough to carry through a few rooms. */
    public static void herald(ServerLevel level, Mob mob) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (id == null || !id.getNamespace().equals("office_rooms")) {
            return;
        }
        if (id.getPath().equals("hound")) {                              // 0.57.0: they come and go often; not every one announces itself
            if (level.getGameTime() - lastHound < 2400 && level.getGameTime() >= lastHound || level.random.nextFloat() > 0.4F) {
                return;
            }
            lastHound = level.getGameTime();
        }
        SoundEvent s = switch (id.getPath()) {
            case "hound" -> ModSounds.HOUND_GROWL.get();
            case "smiler" -> ModSounds.SMILER_GIGGLE.get();
            case "wolfspider", "friendly_wolfspider" -> ModSounds.WOLFSPIDER_HOWL.get();
            case "skinstealer" -> ModSounds.SKINSTEALER_AMBIENT.get();
            case "aranea_membri" -> ModSounds.ARANEA_SCREECH.get();
            case "mascot" -> ModSounds.MASCOT_GIGGLE.get();
            default -> ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("office_rooms", "entity." + id.getPath() + ".ambient"));
        };
        if (s != null) {
            level.playSound(null, mob.getX(), mob.getY() + 1, mob.getZ(), s, SoundSource.HOSTILE, 2.6F, 0.8F + level.random.nextFloat() * 0.15F);
        }
    }

    // --- safe rooms ---------------------------------------------------------------------------------------------

    /** Whether (x, y, z) lies in a safe room (warm break room or survivors' camp). */
    public static boolean safeAt(OfficePlanner p, int x, int y, int z) {
        Room r = de.officerooms.room.Zones.roomAt(p, x, y, z);
        if (r == null) {
            return false;
        }
        SpecialType t = SpecialRooms.of(p, p.regionOf(x), p.regionOf(z), r);
        return t == SpecialType.SAFE_ROOM || t == SpecialType.SURVIVOR_CAMP;
    }
}
