package com.eqsual.cosmetics.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.DoubleFunction;

/** Theme-aware slider with the label above a slim track. */
final class ThemedSlider extends SliderWidget {
    private final DoubleFunction<Text> label;
    private final Consumer<Double> apply;

    ThemedSlider(int x, int y, int w, int h, double value, DoubleFunction<Text> label, Consumer<Double> apply) {
        super(x, y, w, h, Text.empty(), value);
        this.label = label;
        this.apply = apply;
        updateMessage();
    }

    /** Set the value from code (no callback). */
    void set(double v) {
        this.value = Math.max(0.0, Math.min(1.0, v));
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(label.apply(this.value));
    }

    @Override
    protected void applyValue() {
        apply.accept(this.value);
    }

    @Override
    public void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        ctx.drawText(MinecraftClient.getInstance().textRenderer, getMessage(), x, y, t.text, false);
        int ty = y + h - 6;
        UiDraw.rrect(ctx, x, ty, w, 4, 2, t.track);
        int hx = x + (int) (this.value * (w - 8));
        UiDraw.rrect(ctx, x, ty, Math.max(4, hx - x + 4), 4, 2, t.accent);
        boolean hot = isHovered() || isFocused();
        UiDraw.card(ctx, hx, ty - 3, 8, 10, t.kitty ? 4 : 2, hot ? t.accentHover : t.accent, hot ? t.card : t.onAccent);
    }
}
