package com.eqsual.cosmetics.gui;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.cosmetic.CosmeticCategories;
import com.eqsual.cosmetics.cosmetic.CosmeticRegistry;
import com.eqsual.cosmetics.state.CosmeticState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The cosmetic selection menu: category filters, search, scrollable grid, 3D player preview with
 * hover/selection try-on, and Equip / Unequip.
 *
 * Nothing is selected or equipped until the player picks something. Selecting only previews;
 * Equip (or double-click) commits.
 */
public class CosmeticMenuScreen extends Screen {
    private static final int CELL_W = 74;
    private static final int CELL_H = 66;
    private static final int GAP = 4;
    private static final int PILL_H = 14;

    private TextFieldWidget search;
    private ButtonWidget equipButton;
    private ButtonWidget unequipButton;

    private String searchText = "";
    private String filter = CosmeticCategories.ALL;
    @Nullable
    private String selectedKey = CosmeticState.equippedKey();   // null on first use: nothing selected
    @Nullable
    private String hoveredKey;
    private double scroll;
    private int maxScroll;
    private List<Cosmetic> visible = List.of();

    // layout
    private int panelX, panelY, panelW, panelH;
    private int leftX, leftY, leftW, leftBottom;
    private int rightX, rightW;
    private int gridX, gridY, gridW, gridH;
    private final List<Pill> pills = new ArrayList<>();

    private record Pill(String filter, int x, int y, int w) {
    }

    public CosmeticMenuScreen() {
        super(Text.literal("eqsual Cosmetics"));
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void init() {
        panelW = Math.min(width - 16, 480);
        panelH = Math.min(height - 16, 290);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        int headerH = 34;
        leftX = panelX + 8;
        leftY = panelY + headerH;
        leftW = 140;
        leftBottom = panelY + panelH - 8;
        rightX = leftX + leftW + 8;
        rightW = panelX + panelW - 8 - rightX;

        search = new TextFieldWidget(textRenderer, panelX + panelW - 8 - 132, panelY + 9, 132, 16,
                Text.translatable("eqsual_cosmetics.menu.search"));
        search.setPlaceholder(Text.translatable("eqsual_cosmetics.menu.search").formatted(Formatting.DARK_GRAY));
        search.setMaxLength(32);
        search.setText(searchText);
        search.setChangedListener(s -> {
            searchText = s;
            scroll = 0;
            refilter();
        });
        addDrawableChild(search);

        int unequipY = leftBottom - 20;
        int equipY = unequipY - 22;
        equipButton = addDrawableChild(ButtonWidget.builder(Text.translatable("eqsual_cosmetics.menu.equip"),
                b -> equipSelected()).dimensions(leftX, equipY, leftW, 20).build());
        unequipButton = addDrawableChild(ButtonWidget.builder(Text.translatable("eqsual_cosmetics.menu.unequip"),
                b -> unequip()).dimensions(leftX, unequipY, leftW, 20).build());

        layoutPills();
        refilter();
        updateButtons();
    }

    private void layoutPills() {
        pills.clear();
        int x = rightX;
        int y = leftY;
        for (String f : CosmeticCategories.filters()) {
            int w = textRenderer.getWidth(CosmeticCategories.label(f)) + 12;
            if (x + w > rightX + rightW && x != rightX) {
                x = rightX;
                y += PILL_H + 3;
            }
            pills.add(new Pill(f, x, y, w));
            x += w + 3;
        }
        gridX = rightX;
        gridY = y + PILL_H + 6;
        gridW = rightW;
        gridH = leftBottom - gridY;
    }

    private void refilter() {
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        List<Cosmetic> out = new ArrayList<>();
        for (Cosmetic c : CosmeticRegistry.all()) {
            if (!CosmeticCategories.matches(c, filter)) {
                continue;
            }
            if (!q.isEmpty() && !matchesQuery(c, q)) {
                continue;
            }
            out.add(c);
        }
        visible = out;
        clampScroll();
    }

    private boolean matchesQuery(Cosmetic c, String q) {
        if (c.name().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        if (CosmeticCategories.label(c.definition().category()).getString().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        for (String tag : c.definition().tags()) {
            if (tag.contains(q)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ actions

    private void equipSelected() {
        if (selectedKey != null) {
            CosmeticState.equip(selectedKey);
            click();
            updateButtons();
        }
    }

    private void unequip() {
        CosmeticState.unequip();
        click();
        updateButtons();
    }

    private void click() {
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private void updateButtons() {
        boolean canEquip = selectedKey != null && !CosmeticState.isEquipped(selectedKey);
        equipButton.active = canEquip;
        equipButton.setMessage(Text.translatable(selectedKey != null && CosmeticState.isEquipped(selectedKey)
                ? "eqsual_cosmetics.menu.equipped" : "eqsual_cosmetics.menu.equip"));
        unequipButton.active = CosmeticState.equippedKey() != null;
    }

    @Override
    public void tick() {
        updateButtons();
    }

    // ------------------------------------------------------------------ grid maths

    private int columns() {
        return Math.max(1, (gridW - 8 + GAP) / (CELL_W + GAP));
    }

    private int gridOffsetX() {
        int cols = columns();
        int used = cols * CELL_W + (cols - 1) * GAP;
        return gridX + Math.max(0, (gridW - 8 - used) / 2);
    }

    private void clampScroll() {
        int rows = (visible.size() + columns() - 1) / columns();
        int content = Math.max(0, rows * (CELL_H + GAP) - GAP);
        maxScroll = Math.max(0, content - gridH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
    }

    @Nullable
    private Cosmetic cosmeticAt(double mx, double my) {
        if (mx < gridX || mx >= gridX + gridW - 8 || my < gridY || my >= gridY + gridH) {
            return null;
        }
        int cols = columns();
        double lx = mx - gridOffsetX();
        double ly = my - gridY + scroll;
        if (lx < 0 || ly < 0) {
            return null;
        }
        int col = (int) (lx / (CELL_W + GAP));
        int row = (int) (ly / (CELL_H + GAP));
        if (col >= cols || lx % (CELL_W + GAP) >= CELL_W || ly % (CELL_H + GAP) >= CELL_H) {
            return null;
        }
        int index = row * cols + col;
        return index >= 0 && index < visible.size() ? visible.get(index) : null;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() != 0) {
            return false;
        }
        double mx = click.x();
        double my = click.y();

        for (Pill pill : pills) {
            if (mx >= pill.x && mx < pill.x + pill.w && my >= pill.y && my < pill.y + PILL_H) {
                filter = pill.filter;
                scroll = 0;
                refilter();
                click();
                return true;
            }
        }
        Cosmetic hit = cosmeticAt(mx, my);
        if (hit != null) {
            selectedKey = hit.key();
            if (doubled) {
                equipSelected();
            } else {
                click();
            }
            updateButtons();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= gridX && mouseX < gridX + gridW && mouseY >= gridY && mouseY < gridY + gridH) {
            scroll -= verticalAmount * 24;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void removed() {
        CosmeticState.setPreview(null);
        super.removed();
    }

    // ------------------------------------------------------------------ drawing
    // Custom panels are drawn in renderBackground so the vanilla widgets (search, buttons) end up on top.

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);

        hoveredKey = null;
        Cosmetic hover = cosmeticAt(mouseX, mouseY);
        if (hover != null) {
            hoveredKey = hover.key();
        }
        // try-on: hover first, then selection; otherwise whatever is equipped
        CosmeticState.setPreview(hoveredKey != null ? hoveredKey : selectedKey);

        drawPanel(ctx);
        drawHeader(ctx);
        drawPills(ctx, mouseX, mouseY);
        drawPreview(ctx, mouseX, mouseY);
        drawGrid(ctx, mouseX, mouseY);
    }

    private void drawPanel(DrawContext ctx) {
        ctx.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, MenuTheme.PANEL_BORDER);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, MenuTheme.PANEL);
        // accent strip, left-to-right gradient
        int segs = 48;
        for (int i = 0; i < segs; i++) {
            int x1 = panelX + i * panelW / segs;
            int x2 = panelX + (i + 1) * panelW / segs;
            ctx.fill(x1, panelY, x2, panelY + 2, MenuTheme.lerp(MenuTheme.ACCENT, MenuTheme.ACCENT_2, i / (float) segs));
        }
    }

    private void drawHeader(DrawContext ctx) {
        Text title = Text.literal("eqsual").formatted(Formatting.BOLD, Formatting.AQUA)
                .append(Text.literal(" Cosmetics").formatted(Formatting.BOLD, Formatting.WHITE));
        ctx.drawText(textRenderer, title, panelX + 10, panelY + 8, MenuTheme.TEXT, true);
        Text count = Text.translatable("eqsual_cosmetics.menu.count", visible.size(), CosmeticRegistry.all().size());
        ctx.drawText(textRenderer, count, panelX + 10, panelY + 20, MenuTheme.MUTED, false);
    }

    private void drawPills(DrawContext ctx, int mx, int my) {
        for (Pill pill : pills) {
            boolean active = pill.filter.equals(filter);
            boolean hover = mx >= pill.x && mx < pill.x + pill.w && my >= pill.y && my < pill.y + PILL_H;
            int bg = active ? MenuTheme.PILL_ACTIVE : hover ? MenuTheme.CELL_HOVER : MenuTheme.PILL;
            ctx.fill(pill.x, pill.y, pill.x + pill.w, pill.y + PILL_H, bg);
            if (active) {
                ctx.fill(pill.x, pill.y + PILL_H - 1, pill.x + pill.w, pill.y + PILL_H, MenuTheme.ACCENT_2);
            }
            ctx.drawCenteredTextWithShadow(textRenderer, CosmeticCategories.label(pill.filter),
                    pill.x + pill.w / 2, pill.y + 3, active ? MenuTheme.TEXT : MenuTheme.MUTED);
        }
    }

    private void drawPreview(DrawContext ctx, int mx, int my) {
        int top = leftY;
        int bottom = leftBottom - 20 - 22 - 20; // leave room for the name line + buttons
        ctx.fill(leftX, top, leftX + leftW, bottom, MenuTheme.INSET);
        ctx.fillGradient(leftX, top, leftX + leftW, bottom, 0x00000000, 0x553A1F6E);
        ctx.drawStrokedRectangle(leftX, top, leftW, bottom - top, MenuTheme.PANEL_BORDER);

        if (client != null && client.player != null) {
            int h = bottom - top;
            InventoryScreen.drawEntity(ctx, leftX + 4, top + 4, leftX + leftW - 4, bottom - 4,
                    (int) (h * 0.40f), 0.0625f, mx, my, client.player);
        }

        // name line
        String shownKey = hoveredKey != null ? hoveredKey : selectedKey;
        Cosmetic shown = CosmeticRegistry.get(shownKey);
        Text label;
        int color;
        if (shown != null) {
            label = Text.literal(shown.name());
            color = MenuTheme.TEXT;
        } else if (CosmeticState.equippedKey() == null) {
            label = Text.translatable("eqsual_cosmetics.menu.nothing_selected");
            color = MenuTheme.MUTED;
        } else {
            label = Text.translatable("eqsual_cosmetics.menu.nothing_selected");
            color = MenuTheme.MUTED;
        }
        ctx.drawCenteredTextWithShadow(textRenderer, label, leftX + leftW / 2, bottom + 5, color);
        if (shown != null && CosmeticState.isEquipped(shown.key())) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("eqsual_cosmetics.menu.equipped"),
                    leftX + leftW / 2, bottom + 15, MenuTheme.GREEN);
        } else if (shown == null && CosmeticState.equippedKey() == null) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("eqsual_cosmetics.menu.none_equipped"),
                    leftX + leftW / 2, bottom + 15, MenuTheme.MUTED);
        }
    }

    private void drawGrid(DrawContext ctx, int mx, int my) {
        ctx.fill(gridX, gridY, gridX + gridW, gridY + gridH, MenuTheme.INSET);
        ctx.enableScissor(gridX, gridY, gridX + gridW, gridY + gridH);

        if (visible.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("eqsual_cosmetics.menu.empty"),
                    gridX + gridW / 2, gridY + gridH / 2 - 4, MenuTheme.MUTED);
        }

        int cols = columns();
        int ox = gridOffsetX();
        for (int i = 0; i < visible.size(); i++) {
            Cosmetic c = visible.get(i);
            int x = ox + (i % cols) * (CELL_W + GAP);
            int y = gridY + (i / cols) * (CELL_H + GAP) - (int) scroll;
            if (y + CELL_H < gridY || y > gridY + gridH) {
                continue;
            }
            drawCell(ctx, c, x, y);
        }
        ctx.disableScissor();

        if (maxScroll > 0) {
            int trackX = gridX + gridW - 5;
            ctx.fill(trackX, gridY + 2, trackX + 3, gridY + gridH - 2, MenuTheme.PANEL);
            int thumbH = Math.max(16, (int) ((gridH - 4) * (gridH / (float) (gridH + maxScroll))));
            int thumbY = gridY + 2 + (int) ((gridH - 4 - thumbH) * (scroll / maxScroll));
            ctx.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, MenuTheme.ACCENT);
        }
    }

    private void drawCell(DrawContext ctx, Cosmetic c, int x, int y) {
        boolean selected = c.key().equals(selectedKey);
        boolean hovered = c.key().equals(hoveredKey);
        boolean equipped = CosmeticState.isEquipped(c.key());

        int bg = selected ? MenuTheme.CELL_SELECTED : hovered ? MenuTheme.CELL_HOVER : MenuTheme.CELL;
        ctx.fill(x, y, x + CELL_W, y + CELL_H, bg);
        if (selected) {
            ctx.drawStrokedRectangle(x, y, CELL_W, CELL_H, MenuTheme.ACCENT);
            ctx.drawStrokedRectangle(x + 1, y + 1, CELL_W - 2, CELL_H - 2, MenuTheme.ACCENT);
        } else if (hovered) {
            ctx.drawStrokedRectangle(x, y, CELL_W, CELL_H, MenuTheme.PANEL_BORDER);
        }

        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, c.definition().icon(),
                x + (CELL_W - 32) / 2, y + 6, 0f, 0f, 32, 32, 32, 32);

        if (c.definition().og()) {
            ctx.drawText(textRenderer, "OG", x + 4, y + 4, MenuTheme.GOLD, true);
        }
        if (equipped) {
            int bx = x + CELL_W - 13;
            int by = y + 4;
            ctx.fill(bx, by, bx + 9, by + 9, MenuTheme.GREEN);
            // pixel-art check mark
            int[][] check = {{1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}};
            for (int[] p : check) {
                ctx.fill(bx + p[0], by + p[1] - 0, bx + p[0] + 1, by + p[1] + 1, 0xFF0B2B1A);
            }
        }

        List<OrderedText> lines = textRenderer.wrapLines(Text.literal(c.name()), CELL_W - 6);
        int ty = y + 42;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            OrderedText line = lines.get(i);
            ctx.drawText(textRenderer, line, x + (CELL_W - textRenderer.getWidth(line)) / 2, ty,
                    selected || hovered ? MenuTheme.TEXT : 0xFFC4C8DE, true);
            ty += 10;
        }
    }
}
