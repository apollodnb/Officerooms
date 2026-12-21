package de.officerooms.meg;

import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;

/** 0.50.0: sounds of the M.E.G. base (tools/gen_sounds_0500.py). */
public final class MegSounds {

    private MegSounds() {
    }

    public static void init() {
    }

    private static RegistryObject<SoundEvent> reg(String name) {
        return ModSounds.SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(OfficeRoomsIds.MOD_ID, name)));
    }

    public static final RegistryObject<SoundEvent> FIRE = reg("meg.fireplace");
    public static final RegistryObject<SoundEvent> FOUNTAIN = reg("meg.fountain");
    public static final RegistryObject<SoundEvent> SHOWER = reg("meg.shower");
    public static final RegistryObject<SoundEvent> CARD_OK = reg("meg.card_ok");
    public static final RegistryObject<SoundEvent> CARD_DENY = reg("meg.card_deny");
    public static final RegistryObject<SoundEvent> COFFEE = reg("meg.coffee");
    public static final RegistryObject<SoundEvent> LIFT = reg("meg.lift");
}
