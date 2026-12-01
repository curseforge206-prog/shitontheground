package com.toiletsurvival.client;

import com.toiletsurvival.ToiletSurvival;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Interfaccia in stile Vanilla: icone 9x9 come la fame, barra 182x5 come l'esperienza, font originale. */
public class HudOverlays {
    private static final ResourceLocation ICONS = new ResourceLocation(ToiletSurvival.MOD_ID, "textures/gui/intestine.png");
    private static final ResourceLocation BAR = new ResourceLocation(ToiletSurvival.MOD_ID, "textures/gui/strain_bar.png");

    /** Barra intestinale: 10 icone sopra la barra della fame. */
    public static final IGuiOverlay INTESTINE = (ForgeGui gui, GuiGraphics g, float partial, int w, int h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        int left = w / 2 + 91;
        int top = h - gui.rightHeight;
        float v = ClientState.intestine;
        for (int i = 0; i < 10; i++) {
            float f = Mth.clamp((v - i * 10f) / 10f, 0f, 1f);
            int u = f >= 0.75f ? 18 : (f >= 0.25f ? 9 : 0);
            int y = top;
            if (v >= 90f && mc.level != null) y += mc.level.random.nextInt(3) - 1;   // tremolio vicino al 100%
            g.blit(ICONS, left - i * 8 - 9, y, u, 0, 9, 9, 27, 9);
        }
        gui.rightHeight += 10;
    };

    /** Barra di progresso del minigioco / uso del WC, sotto il mirino. */
    public static final IGuiOverlay STRAIN = (ForgeGui gui, GuiGraphics g, float partial, int w, int h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ClientState.Strain s = ClientState.STRAIN.get(mc.player.getUUID());
        if (s == null || s.required <= 0) return;
        int x = w / 2 - 91, y = h / 2 + 34;
        int fill = (int) (182 * Mth.clamp(s.count / (float) s.required, 0f, 1f));
        g.blit(BAR, x, y, 0, 0, 182, 5, 182, 10);
        if (fill > 0) g.blit(BAR, x, y, 0, 5, fill, 5, 182, 10);
        Component text = s.mode == 1
                ? Component.translatable("hud.toiletsurvival.strain", ToiletKeys.STRAIN.getTranslatedKeyMessage(), s.count, s.required)
                : Component.translatable("hud.toiletsurvival.toilet");
        g.drawCenteredString(mc.font, text, w / 2, y - 11, 0xFFFFFF);
    };
}
