package com.autolookminer;

import java.util.ArrayList;
import java.util.List;

/** config/autolookminer.json dosyasının yapısı. */
public class ModConfig {
    public enum LoopMode { LOOP, ONCE, PING_PONG }
    public enum Transition { SNAP, SMOOTH }
    public enum Reaction { OFF, PAUSE, STOP }

    public int defaultDuration = 40;
    public LoopMode loopMode = LoopMode.LOOP;
    public Transition transition = Transition.SMOOTH;
    /** Her tick kalan açının ne kadarı dönülsün (0.05 - 1.0). */
    public float smoothSpeed = 0.35f;
    public boolean attackWhileTurning = false;

    public float yawJitter = 0f;
    public float pitchJitter = 0f;
    public int durationJitter = 0;

    public boolean pauseOnScreen = true;
    public Reaction onDamage = Reaction.STOP;
    public Reaction onMouse = Reaction.PAUSE;
    public Reaction onMovement = Reaction.STOP;
    public float mouseThreshold = 2.0f;
    public int resumeDelay = 40;
    /** Başlangıçtan bu kadar blok uzaklaşılırsa dur. 0 = kapalı. */
    public float maxDrift = 1.0f;

    public String activeProfile = "farm_a";
    public List<Profile> profiles = new ArrayList<>();
}
