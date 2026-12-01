package com.toiletsurvival.registry;

import com.toiletsurvival.ToiletSurvival;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ToiletSurvival.MOD_ID);

    public static final RegistryObject<SoundEvent> STRAIN_1 = reg("strain_1");
    public static final RegistryObject<SoundEvent> STRAIN_2 = reg("strain_2");
    public static final RegistryObject<SoundEvent> STRAIN_3 = reg("strain_3");
    public static final RegistryObject<SoundEvent> EXPLOSION = reg("explosion");
    public static final RegistryObject<SoundEvent> SCREAM = reg("scream");
    public static final RegistryObject<SoundEvent> FLUSH = reg("flush");
    public static final RegistryObject<SoundEvent> RUMBLE = reg("rumble");
    public static final RegistryObject<SoundEvent> SPLAT = reg("splat");

    /** Il suono "scoreggia" viene spezzato in N parti, una per ogni pressione di V (N dipende dalla difficolta'). */
    public static final int[] FART_SLICES = {3, 8, 15, 25, 40};
    /** 40 parti consecutive; la difficolta' con N pressioni usa le prime N. */
    public static final List<RegistryObject<SoundEvent>> FART = new ArrayList<>();

    static {
        for (int k = 1; k <= FART_SLICES[FART_SLICES.length - 1]; k++) FART.add(reg("fart_" + k));
    }

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ToiletSurvival.MOD_ID, name)));
    }
}
