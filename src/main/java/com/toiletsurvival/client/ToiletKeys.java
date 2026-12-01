package com.toiletsurvival.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class ToiletKeys {
    public static final KeyMapping STRAIN = new KeyMapping(
            "key.toiletsurvival.strain", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.toiletsurvival");
}
