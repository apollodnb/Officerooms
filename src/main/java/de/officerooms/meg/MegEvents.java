package de.officerooms.meg;

import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.item.ModItems;
import de.officerooms.item.UndersideItems;
import de.officerooms.quest.Milestones;
import de.officerooms.room.Navigator;
import de.officerooms.room.OfficePlanner;
import de.officerooms.worldgen.OfficeChunkGenerator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * 0.50.0: everything the M.E.G. base does: the keycard copied from the Key Blank, the elevator ride up (with the card
 * in hand) and down (to a random middle storey), the card readers and the four claimable offices, the protection of
 * the base, the coffee machine, the vitrines, the checklist, the dog and the wandering quartermaster.
 */
public final class MegEvents {

    private static final String RETURN = "office_rooms_meg_return";
    /** Ten vitrines, one for each artifact. */
    static final String[] VITRINES = {"chlorine_pearl", "faded_photograph", "thread_of_the_maze", "room_key_000", "humming_fuse",
            "party_smile_badge", "ticket_stub", "you_are_here_pin", "captains_compass", "main_breaker_handle", "rusted_drain_plug", "stopped_wristwatch"};
    static final String[] VITRINE_HOME = {"the Poolrooms", "the Neighbourhood", "the Maze", "the Hotel", "the Industrial Complex",
            "Level Fun", "the Abandoned Cinema", "the Dead Mall", "the SS Fun", "Lights Out", "the Deep End", "Level 11"};
    /** Checklist: name and the advancement that marks it as found. */
    private static final String[][] PLACES = {{"Poolrooms", "discover_poolrooms"}, {"Neighbourhood", "discover_neighbourhood"},
            {"Maze", "discover_maze"}, {"Hotel", "discover_hotel"}, {"Industrial Complex", "discover_industrial"},
            {"Level Fun", "discover_level_fun"}, {"Cinema", "discover_cinema"}, {"Dead Mall", "discover_mall"},
            {"Lights Out", "discover_lights_out"}, {"SS Fun", "ship_boarded"}, {"The Deep End", "discover_deep_end"}, {"Level 11", "discover_level_11"}};

    private record Ride(long at, boolean up, BlockPos from) {
    }

    private static final Map<UUID, Ride> RIDES = new HashMap<>();
    private static final Map<BlockPos, Long> DOORS = new HashMap<>();

    private MegEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MegEvents::onTick);
        NeoForge.EVENT_BUS.addListener(MegEvents::onUseItem);
        NeoForge.EVENT_BUS.addListener(MegEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(MegEvents::onPlace);
        NeoForge.EVENT_BUS.addListener(MegEvents::onLeftClick);
        NeoForge.EVENT_BUS.addListener(MegEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(MegEvents::onBucket);
        NeoForge.EVENT_BUS.addListener(MegEvents::onExplode);
        NeoForge.EVENT_BUS.addListener(MegEvents::onJoin);
        NeoForge.EVENT_BUS.addListener(MegEvents::onChangeDim);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent e) -> {
            if (isMeg(e.getLevel()) && e.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW) {
                e.setProblem(null);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent e) -> {
            if (isMeg(e.getEntity().level()) && e.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW) {
                e.setContinueSleeping(true);
            }
        });
    }

    static boolean isMeg(Level l) {
        return l.dimension() == MegBase.LEVEL_KEY;
    }

    static MegData data(MinecraftServer s) {
        return MegData.get(s);
    }

    private static boolean hasCard(Player p) {
        return p.getInventory().contains(new ItemStack(MegItems.KEYCARD.get()));
    }

    private static boolean holdsCard(Player p) {
        return p.getMainHandItem().is(MegItems.KEYCARD.get()) || p.getOffhandItem().is(MegItems.KEYCARD.get());
    }

    private static void bar(ServerPlayer p, String text, ChatFormatting c) {
        p.displayClientMessage(Component.literal(text).withStyle(c), true);
    }

    // --- keycard ---------------------------------------------------------------------------------------------------

    private static void onUseItem(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItemStack().is(UndersideItems.KEY_BLANK.get())) {
            return;
        }
        Item card = ModItems.ACCESS_CARD_1.get();
        int slot = -1;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(card)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            bar(p, "The blank's teeth shift. It could cut a keycard from a Level 1 Access Card.", ChatFormatting.GRAY);
            e.setCancellationResult(InteractionResult.FAIL);
            e.setCanceled(true);
            return;
        }
        p.getInventory().getItem(slot).shrink(1);
        ItemStack k = new ItemStack(MegItems.KEYCARD.get());
        if (!p.getInventory().add(k)) {
            p.drop(k, false);
        }
        p.level().playSound(null, p.blockPosition(), MegSounds.CARD_OK.get(), SoundSource.PLAYERS, 0.8F, 1F);
        p.sendSystemMessage(Component.literal("The access card comes out the other side in black and gold: an M.E.G. keycard. "
                + "Hold it when you call an elevator.").withStyle(ChatFormatting.GOLD));
        Milestones.grant(p, "meg_keycard");
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }

    // --- elevators -------------------------------------------------------------------------------------------------

    /** Called by the elevators before they pick a floor. True if this ride goes to the base instead. */
    public static boolean callUp(ServerPlayer p) {
        if (!holdsCard(p) || RIDES.containsKey(p.getUUID())) {
            return false;
        }
        p.level().playSound(null, p.blockPosition(), MegSounds.CARD_OK.get(), SoundSource.BLOCKS, 0.7F, 1F);
        p.level().playSound(null, p.blockPosition(), MegSounds.LIFT.get(), SoundSource.BLOCKS, 0.8F, 1F);
        bar(p, "The panel reads the card. Floor: M.E.G.", ChatFormatting.GOLD);
        RIDES.put(p.getUUID(), new Ride(p.server.overworld().getGameTime() + 70, true, p.blockPosition()));
        return true;
    }

    public static void rideDown(ServerPlayer p) {
        if (RIDES.containsKey(p.getUUID())) {
            return;
        }
        p.level().playSound(null, p.blockPosition(), MegSounds.LIFT.get(), SoundSource.BLOCKS, 0.8F, 0.9F);
        bar(p, "Going down. Somewhere in the middle.", ChatFormatting.GRAY);
        RIDES.put(p.getUUID(), new Ride(p.server.overworld().getGameTime() + 60, false, p.blockPosition()));
    }

    /** Debug: straight up into the base. */
    public static void enterBase(ServerPlayer p) {
        arriveUp(p);
    }

    private static void arriveUp(ServerPlayer p) {
        ServerLevel meg = p.server.getLevel(MegBase.LEVEL_KEY);
        if (meg == null) {
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putInt("X", p.getBlockX());
        back.putInt("Z", p.getBlockZ());
        p.getPersistentData().put(RETURN, back);
        ensureBuilt(meg);
        p.teleportTo(meg, MegBase.AX, MegBase.AY, MegBase.AZ, 0F, 0F);
        meg.playSound(null, BlockPos.containing(MegBase.AX, MegBase.AY, MegBase.AZ), MegSounds.LIFT.get(), SoundSource.BLOCKS, 1F, 1.2F);
        p.sendSystemMessage(Component.literal("M.E.G. Executive Level. Welcome back.").withStyle(ChatFormatting.GOLD));
        Milestones.grant(p, "meg_base");
    }

    private static void arriveDown(ServerPlayer p) {
        ServerLevel office = p.server.getLevel(OfficeRoomsDimension.LEVEL_KEY);
        if (office == null || !(office.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            return;
        }
        OfficePlanner pl = gen.sampler(office.getChunkSource().randomState(), office).planner();
        CompoundTag back = p.getPersistentData().getCompound(RETURN);
        int x = back.getInt("X") + p.getRandom().nextInt(161) - 80;
        int z = back.getInt("Z") + p.getRandom().nextInt(161) - 80;
        int lo = pl.storeys / 3;
        int hi = Math.max(lo, pl.storeys * 2 / 3);
        int storey = lo + p.getRandom().nextInt(hi - lo + 1);
        Navigator.Target t = Navigator.findRoom(pl, x, z, storey);
        if (t == null) {
            t = Navigator.findRoom(pl, 0, 0, pl.storeys / 2);
        }
        if (t == null) {
            return;
        }
        p.teleportTo(office, t.x(), t.y(), t.z(), t.yaw(), 0F);
        bar(p, "Storey " + (pl.storeyOf((int) t.y()) + 1) + " of " + pl.storeys + ".", ChatFormatting.GRAY);
    }

    // --- doors and offices -----------------------------------------------------------------------------------------

    /** Which office a reader belongs to (-1: the main doors). */
    private static int officeOfReader(BlockPos pos) {
        if (pos.getZ() < 40 || pos.getZ() > 42) {
            return -1;
        }
        for (int i = 0; i < 4; i++) {
            int dx = MegBase.OFFICE_DOOR_X[i];
            if (pos.getX() >= dx - 1 && pos.getX() <= dx + 2) {
                return i;
            }
        }
        return -1;
    }

    public static void swipe(ServerPlayer p, ServerLevel l, BlockPos pos, BlockState s) {
        int office = officeOfReader(pos);
        boolean inside = office >= 0 && pos.getZ() >= 42;
        boolean ok;
        String msg;
        if (!hasCard(p) && !p.isCreative() && !inside) {
            ok = false;
            msg = "ACCESS DENIED. M.E.G. clearance required.";
        } else if (office < 0 || inside || p.isCreative()) {
            ok = true;
            msg = office < 0 ? "Access granted." : "Door released.";
        } else {
            MegData d = data(p.server);
            UUID owner = d.owners[office];
            if (owner == null) {
                if (d.officeOf(p.getUUID()) >= 0) {
                    ok = false;
                    msg = "You already have an office.";
                } else {
                    d.owners[office] = p.getUUID();
                    d.setDirty();
                    ok = true;
                    msg = "Office " + (char) ('A' + office) + " registered to " + p.getGameProfile().getName() + ".";
                    Milestones.grant(p, "meg_office");
                }
            } else if (owner.equals(p.getUUID())) {
                ok = true;
                msg = "Welcome back, " + p.getGameProfile().getName() + ".";
            } else {
                ok = false;
                msg = "This office belongs to someone else.";
            }
        }
        l.setBlock(pos, s.setValue(MegBlocks.STATUS, ok ? 1 : 2), 3);
        l.scheduleTick(pos, s.getBlock(), ok ? 70 : 20);
        l.playSound(null, pos, ok ? MegSounds.CARD_OK.get() : MegSounds.CARD_DENY.get(), SoundSource.BLOCKS, 0.7F, 1F);
        bar(p, msg, ok ? ChatFormatting.GREEN : ChatFormatting.RED);
        if (ok) {
            setDoors(l, pos, true);
        }
    }

    public static void closeDoorsNear(ServerLevel l, BlockPos pos) {
        setDoors(l, pos, false);
    }

    private static void setDoors(ServerLevel l, BlockPos pos, boolean open) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, -2, -2), pos.offset(3, 1, 2))) {
            BlockState s = l.getBlockState(q);
            if (s.is(MegBlocks.DOOR.get()) && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && s.getValue(DoorBlock.OPEN) != open) {
                ((DoorBlock) s.getBlock()).setOpen(null, l, s, q.immutable(), open);
            }
        }
    }

    /** May this player change blocks here? Creative players and owners inside their own office may. */
    private static boolean mayBuild(Player p, BlockPos pos) {
        if (p.isCreative()) {
            return true;
        }
        int o = MegBase.officeAt(pos);
        if (o < 0 || p.level().isClientSide) {
            return false;
        }
        return p.getUUID().equals(data(p.getServer()).owners[o]);
    }

    private static void deny(Player p) {
        if (p instanceof ServerPlayer sp) {
            sp.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2, false, false, true));
            bar(sp, "M.E.G. property. Only your own office is yours to change.", ChatFormatting.RED);
        }
    }

    private static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level l && isMeg(l) && !mayBuild(e.getPlayer(), e.getPos())) {
            e.setCanceled(true);
            deny(e.getPlayer());
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level l && isMeg(l) && !(e.getEntity() instanceof Player p && mayBuild(p, e.getPos()))) {
            e.setCanceled(true);
            if (e.getEntity() instanceof Player p) {
                deny(p);
            }
        }
    }

    private static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (!e.getLevel().isClientSide && isMeg(e.getLevel()) && !mayBuild(e.getEntity(), e.getPos())) {
            deny(e.getEntity());
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || !isMeg(e.getLevel()) || e.getEntity().isCreative()) {
            return;
        }
        int o = MegBase.officeAt(e.getPos());
        if (o >= 0 && e.getLevel().getBlockEntity(e.getPos()) != null && !e.getEntity().getUUID().equals(data(e.getEntity().getServer()).owners[o])) {
            e.setCanceled(true);
            bar((ServerPlayer) e.getEntity(), "Locked. This is someone else's office.", ChatFormatting.RED);
        }
    }

    private static void onBucket(PlayerInteractEvent.RightClickItem e) {
        if (isMeg(e.getLevel()) && e.getItemStack().getItem() instanceof net.minecraft.world.item.BucketItem && !mayBuild(e.getEntity(), e.getEntity().blockPosition())) {
            e.setCanceled(true);
        }
    }

    private static void onExplode(ExplosionEvent.Detonate e) {
        if (isMeg(e.getLevel())) {
            e.getAffectedBlocks().clear();
        }
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (isMeg(e.getLevel()) && e.getEntity() instanceof Enemy && !e.loadedFromDisk()) {
            e.setCanceled(true);
        }
    }

    private static void onChangeDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getTo() == MegBase.LEVEL_KEY && e.getEntity() instanceof ServerPlayer p) {
            ensureBuilt(p.serverLevel());
        }
    }

    // --- coffee, vitrines, checklist -------------------------------------------------------------------------------

    public static void coffee(ServerPlayer p, ServerLevel l, BlockPos pos) {
        MegData d = data(p.server);
        long now = p.server.overworld().getGameTime();
        long last = d.coffee.getOrDefault(p.getUUID(), -100000L);
        if (now - last < 24000 && !p.isCreative()) {
            long min = (24000 - (now - last)) / 1200 + 1;
            bar(p, "The machine is still descaling. (" + min + " min)", ChatFormatting.GRAY);
            return;
        }
        d.coffee.put(p.getUUID(), now);
        d.setDirty();
        l.playSound(null, pos, MegSounds.COFFEE.get(), SoundSource.BLOCKS, 0.9F, 1F);
        for (ItemStack s : new ItemStack[]{new ItemStack(MegItems.ESPRESSO.get()), new ItemStack(MegItems.SANDWICH.get())}) {
            if (!p.getInventory().add(s)) {
                p.drop(s, false);
            }
        }
        bar(p, "A double espresso and a club sandwich. On the house.", ChatFormatting.GOLD);
    }

    public static void describeVitrine(Player p, BlockState s) {
        int i = s.getValue(MegBlocks.IDX);
        Component name = Component.translatable("item.office_rooms." + VITRINES[i]);
        if (s.getValue(MegBlocks.FILLED)) {
            p.displayClientMessage(Component.literal("").append(name).append(" - recovered from " + VITRINE_HOME[i] + ".")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            p.displayClientMessage(Component.literal("An empty case. The label says: " + VITRINE_HOME[i] + ".").withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static boolean done(ServerPlayer p, String adv) {
        net.minecraft.advancements.AdvancementHolder a = p.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("office_rooms", "milestones/" + adv));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    public static void checklist(ServerPlayer p) {
        int n = 0;
        p.sendSystemMessage(Component.literal("== M.E.G. SURVEY: MEGASTRUCTURES ==").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (String[] pl : PLACES) {
            boolean ok = done(p, pl[1]);
            n += ok ? 1 : 0;
            p.sendSystemMessage(Component.literal((ok ? "  \u2714 " : "  \u2718 ") + pl[0])
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        p.sendSystemMessage(Component.literal(n == PLACES.length ? "Survey complete. Well done." : n + " of " + PLACES.length + " surveyed.")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 1F);
    }

    // --- building, residents, ticking ------------------------------------------------------------------------------

    static void ensureBuilt(ServerLevel meg) {
        MegData d = data(meg.getServer());
        if (d.built >= MegData.VERSION) {
            return;
        }
        if (d.built > 0) {
            new MegBuilder(meg).upgrade(d.built);
            d.built = MegData.VERSION;
            d.setDirty();
            updateVitrines(meg, d);
            return;
        }
        try {
            new MegBuilder(meg).build();
        } catch (RuntimeException ex) {
            de.officerooms.OfficeRooms.LOGGER.error("Building the M.E.G. base failed", ex);
            return;
        }
        d.built = MegData.VERSION;
        d.setDirty();
        updateVitrines(meg, d);
        MegDog dog = MegEntities.DOG.get().create(meg);
        if (dog != null) {
            dog.moveTo(MegBase.DOG_BED.getX() + 0.5, MegBase.DOG_BED.getY() + 0.15, MegBase.DOG_BED.getZ() + 0.5, 180F, 0F);
            meg.addFreshEntity(dog);
            d.dog = dog.getUUID();
        }
        MegQuartermaster q = MegEntities.QUARTERMASTER.get().create(meg);
        if (q != null) {
            q.moveTo(40.5, MegBase.Y + 1, 18.5, 180F, 0F);
            meg.addFreshEntity(q);
            d.trader = q.getUUID();
            d.traderRoom = 4;
            d.traderDay = meg.getServer().overworld().getGameTime() / 24000;
        }
    }

    private static void updateVitrines(ServerLevel meg, MegData d) {
        for (int i = 0; i < VITRINES.length; i++) {
            BlockPos pos = new BlockPos(40, MegBase.Y + 1, 23 + i);
            BlockState s = meg.getBlockState(pos);
            boolean f = d.found.contains(VITRINES[i]);
            if (s.is(MegBlocks.VITRINE.get()) && s.getValue(MegBlocks.FILLED) != f) {
                meg.setBlock(pos, s.setValue(MegBlocks.FILLED, f), 3);
            }
        }
    }

    private static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        long now = server.overworld().getGameTime();
        if (!RIDES.isEmpty()) {
            Iterator<Map.Entry<UUID, Ride>> it = RIDES.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Ride> r = it.next();
                if (now < r.getValue().at()) {
                    continue;
                }
                it.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(r.getKey());
                if (p == null || !p.isAlive() || p.blockPosition().distSqr(r.getValue().from()) > 36) {
                    continue;                                               // stepped out of the cabin
                }
                if (r.getValue().up()) {
                    arriveUp(p);
                } else {
                    arriveDown(p);
                }
            }
        }
        if (now % 100 != 37) {
            return;
        }
        MegData d = data(server);
        boolean changed = false;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            for (int i = 0; i < VITRINES.length; i++) {
                if (d.found.contains(VITRINES[i])) {
                    continue;
                }
                Item it = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("office_rooms", VITRINES[i]));
                if (it != null && p.getInventory().contains(new ItemStack(it))) {
                    d.found.add(VITRINES[i]);
                    changed = true;
                }
            }
        }
        ServerLevel meg = server.getLevel(MegBase.LEVEL_KEY);
        if (meg == null || d.built < MegData.VERSION) {
            return;
        }
        if (changed) {
            d.setDirty();
            updateVitrines(meg, d);
        }
        moveTrader(meg, d, now / 24000);
    }

    /** Once a day the quartermaster packs up and moves to another room (never the one he was in). */
    private static void moveTrader(ServerLevel meg, MegData d, long day) {
        if (day == d.traderDay || d.trader == null) {
            return;
        }
        Entity q = meg.getEntity(d.trader);
        if (q == null) {
            return;                                                         // not loaded right now: try again later
        }
        int room;
        do {
            room = meg.random.nextInt(MegBase.TRADER_ROOMS.length);
        } while (room == d.traderRoom);
        int[] r = MegBase.TRADER_ROOMS[room];
        for (int tries = 0; tries < 40; tries++) {
            int x = r[0] + 1 + meg.random.nextInt(Math.max(1, r[2] - r[0] - 1));
            int z = r[1] + 1 + meg.random.nextInt(Math.max(1, r[3] - r[1] - 1));
            BlockPos at = new BlockPos(x, MegBase.Y + 1, z);
            if (meg.getBlockState(at).isAir() && meg.getBlockState(at.above()).isAir() && meg.getBlockState(at.below()).isSolid()) {
                q.teleportTo(x + 0.5, at.getY(), z + 0.5);
                d.traderRoom = room;
                d.traderDay = day;
                d.setDirty();
                return;
            }
        }
    }
}
