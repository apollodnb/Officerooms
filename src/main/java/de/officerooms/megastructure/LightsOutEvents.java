package de.officerooms.megastructure;

import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsConfig;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.entity.Flayed;
import de.officerooms.entity.ModEntities;
import de.officerooms.room.OfficePlanner;
import de.officerooms.sea.ShipBlocks;
import de.officerooms.worldgen.OfficeChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 0.45.0: the rules of Lights Out. One cycle for the whole dimension: GO (lights on), WAIT (the warning), STOP (every lamp
 * of the yard goes out). At STOP the Flayed come out of the dark. Anyone in the yard who moves or holds anything that
 * shines after the first second and a half is "found": the Flayed go for them, and their hit kills. The covered walkway
 * outside the fence is safe. At GO the Flayed are gone again.
 */
public final class LightsOutEvents {

    public static final String TAG = OfficeRoomsIds.MOD_ID + ".lights_out";
    public static final TagKey<Item> LIGHTS = TagKey.create(Registries.ITEM, new ResourceLocation(OfficeRoomsIds.MOD_ID, "lights_out_light"));

    public enum Phase { GO, WAIT, STOP }

    private static final int GRACE = 30;
    private static final double MOVE_LIMIT = 0.35;

    private static Phase phase = Phase.GO;
    private static long phaseStart = -1;
    private static long phaseEnd = -1;
    /** Players found during the current STOP. */
    private static final Set<UUID> FOUND = new HashSet<>();
    /** Where each watched player stood when the grace period ended. */
    private static final Map<UUID, Vec3> ANCHOR = new HashMap<>();
    /** Light blocks placed where a player holds a light during STOP. */
    private static final Map<UUID, BlockPos> HELD = new HashMap<>();
    /** Lamp state last applied per site (key = region). */
    private static final Map<Long, Boolean> APPLIED = new HashMap<>();

    private LightsOutEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(LightsOutEvents::onLevelTick);
    }

    public static Phase phase() {
        return phase;
    }

    public static int secondsLeft(ServerLevel level) {
        return (int) Math.max(0, (phaseEnd - level.getGameTime() + 19) / 20);
    }

    /** Whether a Lights Out Flayed may go for this entity (only players found during STOP). */
    public static boolean hunts(Entity flayed, LivingEntity target) {
        return phase == Phase.STOP && target instanceof ServerPlayer p && FOUND.contains(p.getUUID());
    }

    /** Test command: jump to a phase now. */
    public static void force(ServerLevel level, Phase p) {
        enter(level, planner(level), p, level.getGameTime());
    }

    private static OfficePlanner planner(ServerLevel level) {
        if (level.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen) {
            return gen.sampler(level.getChunkSource().randomState(), level).planner();
        }
        return null;
    }

    private static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level) || level.dimension() != OfficeRoomsDimension.LEVEL_KEY) {
            return;
        }
        OfficePlanner p = planner(level);
        if (p == null || !p.cfg.v4()) {
            return;
        }
        long now = level.getGameTime();
        if (phaseEnd < 0) {
            phaseStart = now;
            phaseEnd = now + goTicks(level);
        }
        if (now >= phaseEnd) {
            enter(level, p, phase == Phase.GO ? Phase.WAIT : phase == Phase.WAIT ? Phase.STOP : Phase.GO, now);
        }
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer pl : level.players()) {
            if (!pl.isSpectator() && p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ()) != null) {
                inside.add(pl);
            }
        }
        if (now % 20 == 0) {
            for (ServerPlayer pl : inside) {
                countdown(level, pl);
            }
        }
        if (now % 40 == 13) {
            onlyFlayed(level, p, inside);
        }
        if (now % 100 == 7) {
            syncLamps(level, p, inside, false);
        }
        if (phase == Phase.STOP) {
            watch(level, p, inside, now);
        }
    }

    private static int goTicks(ServerLevel level) {
        int lo = OfficeRoomsConfig.LIGHTS_OUT_GO_MIN.get();
        int hi = Math.max(lo, OfficeRoomsConfig.LIGHTS_OUT_GO_MAX.get());
        return 20 * (lo + level.random.nextInt(hi - lo + 1));
    }

    private static void enter(ServerLevel level, OfficePlanner p, Phase next, long now) {
        if (phase == Phase.STOP && next == Phase.GO && p != null) {               // survived a STOP in the yard without being found
            for (ServerPlayer pl : level.players()) {
                LightsOut.Site s = p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ());
                if (s != null && pl.isAlive() && !pl.isSpectator() && !pl.isCreative() && !FOUND.contains(pl.getUUID())
                        && ANCHOR.containsKey(pl.getUUID())
                        && LightsOut.Site.yard(pl.getBlockX() - s.rx * p.regionBlocks, pl.getBlockZ() - s.rz * p.regionBlocks)) {
                    de.officerooms.quest.Milestones.grant(pl, "lights_out_survived");
                }
            }
        }
        phase = next;
        phaseStart = now;
        phaseEnd = now + switch (next) {
            case GO -> goTicks(level);
            case WAIT -> 20 * OfficeRoomsConfig.LIGHTS_OUT_WAIT.get();
            case STOP -> 20 * OfficeRoomsConfig.LIGHTS_OUT_STOP.get();
        };
        FOUND.clear();
        ANCHOR.clear();
        clearHeld(level);
        if (p == null) {
            return;
        }
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer pl : level.players()) {
            if (!pl.isSpectator() && p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ()) != null) {
                inside.add(pl);
                announce(pl, next);
            }
        }
        if (next == Phase.GO) {
            for (Entity f : level.getEntities(ModEntities.FLAYED.get(), e -> e.getTags().contains(TAG))) {
                level.playSound(null, f.blockPosition(), ModSounds.FLAYED_TEAR.get(), SoundSource.HOSTILE, 1.0F, 0.6F);
                f.discard();
            }
        }
        syncLamps(level, p, inside, true);
        if (next == Phase.STOP) {
            Set<LightsOut.Site> sites = new HashSet<>();
            for (ServerPlayer pl : inside) {
                sites.add(p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ()));
            }
            for (LightsOut.Site s : sites) {
                for (int k = 0; k < OfficeRoomsConfig.LIGHTS_OUT_FLAYED.get(); k++) {
                    spawnFlayed(level, p, s, null, 20, 70);
                }
            }
        }
    }

    /** 0.46.0: only the Flayed of the loudspeakers live in Lights Out; every other creature that wanders in is gone. */
    private static void onlyFlayed(ServerLevel level, OfficePlanner p, List<ServerPlayer> inside) {
        Set<LightsOut.Site> sites = new HashSet<>();
        for (ServerPlayer pl : inside) {
            sites.add(p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ()));
        }
        for (LightsOut.Site s : sites) {
            int bx = s.rx * p.regionBlocks;
            int bz = s.rz * p.regionBlocks;
            net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(bx + 1, s.yBase, bz + 1, bx + p.regionBlocks, s.yBase + s.h, bz + p.regionBlocks);
            for (net.minecraft.world.entity.Mob m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box,
                    e -> e instanceof net.minecraft.world.entity.monster.Enemy && !e.getTags().contains(TAG))) {
                m.discard();
            }
        }
    }

    /** 0.46.0: the Flayed of the loudspeakers are much stronger than the ones in the offices. */
    static void empower(Flayed f) {
        var hp = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(400);
            f.setHealth(400);
        }
        var sp = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (sp != null) {
            sp.setBaseValue(sp.getBaseValue() * 1.5);
        }
        var kb = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.setBaseValue(1.0);
        }
        var ar = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        if (ar != null) {
            ar.setBaseValue(20);
        }
    }

    // --- lamps -----------------------------------------------------------------------------------------------------------

    private static void syncLamps(ServerLevel level, OfficePlanner p, List<ServerPlayer> inside, boolean force) {
        boolean lit = phase != Phase.STOP;
        Set<LightsOut.Site> sites = new HashSet<>();
        for (ServerPlayer pl : inside) {
            sites.add(p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ()));
        }
        for (LightsOut.Site s : sites) {
            long key = ((long) s.rx << 32) ^ (s.rz & 0xFFFFFFFFL);
            if (!force && Boolean.valueOf(lit).equals(APPLIED.get(key)) && level.getGameTime() % 400 != 7) {
                continue;
            }
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int[] l : s.lamps(p.regionBlocks)) {
                m.set(l[0], l[1], l[2]);
                if (!level.isLoaded(m)) {
                    continue;
                }
                BlockState st = level.getBlockState(m);
                if ((st.is(LightsOutBlocks.FLOODLIGHT.get()) || st.is(LightsOutBlocks.RED_LAMP.get())) && st.getValue(ShipBlocks.Lamp.LIT) != lit) {
                    level.setBlock(m, st.setValue(ShipBlocks.Lamp.LIT, lit), 2);
                }
            }
            APPLIED.put(key, lit);
        }
    }

    // --- announcements -------------------------------------------------------------------------------------------------

    private static void announce(ServerPlayer pl, Phase next) {
        Component title;
        Component sub;
        SoundEvent sound;
        switch (next) {
            case GO -> {
                title = Component.literal("GO").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                sub = Component.literal("Lights on. Keep working.").withStyle(ChatFormatting.GRAY);
                sound = ModSounds.LIGHTS_OUT_GO.get();
            }
            case WAIT -> {
                title = Component.literal("WAIT").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
                sub = Component.literal("Stand still. Put your light away.").withStyle(ChatFormatting.GRAY);
                sound = ModSounds.LIGHTS_OUT_WAIT.get();
            }
            default -> {
                title = Component.literal("STOP").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
                sub = Component.literal("Lights out. Nobody moves.").withStyle(ChatFormatting.RED);
                sound = ModSounds.LIGHTS_OUT_STOP.get();
            }
        }
        pl.connection.send(new ClientboundSetTitlesAnimationPacket(4, 30, 10));
        pl.connection.send(new ClientboundSetTitleTextPacket(title));
        pl.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        pl.playNotifySound(sound, SoundSource.AMBIENT, 1.0F, 1.0F);
        if (next != Phase.WAIT) {
            pl.playNotifySound(ModSounds.LIGHTS_OUT_SWITCH.get(), SoundSource.BLOCKS, 0.9F, next == Phase.STOP ? 0.8F : 1.0F);
        }
    }

    private static void countdown(ServerLevel level, ServerPlayer pl) {
        if (phase == Phase.GO) {
            return;
        }
        int s = secondsLeft(level);
        Component c = phase == Phase.WAIT
                ? Component.literal("WAIT  -  lights out in " + s).withStyle(ChatFormatting.GOLD)
                : FOUND.contains(pl.getUUID())
                ? Component.literal("FOUND  -  " + s).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                : Component.literal("STOP  -  " + s).withStyle(ChatFormatting.RED);
        pl.displayClientMessage(c, true);
    }

    // --- the watch during STOP -----------------------------------------------------------------------------------------

    /** Whether the player holds something that shines in either hand. */
    public static boolean holdsLight(ServerPlayer pl) {
        return shines(pl.getMainHandItem()) || shines(pl.getOffhandItem());
    }

    private static boolean shines(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        if (s.is(LIGHTS)) {
            return true;
        }
        return s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    private static void watch(ServerLevel level, OfficePlanner p, List<ServerPlayer> inside, long now) {
        long t = now - phaseStart;
        for (ServerPlayer pl : inside) {
            if (pl.isCreative() || !pl.isAlive()) {
                continue;
            }
            LightsOut.Site s = p.lightsOut.at(pl.getBlockX(), pl.getBlockY(), pl.getBlockZ());
            int lx = pl.getBlockX() - s.rx * p.regionBlocks;
            int lz = pl.getBlockZ() - s.rz * p.regionBlocks;
            boolean yard = LightsOut.Site.yard(lx, lz);
            boolean light = holdsLight(pl);
            if (light && t % 5 == 0) {
                showHeld(level, pl);
            } else if (!light && HELD.containsKey(pl.getUUID()) && t % 5 == 0) {
                removeHeld(level, pl.getUUID());
            }
            if (!yard || FOUND.contains(pl.getUUID()) || t < GRACE) {
                continue;
            }
            String why = null;
            Vec3 a = ANCHOR.computeIfAbsent(pl.getUUID(), k -> t == GRACE ? pl.position() : null);
            if (a == null) {
                why = "Something heard you come in.";               // walked into the yard after the lights went out
            } else if (pl.position().subtract(a).horizontalDistance() > MOVE_LIMIT || Math.abs(pl.getY() - a.y) > 0.6) {
                why = "You moved.";
            } else if (light) {
                why = "Your light gives you away.";
            } else if (t % 10 == 0 && nearLight(level, pl.blockPosition())) {
                why = "The light next to you gives you away.";
            }
            if (why != null) {
                found(level, p, s, pl, why);
            }
        }
    }

    private static boolean nearLight(ServerLevel level, BlockPos c) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 3; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState st = level.getBlockState(m);
                    if (st.getLightEmission(level, m) > 0 && !st.is(Blocks.LIGHT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void found(ServerLevel level, OfficePlanner p, LightsOut.Site s, ServerPlayer pl, String why) {
        FOUND.add(pl.getUUID());
        pl.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.DARK_RED), true);
        pl.playNotifySound(ModSounds.FLAYED_TEAR.get(), SoundSource.HOSTILE, 1.0F, 0.7F);
        AABB box = new AABB(pl.blockPosition()).inflate(36, 12, 36);
        List<Flayed> near = level.getEntitiesOfClass(Flayed.class, box, f -> f.getTags().contains(TAG) && f.isAlive());
        if (near.isEmpty()) {
            Flayed f = spawnFlayed(level, p, s, pl, 14, 26);
            if (f != null) {
                near = List.of(f);
            }
        }
        for (Flayed f : near) {
            f.setTarget(pl);
        }
    }

    // --- the Flayed ----------------------------------------------------------------------------------------------------

    /** Puts a Flayed on a dark spot of the yard, {@code min}..{@code max} blocks from {@code near} (or from every player). */
    private static Flayed spawnFlayed(ServerLevel level, OfficePlanner p, LightsOut.Site s, ServerPlayer near, int min, int max) {
        int bx = s.rx * p.regionBlocks;
        int bz = s.rz * p.regionBlocks;
        for (int attempt = 0; attempt < 40; attempt++) {
            int lx;
            int lz;
            if (near != null) {
                double ang = level.random.nextDouble() * Math.PI * 2;
                double d = min + level.random.nextDouble() * (max - min);
                lx = (int) Math.floor(near.getX() + Math.cos(ang) * d) - bx;
                lz = (int) Math.floor(near.getZ() + Math.sin(ang) * d) - bz;
            } else {
                lx = LightsOut.YARD0 + level.random.nextInt(141);
                lz = LightsOut.YARD0 + level.random.nextInt(141);
            }
            if (!LightsOut.Site.yard(lx, lz)) {
                continue;
            }
            BlockPos pos = new BlockPos(bx + lx, s.yBase + 1, bz + lz);
            if (!level.isLoaded(pos) || !level.getBlockState(pos.below()).isSolid()
                    || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()) {
                continue;
            }
            if (near == null && level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, min, false) != null) {
                continue;
            }
            Flayed f = ModEntities.FLAYED.get().create(level);
            if (f == null) {
                return null;
            }
            f.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
            f.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            f.addTag(TAG);
            empower(f);
            level.addFreshEntity(f);
            return f;
        }
        return null;
    }

    // --- the glow of a held light ----------------------------------------------------------------------------------------

    private static void showHeld(ServerLevel level, ServerPlayer pl) {
        BlockPos at = pl.blockPosition().above();
        BlockPos old = HELD.get(pl.getUUID());
        if (at.equals(old)) {
            return;
        }
        removeHeld(level, pl.getUUID());
        if (level.getBlockState(at).isAir()) {
            level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11), 3);
            HELD.put(pl.getUUID(), at);
        }
    }

    private static void removeHeld(ServerLevel level, UUID id) {
        BlockPos old = HELD.remove(id);
        if (old != null && level.getBlockState(old).is(Blocks.LIGHT)) {
            level.setBlock(old, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void clearHeld(ServerLevel level) {
        for (UUID id : new ArrayList<>(HELD.keySet())) {
            removeHeld(level, id);
        }
    }
}
