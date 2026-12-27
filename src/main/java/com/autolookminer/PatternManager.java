package com.autolookminer;

import java.util.Collections;
import java.util.List;

/** Profil ve adım işlemleri. Her değişiklik diske kaydedilir. */
public class PatternManager {
    private final ModConfig config;
    private final ConfigStorage storage;
    private int revision;

    public PatternManager(ModConfig config, ConfigStorage storage) {
        this.config = config;
        this.storage = storage;
    }

    public ModConfig config() { return config; }

    /** Desen değiştikçe artar; denetleyici döngüyü baştan başlatır. */
    public int revision() { return revision; }

    public void save() { storage.save(config); }

    public Profile active() {
        for (Profile p : config.profiles) {
            if (p.name.equals(config.activeProfile)) return p;
        }
        return config.profiles.get(0);
    }

    public List<Step> steps() { return active().steps; }

    private void changed() {
        revision++;
        save();
    }

    public void addStep(Step step) {
        steps().add(step);
        changed();
    }

    public void setStep(int index, Step step) {
        if (index < 0 || index >= steps().size()) return;
        steps().set(index, step);
        changed();
    }

    public void removeStep(int index) {
        if (index < 0 || index >= steps().size()) return;
        steps().remove(index);
        changed();
    }

    public void moveStep(int index, int offset) {
        int target = index + offset;
        if (index < 0 || index >= steps().size() || target < 0 || target >= steps().size()) return;
        Collections.swap(steps(), index, target);
        changed();
    }

    public void cycleProfile(int offset) {
        int size = config.profiles.size();
        int i = config.profiles.indexOf(active());
        config.activeProfile = config.profiles.get(Math.floorMod(i + offset, size)).name;
        changed();
    }

    public void createProfile(String name) {
        add(new Profile(uniqueName(name, null)));
    }

    public void copyProfile() {
        Profile copy = new Profile(uniqueName(active().name + "_kopya", null));
        active().steps.forEach(s -> copy.steps.add(s.copy()));
        add(copy);
    }

    public void renameProfile(String name) {
        if (name == null || name.isBlank()) return;
        Profile p = active();
        p.name = uniqueName(name.trim(), p);
        config.activeProfile = p.name;
        save();
    }

    public void deleteProfile() {
        if (config.profiles.size() <= 1) return;
        config.profiles.remove(active());
        config.activeProfile = config.profiles.get(0).name;
        changed();
    }

    public void importProfile(String json) {
        Profile p = ConfigStorage.profileFromJson(json);
        p.name = uniqueName(p.name, null);
        add(p);
    }

    private void add(Profile p) {
        config.profiles.add(p);
        config.activeProfile = p.name;
        changed();
    }

    private String uniqueName(String wanted, Profile self) {
        String base = wanted == null || wanted.isBlank() ? "profil" : wanted.trim();
        String name = base;
        for (int n = 2; taken(name, self); n++) name = base + "_" + n;
        return name;
    }

    private boolean taken(String name, Profile self) {
        return config.profiles.stream().anyMatch(p -> p != self && p.name.equals(name));
    }
}
