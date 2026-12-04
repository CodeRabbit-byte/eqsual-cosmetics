package com.eqsual.cosmetics.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;

/**
 * Theme-aware button with an animated hover blend. {@code primary} buttons use the accent colour.
 *
 * <p>1.21.11: {@code renderWidget} is final and calls {@code drawIcon}, so the custom look is drawn there. The
 * chat-text type is written out in full because {@code ButtonWidget} now has a nested class called {@code Text}.
 */
final class ThemedButton extends ButtonWidget {
    private final boolean primary;
    private float hover;

    ThemedButton(int x, int y, int w, int h, net.minecraft.text.Text message, PressAction onPress, boolean primary) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION_SUPPLIER);
        this.primary = primary;
    }

    @Override
    protected void drawIcon(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        hover += ((isHovered() && active ? 1f : 0f) - hover) * 0.3f;

        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int border, bg, fg;
        if (!active) {
            border = t.border;
            bg = t.panelAlt;
            fg = t.dim;
        } else if (primary) {
            border = bg = Theme.lerp(t.accent, t.accentHover, hover);
            fg = t.onAccent;
        } else {
            border = Theme.lerp(t.border, t.accent, hover);
            bg = Theme.lerp(t.card, t.cardHover, hover);
            fg = t.text;
        }
        UiDraw.card(ctx, x, y, w, h, t.buttonRadius(h), border, bg);
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        net.minecraft.text.Text msg = getMessage();
        int tw = tr.getWidth(msg);
        net.minecraft.text.Text shown = tw > w - 6 ? net.minecraft.text.Text.literal(tr.trimToWidth(msg.getString(), w - 6)) : msg;
        ctx.drawText(tr, shown, x + (w - tr.getWidth(shown)) / 2, y + (h - 8) / 2, fg, false);
    }
}
