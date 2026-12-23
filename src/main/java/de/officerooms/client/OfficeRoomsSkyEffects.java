package de.officerooms.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Darstellung der Office-Rooms-Dimension auf dem Client.
 *
 * <ul>
 *     <li>Kein Himmel ({@link SkyType#NONE}), keine Wolken, keine Sterne.</li>
 *     <li>Hintergrund- und Nebelfarbe ist ein sehr dunkles, neutrales Grau (Phase 2). Alles,
 *     was außerhalb der Sichtweite liegt, verschwindet in derselben Dunkelheit wie unbeleuchtete
 *     Gebäudeteile, ohne Sterne oder End-Himmel.</li>
 *     <li>Normale gerichtete Flächenschattierung (Boden hell, Decke dunkler), damit Wände, Böden
 *     und Decken im durchgehend weißen Quarz klar unterscheidbar bleiben.</li>
 * </ul>
 */
public final class OfficeRoomsSkyEffects extends DimensionSpecialEffects {

    /**
     * Dunstfarbe (RGB 0..1). Seit Phase 2 (dunkle Liminal-Atmosphäre) ein fast schwarzes, leicht
     * kühles Grau: Ferne Bereiche verschwinden in Dunkelheit wie unbeleuchtete Gebäudeteile.
     */
    public static final Vec3 HAZE = new Vec3(0.043, 0.043, 0.051);

    public OfficeRoomsSkyEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        float a = PoolLight.haze;                                       // 0.51.0: cream haze in the Poolrooms
        return a <= 0F ? HAZE : HAZE.lerp(POOL_HAZE, a);
    }

    public static final Vec3 POOL_HAZE = new Vec3(0.86, 0.85, 0.78);

    /**
     * 0.16.0: a much steeper light curve. Full lamp light stays as it is, but everything further away from a lamp
     * falls off quickly into darkness (block light 8 ends up at about 60 %, block light 3 at about 40 %).
     * 0.26.0: everything another 30 % darker.
     */
    @Override
    public void adjustLightmapColors(net.minecraft.client.multiplayer.ClientLevel level, float partialTicks, float skyDarken,
                                     float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, org.joml.Vector3f colors) {
        float b = Math.max(pixelX, pixelY) / 15.0F;
        float dim = de.officerooms.hazard.BlackoutState.dim;           // 0.22.0: blackout (1 = normal, 0.1 = power out)
        float f = (0.35F + 0.65F * (float) Math.pow(b, 1.6)) * 0.8F;     // 0.26.0: the whole dimension 30 % darker; 0.41.1: 20 % (user: a bit brighter)
        // 0.47.2: 40 % less dark wherever there is some light (user); pitch-black spots (light 0) only 15 % lighter, so
        // blackouts and the STOP of Lights Out stay dark
        float lift = 0.2F + 0.3F * Math.min(1F, b * 5F);                 // 0.47.3: 50 % / 20 % (user: another 10 %)
        f = f + (1F - f) * lift;
        float a = PoolLight.amount;
        colors.mul(f * dim);
        float g = PoolLight.hotel;
        if (g > 0F) {                                                    // 0.54.0: weak yellow light that still lets you see the wood
            // a curve of its own: the usual one is almost black at half the reach of a lamp
            float l = pixelX == 0 ? 0.09F : 0.13F + 0.87F * (float) Math.pow(pixelX / 15F, 0.6);
            l *= (0.97F + 0.03F * Math.min(1.5F, blockLightRedFlicker)) * dim;
            float o = PoolLight.house;
            if (o > 0F) {                                                // 0.57.0: hotel and cinema as bright as the offices (user)
                float k = (pixelX == 0 ? 0.16F : 0.36F + 0.64F * (float) Math.pow(pixelX / 15F, 0.62)) * dim;
                l += (k - l) * o;
            }
            float warm = 0.45F * o;                                      // less yellow, too
            colors.lerp(new org.joml.Vector3f(l * (1F - 0.04F * PoolLight.white), l * (0.86F + 0.08F * PoolLight.white + 0.14F * warm), l * (0.62F + 0.24F * PoolLight.white + 0.38F * warm)), g);
        }
        // 0.52.0: standing in a zone without lamps, unlit places are really dark; from a lit hall they are only dimmer
        float t = Math.min(1F, pixelX / 5F);
        float lo = 0.08F + 0.52F * PoolLight.haze;
        a *= lo + (1F - lo) * t * t * (3F - 2F * t);
        if (a > 0F) {
            // 0.51.0: the Poolrooms: a bright, slightly warm base light everywhere (the colour coming in is ~black where
            // no lamp reaches, so it needs a floor, not a factor); lamps still add on top
            float x = Math.max(colors.x(), 0.70F * a * dim);
            float y = Math.max(colors.y(), 0.68F * a * dim);
            float z = Math.max(colors.z(), 0.60F * a * dim);
            colors.set(x + (1F - x) * 0.15F * a, y + (1F - y) * 0.14F * a, z + (0.95F - z) * 0.10F * a);
        }
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
