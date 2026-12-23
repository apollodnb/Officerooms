package de.officerooms.item;

import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.megastructure.Megastructures;
import de.officerooms.room.OfficePlanner;
import de.officerooms.worldgen.OfficeChunkGenerator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 0.49.0: the Wayfinder. A compass for the Office Rooms: its needle points to the nearest megastructure of the chosen
 * kind. Sneak and use it to choose the next kind, use it to search again from where you stand. While held it tells
 * the distance and how many floors up or down. The search only runs on use (cheap hash checks per region, then the
 * entrance of the nearest few).
 */
public class WayfinderItem extends Item {

    public static final Megastructures.Kind[] KINDS = {
            Megastructures.Kind.POOLROOMS, Megastructures.Kind.NEIGHBOURHOOD, Megastructures.Kind.MAZE, Megastructures.Kind.HOTEL,
            Megastructures.Kind.INDUSTRIAL, Megastructures.Kind.LEVEL_FUN, Megastructures.Kind.CINEMA, Megastructures.Kind.MALL,
            Megastructures.Kind.LIGHTS_OUT, Megastructures.Kind.DEEP_END, Megastructures.Kind.LEVEL_11};
    public static final String[] NAMES = {"Poolrooms", "Neighbourhood", "Maze", "Abandoned Hotel", "Industrial Complex", "Level Fun",
            "Cinema", "Dead Mall", "Lights Out", "The Deep End", "Level 11"};
    private static final int RADIUS = 32;                                       // regions (5120 blocks)

    public WayfinderItem(Properties p) {
        super(p);
    }

    private static CompoundTag tag(ItemStack s) {
        return s.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
    }

    private static void save(ItemStack s, CompoundTag t) {
        s.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
    }

    /** The target the needle points to (only in the Office Rooms), or null: then the needle spins. */
    public static GlobalPos target(ItemStack stack) {
        CompoundTag t = tag(stack);
        if (!t.contains("TX")) {
            return null;
        }
        return GlobalPos.of(t.getBoolean("City") ? de.officerooms.city.CityEvents.LEVEL_KEY : OfficeRoomsDimension.LEVEL_KEY, new BlockPos(t.getInt("TX"), t.getInt("TY"), t.getInt("TZ")));
    }

    static int kind(ItemStack stack) {
        return Math.floorMod(tag(stack).getInt("Kind"), KINDS.length);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            int k = kind(stack);
            if (player.isShiftKeyDown()) {
                k = (k + 1) % KINDS.length;
                CompoundTag t = tag(stack);
                t.putInt("Kind", k);
                save(stack, t);
            }
            search(sl, player, stack, k);
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void search(ServerLevel level, Player player, ItemStack stack, int k) {
        CompoundTag tag = tag(stack);
        tag.remove("TX");
        tag.putBoolean("City", de.officerooms.city.CityEvents.isCity(level));
        if (de.officerooms.city.CityEvents.isCity(level)) {                    // 0.52.0: in Level 11 it knows the tower and the ways out
            int c = k % CITY.length;
            var plan = de.officerooms.city.CityEvents.plan();
            int[] cell = plan.find(CITY[c], de.officerooms.city.CityPlan.cell(player.getBlockX()), de.officerooms.city.CityPlan.cell(player.getBlockZ()), 16);
            if (cell != null) {
                int size = de.officerooms.city.CityPlan.CELL;
                int[] t = {cell[0] * size + 40, de.officerooms.city.CityPlan.G + 1, cell[1] * size + 20};
                tag.putInt("TX", t[0]);
                tag.putInt("TY", t[1]);
                tag.putInt("TZ", t[2]);
                level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.6F, 1.2F);
                save(stack, tag);
                player.displayClientMessage(cityStatus(k, t, player), true);
            } else {
                player.displayClientMessage(Component.literal(CITY_NAMES[c] + ": not in this part of the city.").withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        save(stack, tag);
        if (level.dimension() != OfficeRoomsDimension.LEVEL_KEY || !(level.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            player.displayClientMessage(Component.literal("The needle spins. It only knows the Office Rooms.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        OfficePlanner p = gen.sampler(level.getChunkSource().randomState(), level).planner();
        int[] best = nearest(p, KINDS[k], player.getBlockX(), player.getBlockY(), player.getBlockZ());
        if (best == null) {
            player.displayClientMessage(Component.literal(NAMES[k] + ": nothing within 5 km.").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 0.6F);
            return;
        }
        tag.putInt("TX", best[0]);
        tag.putInt("TY", best[1]);
        tag.putInt("TZ", best[2]);
        save(stack, tag);
        level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(status(p, k, best, player), true);
    }

    /** The nearest entrance of this kind: a cheap pass over the region hashes ring by ring, then the exact entrances. */
    public static int[] nearest(OfficePlanner p, Megastructures.Kind kind, int x, int y, int z) {
        int rx0 = p.regionOf(x);
        int rz0 = p.regionOf(z);
        int[] best = null;
        double bestD = Double.MAX_VALUE;
        int foundRing = -1;
        for (int r = 0; r <= RADIUS; r++) {
            if (foundRing >= 0 && r > foundRing + 1) {
                break;
            }
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || Megastructures.kindOf(p, rx0 + dx, rz0 + dz) != (kind == Megastructures.Kind.DEEP_END ? Megastructures.Kind.POOLROOMS : kind == Megastructures.Kind.LEVEL_11 ? Megastructures.Kind.NEIGHBOURHOOD : kind)) {
                        continue;
                    }
                    int[] a = Megastructures.anchor(p, kind, rx0 + dx, rz0 + dz);
                    if (a == null) {
                        continue;
                    }
                    double d = Math.hypot(a[0] - x, a[2] - z) + Math.abs(a[1] - y) * 2.0;
                    if (d < bestD) {
                        bestD = d;
                        best = a;
                        if (foundRing < 0) {
                            foundRing = r;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static final de.officerooms.city.CityPlan.Kind[] CITY = {de.officerooms.city.CityPlan.Kind.TOWER, de.officerooms.city.CityPlan.Kind.HOTEL,
            de.officerooms.city.CityPlan.Kind.CINEMA, de.officerooms.city.CityPlan.Kind.MALL, de.officerooms.city.CityPlan.Kind.OFFICES,
            de.officerooms.city.CityPlan.Kind.SHOPS, de.officerooms.city.CityPlan.Kind.SCHOOL, de.officerooms.city.CityPlan.Kind.HOSPITAL, de.officerooms.city.CityPlan.Kind.BASE};
    private static final String[] CITY_NAMES = {"The tallest tower", "Way out: HOTEL", "Way out: CINEMA", "Way out: MALL", "Way out: OFFICES", "Shopping street", "School", "Hospital", "M.E.G. Base Beta"};

    private static Component cityStatus(int k, int[] t, Entity e) {
        return Component.literal(CITY_NAMES[k % CITY.length] + ": " + Math.round(Math.hypot(t[0] - e.getX(), t[2] - e.getZ())) + " m").withStyle(ChatFormatting.AQUA);
    }

    static Component status(OfficePlanner p, int k, int[] t, Entity e) {
        int dist = (int) Math.round(Math.hypot(t[0] - e.getX(), t[2] - e.getZ()));
        int floors = p.storeyOf(t[1]) - p.storeyOf(e.getBlockY());
        String v = floors == 0 ? "this floor" : Math.abs(floors) + (Math.abs(floors) == 1 ? " floor " : " floors ") + (floors > 0 ? "up" : "down");
        if (dist < 12 && floors == 0) {
            return Component.literal(NAMES[k] + ": you are here.").withStyle(ChatFormatting.GREEN);
        }
        return Component.literal(NAMES[k] + ": " + dist + " m, " + v).withStyle(ChatFormatting.AQUA);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (!selected || !(level instanceof ServerLevel sl) || !(e instanceof Player pl) || level.getGameTime() % 40 != 0) {
            return;
        }
        GlobalPos t = target(stack);
        if (t != null && t.dimension() == sl.dimension() && de.officerooms.city.CityEvents.isCity(sl)) {
            pl.displayClientMessage(cityStatus(kind(stack), new int[]{t.pos().getX(), 0, t.pos().getZ()}, pl), true);
            return;
        }
        if (t == null || t.dimension() != sl.dimension() || sl.dimension() != OfficeRoomsDimension.LEVEL_KEY || !(sl.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            return;
        }
        OfficePlanner p = gen.sampler(sl.getChunkSource().randomState(), sl).planner();
        pl.displayClientMessage(status(p, kind(stack), new int[]{t.pos().getX(), t.pos().getY(), t.pos().getZ()}, pl), true);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Points to: " + (tag(stack).getBoolean("City") ? CITY_NAMES[kind(stack) % CITY.length] : NAMES[kind(stack)])).withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Use: search again from here").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Sneak + use: next place").withStyle(ChatFormatting.GRAY));
    }
}
