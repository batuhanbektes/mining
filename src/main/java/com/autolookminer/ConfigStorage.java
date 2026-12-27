package com.autolookminer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Objects;

/** JSON okuma/yazma ve doğrulama. */
public class ConfigStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;

    public ConfigStorage(Path file) {
        this.file = file;
    }

    public ModConfig load() {
        ModConfig config = null;
        if (Files.exists(file)) {
            try {
                config = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), ModConfig.class);
            } catch (IOException | JsonParseException e) {
                System.err.println("[AutoLookMiner] Config okunamadı: " + e.getMessage());
                backup();
            }
        }
        return sanitize(config == null ? new ModConfig() : config);
    }

    public void save(ModConfig config) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(config), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[AutoLookMiner] Config kaydedilemedi: " + e.getMessage());
        }
    }

    public static String toJson(Profile profile) {
        return GSON.toJson(profile);
    }

    /** Geçersiz metinde IllegalArgumentException fırlatır. */
    public static Profile profileFromJson(String json) {
        try {
            Profile profile = GSON.fromJson(json, Profile.class);
            if (profile == null || profile.steps == null || profile.steps.isEmpty()) {
                throw new IllegalArgumentException("Adım listesi yok");
            }
            return sanitize(profile);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Geçersiz JSON", e);
        }
    }

    /** Bozuk dosyanın üzerine yazılmadan önce kopyasını sakla. */
    private void backup() {
        try {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[AutoLookMiner] Yedek alınamadı: " + e.getMessage());
        }
    }

    private static Profile sanitize(Profile p) {
        if (p.name == null || p.name.isBlank()) p.name = "profil";
        if (p.steps == null) p.steps = new ArrayList<>();
        p.steps.removeIf(Objects::isNull);
        p.steps.replaceAll(s -> new Step(finite(s.yaw, 0), finite(s.pitch, 0), s.duration));
        return p;
    }

    private static float finite(float v, float fallback) {
        return Float.isFinite(v) ? v : fallback;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, finite(v, min)));
    }

    static ModConfig sanitize(ModConfig c) {
        ModConfig d = new ModConfig();
        if (c.loopMode == null) c.loopMode = d.loopMode;
        if (c.transition == null) c.transition = d.transition;
        if (c.onDamage == null) c.onDamage = d.onDamage;
        if (c.onMouse == null) c.onMouse = d.onMouse;
        if (c.onMovement == null) c.onMovement = d.onMovement;
        c.defaultDuration = Math.max(1, c.defaultDuration);
        c.smoothSpeed = clamp(c.smoothSpeed, 0.05f, 1f);
        c.yawJitter = clamp(c.yawJitter, 0f, 45f);
        c.pitchJitter = clamp(c.pitchJitter, 0f, 45f);
        c.durationJitter = Math.max(0, c.durationJitter);
        c.mouseThreshold = clamp(c.mouseThreshold, 0.2f, 90f);
        c.resumeDelay = Math.max(1, c.resumeDelay);
        c.maxDrift = clamp(c.maxDrift, 0f, 64f);
        if (c.profiles == null) c.profiles = new ArrayList<>();
        c.profiles.removeIf(Objects::isNull);
        c.profiles.forEach(ConfigStorage::sanitize);
        if (c.profiles.isEmpty()) c.profiles.add(new Profile("farm_a"));
        if (c.profiles.stream().noneMatch(p -> p.name.equals(c.activeProfile))) {
            c.activeProfile = c.profiles.get(0).name;
        }
        return c;
    }
}
