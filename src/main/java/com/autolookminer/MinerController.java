package com.autolookminer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.concurrent.ThreadLocalRandom;

/** Tick döngüsü: döndür, kaz, sıradaki adıma geç, güvenlik denetimleri. */
public class MinerController {
    private final PatternManager patterns;
    private final StepCursor cursor = new StepCursor();

    private boolean running;
    private boolean holdingAttack;
    private LocalPlayer owner;
    private int seenRevision;

    private Step target;          // sapma uygulanmış hedef
    private boolean turning;
    private int ticksLeft;
    private int pauseTicks;

    private float expectedYaw;
    private float expectedPitch;
    private float lastHealth;
    private double anchorX, anchorY, anchorZ;

    public MinerController(PatternManager patterns) {
        this.patterns = patterns;
    }

    public boolean isRunning() { return running; }

    public void toggle(Minecraft client) {
        if (running) stop(client, "kapatıldı");
        else start(client);
    }

    private void start(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) return;
        if (patterns.steps().isEmpty()) {
            message(client, "Desen boş: J ile açı kaydet");
            return;
        }
        running = true;
        owner = player;
        pauseTicks = 0;
        seenRevision = patterns.revision();
        cursor.reset();
        target = null;
        remember(player);
        lastHealth = health(player);
        anchor(player);
        message(client, "AÇIK (" + patterns.active().name + ")");
    }

    public void stop(Minecraft client, String reason) {
        if (!running) return;
        running = false;
        owner = null;
        releaseAttack(client);
        message(client, "KAPALI: " + reason);
    }

    public void tick(Minecraft client) {
        if (!running) return;
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null) {
            stop(client, "dünyadan çıkıldı");
            return;
        }
        if (player != owner) {
            stop(client, "oyuncu yeniden oluştu / boyut değişti");
            return;
        }
        if (!player.isAlive()) {
            stop(client, "öldün");
            return;
        }
        ModConfig config = patterns.config();

        // Hasar, ekran açıkken de denetlenir.
        float health = health(player);
        boolean hurt = health < lastHealth;
        lastHealth = health;
        if (hurt && react(client, config.onDamage, "hasar alındı")) return;

        boolean screenOpen = client.gui.screen() != null;
        if (config.pauseOnScreen && (screenOpen || !client.mouseHandler.isMouseGrabbed())) {
            releaseAttack(client);
            remember(player);
            return;
        }

        if (!screenOpen) {
            if (movementPressed(client.options)) {
                anchor(player); // kullanıcının kendi hareketi sapma sayılmaz
                if (react(client, config.onMovement, "hareket tuşu")) return;
            }
            boolean mouseMoved =
                    Math.abs(AngleMath.wrap(player.getYRot() - expectedYaw)) > config.mouseThreshold
                    || Math.abs(player.getXRot() - expectedPitch) > config.mouseThreshold;
            if (mouseMoved) {
                if (react(client, config.onMouse, "fare oynatıldı")) return;
                if (config.onMouse == ModConfig.Reaction.PAUSE) remember(player);
            }
        }

        if (config.maxDrift > 0
                && player.distanceToSqr(anchorX, anchorY, anchorZ) > config.maxDrift * config.maxDrift) {
            stop(client, "konum değişti");
            return;
        }

        if (pauseTicks > 0) {
            pauseTicks--;
            releaseAttack(client);
            remember(player);
            return;
        }

        if (patterns.revision() != seenRevision) {
            seenRevision = patterns.revision();
            cursor.reset();
            target = null;
        }
        if (patterns.steps().isEmpty()) {
            stop(client, "desen boş");
            return;
        }
        if (target == null) beginStep();

        rotate(player, config);

        if (!turning || config.attackWhileTurning) holdAttack(client);
        else releaseAttack(client);

        if (!turning && --ticksLeft <= 0) {
            if (cursor.advance(patterns.steps().size(), config.loopMode)) beginStep();
            else stop(client, "desen tamamlandı");
        }
    }

    private void beginStep() {
        ModConfig config = patterns.config();
        Step step = patterns.steps().get(cursor.index());
        int jitter = config.durationJitter;
        int duration = step.duration + (jitter == 0 ? 0 : ThreadLocalRandom.current().nextInt(-jitter, jitter + 1));
        target = new Step(step.yaw + spread(config.yawJitter), step.pitch + spread(config.pitchJitter), duration);
        ticksLeft = target.duration;
        turning = true;
    }

    private static float spread(float range) {
        return (ThreadLocalRandom.current().nextFloat() * 2f - 1f) * range;
    }

    private void rotate(LocalPlayer player, ModConfig config) {
        float factor = config.transition == ModConfig.Transition.SNAP ? 1f : config.smoothSpeed;
        float yaw = AngleMath.approach(player.getYRot(), target.yaw, factor);
        float pitch = AngleMath.clampPitch(AngleMath.approach(player.getXRot(), target.pitch, factor));
        player.setYRot(yaw);
        player.setXRot(pitch);
        remember(player);
        turning = !AngleMath.reached(yaw, target.yaw) || !AngleMath.reached(pitch, target.pitch);
    }

    /** true: mod durdu. PAUSE ise bekleme sayacı yenilenir. */
    private boolean react(Minecraft client, ModConfig.Reaction reaction, String reason) {
        switch (reaction) {
            case STOP -> {
                stop(client, reason);
                return true;
            }
            case PAUSE -> {
                if (pauseTicks == 0) message(client, "Bekliyor: " + reason);
                pauseTicks = patterns.config().resumeDelay;
            }
            case OFF -> { }
        }
        return false;
    }

    private void holdAttack(Minecraft client) {
        client.options.keyAttack.setDown(true);
        holdingAttack = true;
    }

    /** Yalnızca modun bastığı tuşu bırakır. */
    private void releaseAttack(Minecraft client) {
        if (!holdingAttack) return;
        client.options.keyAttack.setDown(false);
        holdingAttack = false;
    }

    private static boolean movementPressed(Options o) {
        return o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown()
                || o.keyRight.isDown() || o.keyJump.isDown() || o.keyShift.isDown();
    }

    private static float health(LocalPlayer player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    private void remember(LocalPlayer player) {
        expectedYaw = player.getYRot();
        expectedPitch = player.getXRot();
    }

    private void anchor(LocalPlayer player) {
        anchorX = player.getX();
        anchorY = player.getY();
        anchorZ = player.getZ();
    }

    static void message(Minecraft client, String text) {
        if (client.player != null) {
            client.player.sendOverlayMessage(Component.literal("AutoLookMiner " + text));
        }
    }
}
