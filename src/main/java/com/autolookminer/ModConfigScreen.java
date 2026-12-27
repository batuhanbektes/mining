package com.autolookminer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Üç sekmeli ayar ekranı: Genel, Güvenlik, Desen. 320x240 GUI alanına sığar. */
public class ModConfigScreen extends Screen {
    private static final int ROWS = 4;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int RED = 0xFFFF5555;

    private enum Tab { GENERAL, SAFETY, PATTERN }

    private record Label(String text, int x, int y) {}

    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private Tab tab = Tab.GENERAL;
    private int page;
    private int editing = -1;
    private String draftYaw = "0", draftPitch = "0", draftDuration = "";
    private String status = "";

    public ModConfigScreen(Screen parent) {
        super(Component.literal("AutoLookMiner"));
        this.parent = parent;
    }

    private static PatternManager patterns() { return AutoLookMiner.patterns(); }

    @Override
    protected void init() {
        labels.clear();
        int left = width / 2 - 155;
        button(left, 18, 100, "Genel", () -> show(Tab.GENERAL)).active = tab != Tab.GENERAL;
        button(left + 105, 18, 100, "Güvenlik", () -> show(Tab.SAFETY)).active = tab != Tab.SAFETY;
        button(left + 210, 18, 100, "Desen", () -> show(Tab.PATTERN)).active = tab != Tab.PATTERN;

        switch (tab) {
            case GENERAL -> initGeneral(left);
            case SAFETY -> initSafety(left);
            case PATTERN -> initPattern(left);
        }
        button(width / 2 - 75, height - 22, 150, "Tamam", this::onClose);
    }

    private void initGeneral(int x) {
        ModConfig c = patterns().config();
        toggle(x, 48, 150, () -> "Durum: " + (AutoLookMiner.controller().isRunning() ? "AKTİF" : "PASİF"),
                () -> AutoLookMiner.controller().toggle(minecraft));
        toggle(x, 70, 150, () -> "Döngü: " + switch (c.loopMode) {
            case LOOP -> "Tekrarlı";
            case ONCE -> "Tek sefer";
            case PING_PONG -> "Ping-pong";
        }, () -> c.loopMode = next(c.loopMode));
        toggle(x, 92, 150, () -> "Geçiş: " + (c.transition == ModConfig.Transition.SNAP ? "Anlık" : "Yumuşak"),
                () -> c.transition = next(c.transition));
        toggle(x, 114, 150, () -> "Dönerken kaz: " + yesNo(c.attackWhileTurning),
                () -> c.attackWhileTurning = !c.attackWhileTurning);

        field(x, 48, "Varsayılan süre", String.valueOf(c.defaultDuration), v -> c.defaultDuration = ticks(v, 1));
        field(x, 70, "Dönüş hızı 0.05-1", String.valueOf(c.smoothSpeed), v -> c.smoothSpeed = number(v, 0.05f, 1));
        field(x, 92, "Yaw sapması ±°", String.valueOf(c.yawJitter), v -> c.yawJitter = number(v, 0, 45));
        field(x, 114, "Pitch sapması ±°", String.valueOf(c.pitchJitter), v -> c.pitchJitter = number(v, 0, 45));
        field(x, 136, "Süre sapması ±", String.valueOf(c.durationJitter), v -> c.durationJitter = ticks(v, 0));
        labels.add(new Label("Süre: tick (40) veya saniye (2s)", x, 166));
    }

    private void initSafety(int x) {
        ModConfig c = patterns().config();
        toggle(x, 48, 150, () -> "Hasar: " + name(c.onDamage), () -> c.onDamage = next(c.onDamage));
        toggle(x, 70, 150, () -> "Fare: " + name(c.onMouse), () -> c.onMouse = next(c.onMouse));
        toggle(x, 92, 150, () -> "Hareket tuşu: " + name(c.onMovement), () -> c.onMovement = next(c.onMovement));
        toggle(x, 114, 150, () -> "Menüde duraklat: " + yesNo(c.pauseOnScreen),
                () -> c.pauseOnScreen = !c.pauseOnScreen);

        field(x, 48, "Fare eşiği °", String.valueOf(c.mouseThreshold), v -> c.mouseThreshold = number(v, 0.2f, 90));
        field(x, 70, "Bekleme süresi", String.valueOf(c.resumeDelay), v -> c.resumeDelay = ticks(v, 1));
        field(x, 92, "Maks. kayma (blok)", String.valueOf(c.maxDrift), v -> c.maxDrift = number(v, 0, 64));
    }

    private void initPattern(int x) {
        PatternManager pm = patterns();
        button(x, 42, 20, "<", () -> switchProfile(() -> pm.cycleProfile(-1)));
        labels.add(new Label(font.plainSubstrByWidth(pm.active().name, 100), x + 26, 48));
        button(x + 130, 42, 20, ">", () -> switchProfile(() -> pm.cycleProfile(1)));
        button(x + 154, 42, 50, "Yeni", () -> switchProfile(() -> pm.createProfile("profil")));
        button(x + 207, 42, 55, "Kopyala", () -> switchProfile(pm::copyProfile));
        button(x + 265, 42, 45, "Sil", () -> switchProfile(pm::deleteProfile))
                .active = pm.config().profiles.size() > 1;

        EditBox nameBox = box(x, 64, 100, pm.active().name, "ad");
        button(x + 103, 64, 47, "Adlandır", () -> {
            pm.renameProfile(nameBox.getValue());
            rebuildWidgets();
        });
        button(x + 154, 64, 76, "Dışa aktar", () -> {
            minecraft.keyboardHandler.setClipboard(ConfigStorage.toJson(pm.active()));
            status = "JSON panoya kopyalandı";
        });
        button(x + 233, 64, 77, "İçe aktar", () -> {
            try {
                pm.importProfile(minecraft.keyboardHandler.getClipboard());
                status = "Profil içe aktarıldı";
                resetEditor();
            } catch (IllegalArgumentException e) {
                status = "İçe aktarılamadı: " + e.getMessage();
            }
            rebuildWidgets();
        });

        List<Step> steps = pm.steps();
        int pages = Math.max(1, (steps.size() + ROWS - 1) / ROWS);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int row = 0; row < ROWS && page * ROWS + row < steps.size(); row++) {
            int i = page * ROWS + row;
            int y = 87 + row * 20;
            Step s = steps.get(i);
            labels.add(new Label(String.format(Locale.ROOT, "%d. yaw %.1f  pitch %.1f  %dt",
                    i + 1, s.yaw, s.pitch, s.duration), x, y + 6));
            button(x + 206, y, 35, "Düz.", () -> {
                editing = i;
                draftYaw = String.valueOf(s.yaw);
                draftPitch = String.valueOf(s.pitch);
                draftDuration = String.valueOf(s.duration);
                rebuildWidgets();
            });
            button(x + 244, y, 20, "▲", () -> reorder(() -> pm.moveStep(i, -1))).active = i > 0;
            button(x + 267, y, 20, "▼", () -> reorder(() -> pm.moveStep(i, 1))).active = i < steps.size() - 1;
            button(x + 290, y, 20, "✕", () -> reorder(() -> pm.removeStep(i)));
        }
        button(x, 168, 20, "<", () -> turnPage(-1)).active = page > 0;
        labels.add(new Label((page + 1) + "/" + pages, x + 28, 174));
        button(x + 56, 168, 20, ">", () -> turnPage(1)).active = page < pages - 1;

        if (draftDuration.isEmpty()) draftDuration = String.valueOf(pm.config().defaultDuration);
        box(x, 192, 55, draftYaw, "yaw").setResponder(v -> draftYaw = v);
        box(x + 58, 192, 55, draftPitch, "pitch").setResponder(v -> draftPitch = v);
        box(x + 116, 192, 50, draftDuration, "süre").setResponder(v -> draftDuration = v);
        button(x + 170, 192, 70, editing < 0 ? "Ekle" : "Güncelle", this::submitStep);
        button(x + 243, 192, 67, "Bakışı al", () -> {
            LocalPlayer player = minecraft.player;
            if (player == null) {
                status = "Önce bir dünyaya gir";
                return;
            }
            draftYaw = String.format(Locale.ROOT, "%.1f", AngleMath.wrap(player.getYRot()));
            draftPitch = String.format(Locale.ROOT, "%.1f", player.getXRot());
            rebuildWidgets();
        });
    }

    private void submitStep() {
        try {
            Step step = new Step(number(draftYaw, -36000, 36000), number(draftPitch, -90, 90),
                    ticks(draftDuration, 1));
            if (editing < 0) patterns().addStep(step);
            else patterns().setStep(editing, step);
            status = "";
            resetEditor();
            rebuildWidgets();
        } catch (IllegalArgumentException e) {
            status = "Geçersiz değer (pitch -90..90)";
        }
    }

    private void resetEditor() {
        editing = -1;
        draftYaw = "0";
        draftPitch = "0";
        draftDuration = "";
    }

    private void switchProfile(Runnable action) {
        action.run();
        page = 0;
        resetEditor();
        rebuildWidgets();
    }

    private void reorder(Runnable action) {
        action.run();
        resetEditor();
        rebuildWidgets();
    }

    private void turnPage(int offset) {
        page += offset;
        rebuildWidgets();
    }

    private void show(Tab next) {
        tab = next;
        status = "";
        rebuildWidgets();
    }

    private Button button(int x, int y, int w, String text, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    private void toggle(int x, int y, int w, Supplier<String> text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text.get()), b -> {
            action.run();
            b.setMessage(Component.literal(text.get()));
        }).bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, int w, String value, String hint) {
        EditBox box = new EditBox(font, x, y, w, 20, Component.literal(hint));
        box.setMaxLength(32);
        box.setValue(value);
        box.setHint(Component.literal(hint));
        return addRenderableWidget(box);
    }

    /** Sağ sütunda etiketli alan; geçerli değer anında uygulanır. */
    private void field(int left, int y, String label, String value, Consumer<String> apply) {
        labels.add(new Label(label, left + 156, y + 6));
        EditBox box = box(left + 260, y, 50, value, "");
        box.setResponder(v -> {
            try {
                apply.accept(v);
                box.setTextColor(WHITE);
            } catch (IllegalArgumentException e) {
                box.setTextColor(RED);
            }
        });
    }

    private static float number(String text, float min, float max) {
        float v = Float.parseFloat(text.trim().replace(',', '.'));
        if (!(v >= min && v <= max)) throw new IllegalArgumentException("aralık dışı");
        return v;
    }

    /** "40" = 40 tick, "2s" veya "2.5s" = saniye. */
    private static int ticks(String text, int min) {
        String t = text.trim().toLowerCase(Locale.ROOT);
        int v = t.endsWith("s")
                ? Math.round(number(t.substring(0, t.length() - 1), 0, 3600) * 20)
                : Integer.parseInt(t);
        if (v < min) throw new IllegalArgumentException("çok küçük");
        return v;
    }

    private static <E extends Enum<E>> E next(E value) {
        E[] all = value.getDeclaringClass().getEnumConstants();
        return all[(value.ordinal() + 1) % all.length];
    }

    private static String yesNo(boolean b) { return b ? "Evet" : "Hayır"; }

    private static String name(ModConfig.Reaction r) {
        return switch (r) {
            case OFF -> "Yok say";
            case PAUSE -> "Bekle";
            case STOP -> "Durdur";
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(font, title, (width - font.width(title)) / 2, 6, WHITE, true);
        for (Label label : labels) {
            graphics.text(font, label.text(), label.x(), label.y(), WHITE, true);
        }
        if (!status.isEmpty()) {
            graphics.text(font, status, (width - font.width(status)) / 2, height - 34, 0xFFFFFF55, true);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        patterns().save();
        minecraft.gui.setScreen(parent);
    }
}
