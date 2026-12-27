package com.autolookminer;

/** Desendeki tek adım: hedef bakış yönü ve kazma süresi (tick). */
public class Step {
    public float yaw;
    public float pitch;
    public int duration = 40;

    public Step() {}

    public Step(float yaw, float pitch, int duration) {
        this.yaw = AngleMath.wrap(yaw);
        this.pitch = AngleMath.clampPitch(pitch);
        this.duration = Math.max(1, duration);
    }

    public Step copy() {
        return new Step(yaw, pitch, duration);
    }
}
