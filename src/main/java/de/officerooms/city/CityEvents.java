package de.officerooms.city;

import de.officerooms.block.ModBlocks;
import de.officerooms.block.SecurityDoorBlock;
import de.officerooms.block.UndersidePortalBlock;
import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.entity.Faceling;
import de.officerooms.entity.Hound;
import de.officerooms.entity.ModEntities;
import de.officerooms.item.WayfinderItem;
import de.officerooms.megastructure.DeepRegistry;
import de.officerooms.megastructure.MegaDecorator;
import de.officerooms.megastructure.Megastructures;
import de.officerooms.quest.Milestones;
import de.officerooms.room.OfficePlanner;
import de.officerooms.special.SpecialDecorator;
import de.officerooms.special.Stories;
import de.officerooms.worldgen.ContentVersion;
import de.officerooms.worldgen.OfficeChunkGenerator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.52.0: what happens in Level 11: arrival and the ways out, the lift of the landmark tower, vending machines, the
 * residents and the "11 Effect": in this dimension (and only here) Hounds and Facelings behave like dogs and
 * passers-by, until somebody attacks one of them. Then the effect breaks around that spot for a while.
 */
public final class CityEvents {

    public static final ResourceKey<Level> LEVEL_KEY = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "level_11"));
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = reg("city.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISTANT = reg("city.distant");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILENCE = reg("city.broken");

    private static final int BREAK_RADIUS = 64;
    private static final int BREAK_TICKS = 20 * 150;
    private static volatile CityPlan plan = new CityPlan(0, false);

    private record Broken(BlockPos pos, long since, long until) {
    }

    private static final List<Broken> BROKEN = new ArrayList<>();

    private CityEvents() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return ModSounds.SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name)));
    }

    public static CityPlan plan() {
        return plan;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CityEvents::onLoad);
        NeoForge.EVENT_BUS.addListener(CityEvents::onTick);
        NeoForge.EVENT_BUS.addListener(CityEvents::onAttack);
    }

    private static void onLoad(LevelEvent.Load e) {
        if (e.getLevel() instanceof ServerLevel l && l.dimension() == LEVEL_KEY) {
            plan = new CityPlan(l.getSeed(), ContentVersion.cap() >= 11);       // the overworld (and its content version) loads first
            BROKEN.clear();
        }
    }

    public static boolean isCity(Level l) {
        return l.dimension() == LEVEL_KEY;
    }

    // --- the 11 Effect ----------------------------------------------------------------------------------------------

    /** Whether residents at this place are peaceful. Always false outside of Level 11: there everything is as usual. */
    public static boolean calm(Level l, BlockPos pos) {
        return isCity(l) && !broken(l, pos);
    }

    /** Hounds in Level 11: like calm, plus the first seconds after somebody broke the effect, while everything stares. */
    public static boolean houndCalm(Level l, BlockPos pos) {
        if (!isCity(l)) {
            return false;
        }
        long now = l.getGameTime();
        for (Broken b : BROKEN) {
            if (now < b.until && now > b.since + 70 && b.pos.distSqr(pos) < BREAK_RADIUS * BREAK_RADIUS) {
                return false;
            }
        }
        return true;
    }

    public static boolean broken(Level l, BlockPos pos) {
        if (!isCity(l)) {
            return false;
        }
        long now = l.getGameTime();
        for (Broken b : BROKEN) {
            if (now < b.until && b.pos.distSqr(pos) < BREAK_RADIUS * BREAK_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static void onAttack(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!(v.level() instanceof ServerLevel l) || !isCity(l) || !(v instanceof Faceling || v instanceof Hound)
                || !(e.getSource().getEntity() instanceof ServerPlayer p)) {
            return;
        }
        boolean fresh = !broken(l, v.blockPosition());
        BROKEN.removeIf(b -> l.getGameTime() >= b.until || b.pos.distSqr(v.blockPosition()) < 32 * 32);
        BROKEN.add(new Broken(v.blockPosition(), fresh ? l.getGameTime() : l.getGameTime() - 100, l.getGameTime() + BREAK_TICKS));
        if (fresh) {
            l.playSound(null, p.blockPosition(), SILENCE.get(), SoundSource.AMBIENT, 1F, 1F);
            p.displayClientMessage(Component.literal("Everyone on the street has stopped walking.").withStyle(ChatFormatting.DARK_RED), true);
            Milestones.grant(p, "level_11_broken");
        }
    }

    // --- residents --------------------------------------------------------------------------------------------------

    private static void onTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !isCity(l) || l.getGameTime() % 40 != 11) {
            return;
        }
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator()) {
                continue;
            }
            Milestones.grant(p, "discover_level_11");
            if (p.getBlockY() >= CityPlan.floorY(CityPlan.T_VAULT) && plan.kind(CityPlan.cell(p.getBlockX()), CityPlan.cell(p.getBlockZ())) == CityPlan.Kind.TOWER) {
                Milestones.grant(p, "level_11_top");
            }
            spawn(l, p, DeepRegistry.FACELING.get(), 9);
            spawn(l, p, ModEntities.HOUND.get(), 2);
            if (l.random.nextInt(22) == 0) {
                double a = l.random.nextDouble() * Math.PI * 2;
                l.playSound(null, p.getX() + Math.cos(a) * 30, p.getY() + 6, p.getZ() + Math.sin(a) * 30, DISTANT.get(), SoundSource.AMBIENT, 2.2F,
                        0.9F + l.random.nextFloat() * 0.2F);
            }
        }
    }

    private static void spawn(ServerLevel l, ServerPlayer p, EntityType<? extends Mob> type, int max) {
        if (l.random.nextInt(2) == 0 || l.getEntities(type, p.getBoundingBox().inflate(64, 40, 64), LivingEntity::isAlive).size() >= max) {
            return;
        }
        for (int t = 0; t < 12; t++) {
            double a = l.random.nextDouble() * Math.PI * 2;
            double d = 26 + l.random.nextDouble() * 34;
            BlockPos q = new BlockPos((int) (p.getX() + Math.cos(a) * d), CityPlan.G + 1, (int) (p.getZ() + Math.sin(a) * d));
            if (!CityPlan.sidewalk(q.getX(), q.getZ()) || !l.isPositionEntityTicking(q) || !l.getBlockState(q).isAir() || !l.getBlockState(q.above()).isAir()) {
                continue;
            }
            Mob m = type.create(l);
            if (m == null) {
                return;
            }
            m.moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, l.random.nextFloat() * 360F, 0F);
            m.finalizeSpawn(l, l.getCurrentDifficultyAt(q), MobSpawnType.EVENT, null);
            l.addFreshEntity(m);
            return;
        }
    }

    // --- travel -----------------------------------------------------------------------------------------------------

    private static final String COOLDOWN = "office_rooms_city_cd";

    static void passage(ServerPlayer p, BlockPos pos, int kind) {
        long now = p.server.overworld().getGameTime();
        if (p.getPersistentData().getLong(COOLDOWN) > now) {
            return;
        }
        p.getPersistentData().putLong(COOLDOWN, now + 60);
        if (kind == 0) {
            enter(p, pos.getX(), pos.getZ());
        } else {
            leave(p, kind);
        }
    }

    public static void enter(ServerPlayer p, int x, int z) {
        ServerLevel city = p.server.getLevel(LEVEL_KEY);
        if (city == null) {
            return;
        }
        int[] a = plan.arrival(x, z);
        int[] t = plan.nearestTower(CityPlan.cell(a[0]), CityPlan.cell(a[2]));
        float yaw = t[1] * CityPlan.CELL + 40 >= a[2] ? 0F : 180F;
        p.teleportTo(city, a[0] + 0.5, a[1], a[2] + 0.5, yaw, 0F);
        p.displayClientMessage(Component.literal("The road goes on. The sky is white.").withStyle(ChatFormatting.GRAY), true);
        Milestones.grant(p, "discover_level_11");
    }

    private static final Megastructures.Kind[] TARGETS = {null, Megastructures.Kind.HOTEL, Megastructures.Kind.CINEMA, Megastructures.Kind.MALL, null};

    /** Out of the city: into the nearest megastructure of that kind, or an ordinary office if there is none. */
    static void leave(ServerPlayer p, int kind) {
        ServerLevel office = p.server.getLevel(OfficeRoomsDimension.LEVEL_KEY);
        if (office == null || !(office.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            return;
        }
        OfficePlanner pl = gen.sampler(office.getChunkSource().randomState(), office).planner();
        int[] t = TARGETS[kind] == null ? null : WayfinderItem.nearest(pl, TARGETS[kind], p.getBlockX(), 120, p.getBlockZ());
        Milestones.grant(p, "level_11_exit");
        p.playNotifySound(SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
        if (t == null) {
            UndersidePortalBlock.sendToOffice(p, p.getBlockX(), p.getBlockZ());
            p.displayClientMessage(Component.literal("Behind the door: carpet, and the hum of the lamps.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BlockPos q = safe(office, new BlockPos(t[0], t[1], t[2]));
        p.teleportTo(office, q.getX() + 0.5, q.getY(), q.getZ() + 0.5, p.getYRot(), 0F);
        p.displayClientMessage(Component.literal("The door is gone. You know this place.").withStyle(ChatFormatting.GRAY), true);
    }

    private static BlockPos safe(ServerLevel l, BlockPos c) {
        l.getChunk(c);
        for (int r = 0; r <= 7; r++) {
            for (int dy : new int[]{0, 1, -1, 2}) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        BlockPos q = c.offset(dx, dy, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == r && l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getFluidState(q).isEmpty()
                                && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()
                                && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty()) {
                            return q;
                        }
                    }
                }
            }
        }
        return c;
    }

    static void lift(ServerPlayer p, BlockPos pos) {
        if (!isCity(p.level()) || p.getCooldowns().isOnCooldown(CityBlocks.LIFT_PANEL.get().asItem())) {
            return;
        }
        int bx = CityPlan.cell(pos.getX()) * CityPlan.CELL + CityPlan.T0;
        int bz = CityPlan.cell(pos.getZ()) * CityPlan.CELL + CityPlan.T0;
        boolean up = pos.getY() < CityPlan.floorY(2);
        p.getCooldowns().addCooldown(CityBlocks.LIFT_PANEL.get().asItem(), 40);
        p.level().playSound(null, pos, de.officerooms.meg.MegSounds.LIFT.get(), SoundSource.BLOCKS, 0.8F, up ? 1F : 0.8F);
        p.connection.teleport(bx + 20.5, CityPlan.floorY(up ? CityPlan.T_LIFT : 0) + 1, bz + 12.5, 180F, 0F);
        p.playNotifySound(de.officerooms.meg.MegSounds.LIFT.get(), SoundSource.BLOCKS, 0.8F, up ? 1.2F : 0.9F);
        p.displayClientMessage(Component.literal(up ? "The lift only knows one floor." : "Lobby.").withStyle(ChatFormatting.GRAY), true);
    }

    static void vend(ServerPlayer p, BlockPos pos) {
        String key = "office_rooms_vend";
        long day = p.server.overworld().getGameTime() / 12000;
        net.minecraft.nbt.CompoundTag t = p.getPersistentData().getCompound(key);
        String at = Long.toString(pos.asLong());
        p.level().playSound(null, pos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.7F, 0.7F);
        if (t.getLong("day") != day) {
            t = new net.minecraft.nbt.CompoundTag();
            t.putLong("day", day);
        }
        if (t.contains(at) || t.size() > 3) {
            p.displayClientMessage(Component.literal("SOLD OUT").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        t.putBoolean(at, true);
        p.getPersistentData().put(key, t);
        ItemStack s = new ItemStack(de.officerooms.item.ModItems.ALMOND_WATER.get());
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    // --- decoration -------------------------------------------------------------------------------------------------

    static void special(WorldGenLevel level, BlockPos pos, Direction d, String kind) {
        String[] k = kind.split(":", 2);
        switch (k[0]) {
            case "chest" -> {
                String rf = k[1].equals("city_shop") ? "oak_crate" : "dark_oak_drawer";
                BlockState s = k[1].equals("city_vault") ? Canvas.st("city_safe", d) : Canvas.st("refurbished_furniture:" + rf, d.getOpposite());
                level.setBlock(pos, s.isAir() ? Canvas.st("city_filing_cabinet", d) : s, 2);
                if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be) {
                    be.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "chests/" + k[1])), plan.seed ^ pos.asLong());
                }
            }
            case "book" -> {
                level.setBlock(pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, d).setValue(LecternBlock.HAS_BOOK, true), 2);
                if (level.getBlockEntity(pos) instanceof LecternBlockEntity le) {
                    le.setBook(SpecialDecorator.bookStack(Stories.CITY[Integer.parseInt(k[1])]));
                }
            }
            case "rf" -> {
                String[] q = k[1].split(";");
                level.setBlock(pos, Canvas.st("refurbished_furniture:" + q[0], d, q.length > 1 ? q[1] : null), 2);
            }
            case "sign" -> MegaDecorator.sign(level, pos, d, k[1].split("\\|"));
            case "door3" -> {
                var lower = ModBlocks.SECURITY_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, d).setValue(SecurityDoorBlock.LEVEL, 3);
                level.setBlock(pos, lower, 2);
                level.setBlock(pos.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
            }
            default -> {
            }
        }
    }
}
