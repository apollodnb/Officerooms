package de.officerooms.meg;

import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.50.0: sounds of the M.E.G. base (tools/gen_sounds_0500.py). */
public final class MegSounds {

    private MegSounds() {
    }

    public static void init() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return ModSounds.SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE = reg("meg.fireplace");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOUNTAIN = reg("meg.fountain");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOWER = reg("meg.shower");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARD_OK = reg("meg.card_ok");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARD_DENY = reg("meg.card_deny");
    public static final DeferredHolder<SoundEvent, SoundEvent> COFFEE = reg("meg.coffee");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIFT = reg("meg.lift");
}
