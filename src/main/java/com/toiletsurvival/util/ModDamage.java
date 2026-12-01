package com.toiletsurvival.util;

import com.toiletsurvival.ToiletSurvival;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

public class ModDamage {
    public static final ResourceKey<DamageType> INTESTINAL_EXPLOSION =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ToiletSurvival.MOD_ID, "intestinal_explosion"));

    public static DamageSource explosion(ServerLevel level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(INTESTINAL_EXPLOSION));
    }
}
