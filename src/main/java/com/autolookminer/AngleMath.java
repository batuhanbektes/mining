package com.autolookminer;

public final class AngleMath {
    private static final float MIN_STEP = 0.5f;

    private AngleMath() {}

    /** Açıyı [-180, 180) aralığına sarar. */
    public static float wrap(float degrees) {
        float d = degrees % 360f;
        if (d >= 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    public static float clampPitch(float pitch) {
        return Math.max(-90f, Math.min(90f, pitch));
    }

    /**
     * current değerini target yönünde en kısa yoldan ilerletir.
     * Sonuç sarılmaz: oyuncunun yaw değeri sürekli kalır, 360° sıçrama olmaz.
     */
    public static float approach(float current, float target, float factor) {
        float delta = wrap(target - current);
        float step = delta * factor;
        if (Math.abs(step) < MIN_STEP) {
            step = Math.copySign(Math.min(MIN_STEP, Math.abs(delta)), delta);
        }
        return current + step;
    }

    public static boolean reached(float current, float target) {
        return Math.abs(wrap(target - current)) < 0.05f;
    }
}
