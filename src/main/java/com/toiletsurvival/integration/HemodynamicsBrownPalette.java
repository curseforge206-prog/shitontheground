package com.toiletsurvival.integration;

import java.lang.reflect.Field;

/** Ricolora solo la palette RED di Hemodynamics; geometria e fisica restano originali. */
public final class HemodynamicsBrownPalette {
    private HemodynamicsBrownPalette() {}

    public static void apply() {
        try {
            Class<?> colors = Class.forName("breenihilation.hemodynamics.client.blood.BloodColors");
            Field palettesField = colors.getDeclaredField("PALETTES");
            palettesField.setAccessible(true);
            Object[] palettes = (Object[]) palettesField.get(null);
            if (palettes == null || palettes.length == 0 || palettes[0] == null) return;

            Object red = palettes[0];
            setFloatArray(red, "fresh", 0.43f, 0.23f, 0.12f);
            setFloatArray(red, "dark", 0.29f, 0.14f, 0.07f);
            setFloatArray(red, "dried", 0.19f, 0.11f, 0.065f);
            setFloatArray(red, "droplet", 0.48f, 0.25f, 0.12f);
            setIntArray(red, "cloud", 104, 55, 27);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Impossibile applicare la palette marrone di Hemodynamics", ex);
        }
    }

    private static void setFloatArray(Object target, String name, float r, float g, float b)
            throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        float[] values = (float[]) field.get(target);
        if (values != null && values.length >= 3) {
            values[0] = r;
            values[1] = g;
            values[2] = b;
        }
    }

    private static void setIntArray(Object target, String name, int r, int g, int b)
            throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        int[] values = (int[]) field.get(target);
        if (values != null && values.length >= 3) {
            values[0] = r;
            values[1] = g;
            values[2] = b;
        }
    }
}
