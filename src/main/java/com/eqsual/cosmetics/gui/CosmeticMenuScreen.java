package com.eqsual.cosmetics.gui;

import com.eqsual.cosmetics.cosmetic.Cosmetic;
import com.eqsual.cosmetics.cosmetic.CosmeticCategories;
import com.eqsual.cosmetics.cosmetic.CosmeticRegistry;
import com.eqsual.cosmetics.cosmetic.Slot;
import com.eqsual.cosmetics.input.Keybinds;
import com.eqsual.cosmetics.state.CosmeticConfig;
import com.eqsual.cosmetics.state.CosmeticState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The eqsual cosmetics client UI.
 *
 * <p>Layout: sidebar (Home, All, Head, Back, Floating, Shoulder, Capes, Favorites, Settings) | content |
 * preview column (large 3D player, details, per-cosmetic customization, Equip / Remove).
 * Every colour comes from {@link Theme#current()}, so a theme switch restyles everything on the next frame.
 *
 * <p>Nothing is selected or equipped until the player picks something. Selecting only previews on the player;
 * Equip (or double-click, or the card's Equip chip) commits. Each slot is independent.
 */
public class CosmeticMenuScreen extends Screen {
    private enum Page { HOME, ALL, HEAD, BACK, FLOATING, SHOULDER, CAPE, FAVORITES, SETTINGS }

    private enum Popup { NONE, CLEAR_ALL, RESET }

    private static final int M = 6;
    private static final int HEADER_H = 32;
    private static final int CARD_W = 78;
    private static final int CARD_H = 88;
    private static final int GAP = 5;
    private static final int PILL_H = 14;
    private static final int TOOL_H = 16;
    private static final int NAV_H = 20;
    private static final String[] SORT_KEYS = {"default", "az", "za", "favorites"};
    private static final Slot[] SLOTS = Slot.values();

    private Page page = Page.HOME;
    private Popup popup = Popup.NONE;

    // widgets
    private TextFieldWidget search;
    private ThemedButton sortButton, equipButton, removeButton, animButton;
    private ThemedButton browseBtn, outfitBtn, clearBtn;
    private ThemedButton kittyToggle, showToggle, animToggle, resetBtn, confirmBtn, cancelBtn;
    private final ThemedButton[] slotRemove = new ThemedButton[SLOTS.length];
    private ThemedSlider sizeSlider, heightSlider;
    private final List<ClickableWidget> allWidgets = new ArrayList<>();

    // state
    private String searchText = "";
    private String filter = CosmeticCategories.ALL;
    @Nullable private String selectedKey = null;       // nothing selected by default
    @Nullable private String hoveredKey = null;
    private List<Cosmetic> visible = List.of();
    private final Map<String, Float> hoverAnim = new HashMap<>();
    private double scrollTarget, scrollPos;
    private int maxScroll;
    private boolean customDirty;
    private long lastNanos = System.nanoTime();
    private long pageChangeMillis = System.currentTimeMillis();
    private float navHighlightY = -100;
    private float dt = 0.016f;
    private Theme appliedTheme;

    // layout
    private int panelX, panelY, panelW, panelH;
    private int sideX, sideY, sideW, sideH;
    private int rightX, rightY, rightW, rightH;
    private int contentX, contentY, contentW, contentH;
    private int toolY, gridY, gridH;
    private int searchBoxX, searchBoxW;
    private int previewH, infoY, customY;
    private boolean customShown;
    private final List<Pill> pills = new ArrayList<>();

    private record Pill(String filter, int x, int y, int w) {
    }

    public CosmeticMenuScreen() {
        super(Text.literal("eqsual Cosmetics"));
    }

    // ================================================================== setup

    @Override
    protected void init() {
        allWidgets.clear();
        panelW = Math.min(width - 12, 660);
        panelH = Math.min(height - 12, 350);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        sideX = panelX + M;
        sideY = panelY + HEADER_H + 2;
        sideW = panelW >= 560 ? 96 : 26;
        sideH = panelH - HEADER_H - 2 - M;
        rightW = panelW >= 520 ? 150 : 120;
        rightX = panelX + panelW - M - rightW;
        rightY = sideY;
        rightH = sideH;
        contentX = sideX + sideW + M;
        contentY = sideY;
        contentW = rightX - M - contentX;
        contentH = sideH;

        searchBoxW = Math.max(90, Math.min(150, panelW - 300));
        searchBoxX = panelX + panelW - M - searchBoxW;

        // search
        search = new TextFieldWidget(textRenderer, searchBoxX + 8, panelY + 13, searchBoxW - 16, 10,
                Text.translatable("eqsual_cosmetics.menu.search"));
        search.setDrawsBackground(false);
        search.setMaxLength(32);
        search.setText(searchText);
        search.setChangedListener(s -> {
            searchText = s;
            scrollTarget = 0;
            refilter();
            restartPageAnim();
        });
        reg(search);

        // right column
        equipButton = reg(new ThemedButton(rightX, 0, (rightW - 4) / 2, 18,
                Text.translatable("eqsual_cosmetics.menu.equip"), b -> equipSelected(), true));
        removeButton = reg(new ThemedButton(rightX + (rightW - 4) / 2 + 4, 0, (rightW - 4) / 2, 18,
                Text.translatable("eqsual_cosmetics.menu.remove"), b -> removeSelected(), false));
        sizeSlider = reg(new ThemedSlider(rightX, 0, rightW, 22, 0.5,
                v -> Text.translatable("eqsual_cosmetics.custom.size", Math.round(snapScale(v) * 100)),
                v -> {
                    Cosmetic c = selectedCosmetic();
                    if (c != null) {
                        CosmeticConfig.custom(c.key()).scale = snapScale(v);
                        customDirty = true;
                    }
                }));
        heightSlider = reg(new ThemedSlider(rightX, 0, rightW, 22, 0.5,
                v -> Text.translatable("eqsual_cosmetics.custom.height", String.format(Locale.ROOT, "%+.1f", snapOffset(v))),
                v -> {
                    Cosmetic c = selectedCosmetic();
                    if (c != null) {
                        CosmeticConfig.custom(c.key()).yOffset = snapOffset(v);
                        customDirty = true;
                    }
                }));
        animButton = reg(new ThemedButton(rightX, 0, rightW, 14, Text.empty(), b -> {
            Cosmetic c = selectedCosmetic();
            if (c != null) {
                CosmeticConfig.Custom cu = CosmeticConfig.custom(c.key());
                cu.animated = !cu.animated;
                CosmeticConfig.save();
                syncCustomization();
                click();
            }
        }, false));

        // cosmetics pages
        sortButton = reg(new ThemedButton(contentX, 0, 118, TOOL_H, sortLabel(), b -> {
            CosmeticConfig.sort = (CosmeticConfig.sort + 1) % CosmeticConfig.SORT_MODES;
            CosmeticConfig.save();
            b.setMessage(sortLabel());
            refilter();
            restartPageAnim();
            click();
        }, false));

        // home
        browseBtn = reg(new ThemedButton(contentX, 0, 100, 18, Text.translatable("eqsual_cosmetics.home.browse"),
                b -> setPage(Page.ALL), true));
        outfitBtn = reg(new ThemedButton(contentX, 0, 100, 18, Text.translatable("eqsual_cosmetics.home.outfit"),
                b -> randomOutfit(), false));
        clearBtn = reg(new ThemedButton(contentX, 0, 80, 18, Text.translatable("eqsual_cosmetics.home.clear"),
                b -> openPopup(Popup.CLEAR_ALL), false));
        for (int i = 0; i < SLOTS.length; i++) {
            final Slot slot = SLOTS[i];
            slotRemove[i] = reg(new ThemedButton(contentX, 0, 16, 12, Text.literal("x"), b -> {
                CosmeticState.unequip(slot);
                click();
                updateButtons();
            }, false));
        }

        // settings
        int bw = Math.min(190, contentW);
        kittyToggle = reg(new ThemedButton(contentX, 0, bw, 18, kittyLabel(), b -> {
            Theme.set(Theme.current().kitty ? Theme.byId(CosmeticConfig.baseTheme) : Theme.KITTY);
            click();
            b.setMessage(kittyLabel());
        }, false));
        showToggle = reg(new ThemedButton(contentX, 0, bw, 18, showLabel(), b -> {
            CosmeticConfig.visible = !CosmeticConfig.visible;
            CosmeticConfig.save();
            b.setMessage(showLabel());
            click();
        }, false));
        animToggle = reg(new ThemedButton(contentX, 0, bw, 18, animLabel(), b -> {
            CosmeticConfig.animations = !CosmeticConfig.animations;
            CosmeticConfig.save();
            b.setMessage(animLabel());
            click();
        }, false));
        resetBtn = reg(new ThemedButton(contentX, 0, bw, 18, Text.translatable("eqsual_cosmetics.settings.reset"),
                b -> openPopup(Popup.RESET), false));

        // popup
        confirmBtn = reg(new ThemedButton(0, 0, 90, 18, Text.translatable("eqsual_cosmetics.popup.confirm"),
                b -> confirmPopup(), true));
        cancelBtn = reg(new ThemedButton(0, 0, 90, 18, Text.translatable("eqsual_cosmetics.popup.cancel"),
                b -> {
                    popup = Popup.NONE;
                    refreshWidgets();
                }, false));

        applyThemeToWidgets();
        layoutPage();
        relayoutRight();
        syncCustomization();
        refilter();
        updateButtons();
        refreshWidgets();
    }

    private <T extends ClickableWidget> T reg(T w) {
        allWidgets.add(w);
        return addDrawableChild(w);
    }

    private void applyThemeToWidgets() {
        Theme t = Theme.current();
        appliedTheme = t;
        search.setEditableColor(t.text);
        search.setUneditableColor(t.muted);
        search.setPlaceholder(Text.translatable("eqsual_cosmetics.menu.search").withColor(t.dim));
        kittyToggle.setMessage(kittyLabel());
    }

    // ------------------------------------------------------------------ labels

    private Text sortLabel() {
        return Text.translatable("eqsual_cosmetics.menu.sort",
                Text.translatable("eqsual_cosmetics.sort." + SORT_KEYS[CosmeticConfig.sort]));
    }

    private Text onOff(String key, boolean on) {
        return Text.translatable(key, Text.translatable(on ? "eqsual_cosmetics.on" : "eqsual_cosmetics.off"));
    }

    private Text kittyLabel() {
        return onOff("eqsual_cosmetics.settings.kitty", Theme.current().kitty);
    }

    private Text showLabel() {
        return onOff("eqsual_cosmetics.settings.show", CosmeticConfig.visible);
    }

    private Text animLabel() {
        return onOff("eqsual_cosmetics.settings.animations", CosmeticConfig.animations);
    }

    private static float snapScale(double v) {
        float raw = CosmeticConfig.MIN_SCALE + (float) v * (CosmeticConfig.MAX_SCALE - CosmeticConfig.MIN_SCALE);
        return Math.round(raw * 20f) / 20f;
    }

    private static float snapOffset(double v) {
        float raw = (float) v * 2f * CosmeticConfig.MAX_OFFSET - CosmeticConfig.MAX_OFFSET;
        return Math.round(raw * 2f) / 2f;
    }

    // ------------------------------------------------------------------ layout

    private boolean isBrowse(Page p) {
        return p != Page.HOME && p != Page.SETTINGS;
    }

    private List<Cosmetic> scope() {
        return switch (page) {
            case ALL -> CosmeticRegistry.all();
            case HEAD -> CosmeticRegistry.inSlot(Slot.HEAD);
            case BACK -> CosmeticRegistry.inSlot(Slot.BACK);
            case FLOATING -> CosmeticRegistry.inSlot(Slot.FLOATING);
            case SHOULDER -> CosmeticRegistry.inSlot(Slot.SHOULDER);
            case CAPE -> CosmeticRegistry.inSlot(Slot.CAPE);
            case FAVORITES -> CosmeticRegistry.all().stream().filter(CosmeticCategories::isFavorite).toList();
            default -> List.of();
        };
    }

    /** Positions for the active page (pills, toolbar, grid, home rows, settings rows). */
    private void layoutPage() {
        // category pills + toolbar + grid
        pills.clear();
        int x = contentX;
        int y = contentY;
        for (String f : CosmeticCategories.filtersFor(scope())) {
            int w = textRenderer.getWidth(CosmeticCategories.label(f)) + 14;
            if (x + w > contentX + contentW && x != contentX) {
                x = contentX;
                y += PILL_H + 3;
            }
            pills.add(new Pill(f, x, y, w));
            x += w + 3;
        }
        toolY = y + PILL_H + 5;
        sortButton.setX(contentX);
        sortButton.setY(toolY);
        gridY = toolY + TOOL_H + 5;
        gridH = Math.max(40, contentY + contentH - gridY - 12);

        // home
        int rowH = Math.max(14, Math.min(20, (contentH - 112 - 30) / 5));
        for (int i = 0; i < SLOTS.length; i++) {
            slotRemove[i].setX(contentX + contentW - 22);
            slotRemove[i].setY(homeRowY(i, rowH) + (rowH - 12) / 2);
        }
        int actY = contentY + contentH - 20;
        browseBtn.setX(contentX);
        browseBtn.setY(actY);
        outfitBtn.setX(contentX + 106);
        outfitBtn.setY(actY);
        clearBtn.setX(contentX + 212);
        clearBtn.setY(actY);

        // settings
        kittyToggle.setX(contentX);
        kittyToggle.setY(contentY + 88);
        showToggle.setX(contentX);
        showToggle.setY(contentY + 128);
        animToggle.setX(contentX);
        animToggle.setY(contentY + 150);
        resetBtn.setX(contentX);
        resetBtn.setY(contentY + contentH - 20);

        // popup
        int pw = 250, ph = 84;
        int px = panelX + (panelW - pw) / 2;
        int py = panelY + (panelH - ph) / 2;
        confirmBtn.setX(px + 16);
        confirmBtn.setY(py + ph - 28);
        cancelBtn.setX(px + pw - 16 - 90);
        cancelBtn.setY(py + ph - 28);
    }

    private int homeRowY(int i, int rowH) {
        return contentY + 112 + i * (rowH + 2);
    }

    private void relayoutRight() {
        boolean sel = selectedCosmetic() != null;
        int btnY = rightY + rightH - 18;
        equipButton.setY(btnY);
        removeButton.setY(btnY);
        int custH = 66;
        int infoH = 38;
        int limit = btnY - 6;
        customShown = sel && (limit - custH - infoH - 6 - rightY) >= 80;
        customY = limit - custH;
        int infoBottom = customShown ? customY - 6 : limit;
        infoY = infoBottom - infoH;
        previewH = infoY - 6 - rightY;
        if (customShown) {
            sizeSlider.setY(customY);
            heightSlider.setY(customY + 26);
            animButton.setY(customY + 52);
        }
    }

    private void refreshWidgets() {
        boolean pop = popup != Popup.NONE;
        boolean browse = isBrowse(page);
        search.visible = !pop && browse;
        if (!search.visible) {
            search.setFocused(false);
        }
        sortButton.visible = !pop && browse;
        equipButton.visible = !pop;
        removeButton.visible = !pop;
        sizeSlider.visible = !pop && customShown;
        heightSlider.visible = !pop && customShown;
        animButton.visible = !pop && customShown;
        browseBtn.visible = !pop && page == Page.HOME;
        outfitBtn.visible = !pop && page == Page.HOME;
        clearBtn.visible = !pop && page == Page.HOME;
        for (int i = 0; i < SLOTS.length; i++) {
            slotRemove[i].visible = !pop && page == Page.HOME && CosmeticState.equippedKey(SLOTS[i]) != null;
        }
        boolean settings = !pop && page == Page.SETTINGS;
        kittyToggle.visible = settings;
        showToggle.visible = settings;
        animToggle.visible = settings;
        resetBtn.visible = settings;
        confirmBtn.visible = pop;
        cancelBtn.visible = pop;
    }

    // ================================================================== state changes

    private void setPage(Page p) {
        page = p;
        filter = CosmeticCategories.ALL;
        scrollTarget = 0;
        scrollPos = 0;
        layoutPage();
        refilter();
        restartPageAnim();
        refreshWidgets();
    }

    private void restartPageAnim() {
        pageChangeMillis = System.currentTimeMillis();
    }

    private void refilter() {
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        List<Cosmetic> out = new ArrayList<>();
        for (Cosmetic c : scope()) {
            if (!CosmeticCategories.matches(c, filter)) {
                continue;
            }
            if (!q.isEmpty() && !matchesQuery(c, q)) {
                continue;
            }
            out.add(c);
        }
        switch (CosmeticConfig.sort) {
            case 1 -> out.sort(Comparator.comparing(c -> c.name().toLowerCase(Locale.ROOT)));
            case 2 -> out.sort(Comparator.comparing((Cosmetic c) -> c.name().toLowerCase(Locale.ROOT)).reversed());
            case 3 -> out.sort(Comparator.comparing((Cosmetic c) -> !CosmeticConfig.isFavorite(c.key())));
            default -> {
            }
        }
        visible = out;
        clampScroll();
    }

    private boolean matchesQuery(Cosmetic c, String q) {
        if (c.name().toLowerCase(Locale.ROOT).contains(q)
                || CosmeticCategories.label(c.definition().category()).getString().toLowerCase(Locale.ROOT).contains(q)
                || I18n.translate(c.slot().langKey()).toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        for (String tag : c.definition().tags()) {
            if (tag.contains(q)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Cosmetic selectedCosmetic() {
        return CosmeticRegistry.get(selectedKey);
    }

    private void select(@Nullable String key) {
        selectedKey = key;
        relayoutRight();
        syncCustomization();
        updateButtons();
        refreshWidgets();
    }

    private void syncCustomization() {
        Cosmetic c = selectedCosmetic();
        if (c == null) {
            return;
        }
        CosmeticConfig.Custom cu = CosmeticConfig.peek(c.key());
        sizeSlider.set((cu.scale - CosmeticConfig.MIN_SCALE) / (CosmeticConfig.MAX_SCALE - CosmeticConfig.MIN_SCALE));
        heightSlider.set((cu.yOffset + CosmeticConfig.MAX_OFFSET) / (2 * CosmeticConfig.MAX_OFFSET));
        animButton.setMessage(onOff("eqsual_cosmetics.custom.animation", cu.animated));
    }

    private void equipSelected() {
        if (selectedKey != null) {
            CosmeticState.equip(selectedKey);
            click();
            updateButtons();
        }
    }

    private void removeSelected() {
        Cosmetic c = selectedCosmetic();
        if (c != null && CosmeticState.isEquipped(c.key())) {
            CosmeticState.unequip(c.slot());
            click();
            updateButtons();
        }
    }

    private void toggleEquip(Cosmetic c) {
        if (CosmeticState.isEquipped(c.key())) {
            CosmeticState.unequip(c.slot());
        } else {
            CosmeticState.equip(c.key());
        }
        click();
        updateButtons();
    }

    private void randomOutfit() {
        for (Slot s : SLOTS) {
            List<Cosmetic> pool = CosmeticRegistry.inSlot(s);
            if (!pool.isEmpty()) {
                CosmeticState.equip(pool.get(ThreadLocalRandom.current().nextInt(pool.size())).key());
            }
        }
        click();
        updateButtons();
    }

    private void openPopup(Popup p) {
        popup = p;
        click();
        refreshWidgets();
    }

    private void confirmPopup() {
        if (popup == Popup.CLEAR_ALL) {
            CosmeticState.unequipAll();
        } else if (popup == Popup.RESET) {
            CosmeticConfig.resetSettings();
            showToggle.setMessage(showLabel());
            animToggle.setMessage(animLabel());
            sortButton.setMessage(sortLabel());
            syncCustomization();
            refilter();
        }
        popup = Popup.NONE;
        click();
        updateButtons();
        refreshWidgets();
    }

    private void click() {
        if (client != null) {
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private void updateButtons() {
        Cosmetic c = selectedCosmetic();
        boolean equipped = c != null && CosmeticState.isEquipped(c.key());
        equipButton.active = c != null && !equipped;
        equipButton.setMessage(Text.translatable(equipped ? "eqsual_cosmetics.menu.equipped" : "eqsual_cosmetics.menu.equip"));
        removeButton.active = equipped;
        for (int i = 0; i < SLOTS.length; i++) {
            slotRemove[i].visible = popup == Popup.NONE && page == Page.HOME && CosmeticState.equippedKey(SLOTS[i]) != null;
        }
    }

    @Override
    public void tick() {
        updateButtons();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return popup == Popup.NONE;
    }

    @Override
    public void removed() {
        CosmeticState.setPreview(null);
        if (customDirty) {
            CosmeticConfig.save();
            customDirty = false;
        }
        super.removed();
    }

    // ================================================================== grid maths

    private int columns() {
        return Math.max(1, (contentW - 10 + GAP) / (CARD_W + GAP));
    }

    private int gridOffsetX() {
        int cols = columns();
        int used = cols * CARD_W + (cols - 1) * GAP;
        return contentX + Math.max(0, (contentW - 10 - used) / 2);
    }

    private int cardX(int i) {
        return gridOffsetX() + (i % columns()) * (CARD_W + GAP);
    }

    private int cardY(int i) {
        return gridY + (i / columns()) * (CARD_H + GAP) - (int) scrollPos;
    }

    private void clampScroll() {
        int rows = (visible.size() + columns() - 1) / columns();
        int content = Math.max(0, rows * (CARD_H + GAP) - GAP);
        maxScroll = Math.max(0, content - gridH);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        scrollPos = Math.max(0, Math.min(maxScroll, scrollPos));
    }

    private int indexAt(double mx, double my) {
        if (!isBrowse(page) || popup != Popup.NONE || mx < contentX || mx >= contentX + contentW - 8
                || my < gridY || my >= gridY + gridH) {
            return -1;
        }
        int cols = columns();
        double lx = mx - gridOffsetX();
        double ly = my - gridY + scrollPos;
        if (lx < 0 || ly < 0) {
            return -1;
        }
        int col = (int) (lx / (CARD_W + GAP));
        int row = (int) (ly / (CARD_H + GAP));
        if (col >= cols || lx % (CARD_W + GAP) >= CARD_W || ly % (CARD_H + GAP) >= CARD_H) {
            return -1;
        }
        int index = row * cols + col;
        return index < visible.size() ? index : -1;
    }

    // ================================================================== input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (popup != Popup.NONE) {
            if (confirmBtn.mouseClicked(click, doubled) || cancelBtn.mouseClicked(click, doubled)) {
                return true;
            }
            return true; // modal: swallow everything else
        }
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() != 0) {
            return false;
        }
        double mx = click.x();
        double my = click.y();

        // sidebar
        for (Page p : Page.values()) {
            int iy = navY(p);
            if (mx >= sideX && mx < sideX + sideW && my >= iy && my < iy + NAV_H - 2) {
                if (p != page) {
                    setPage(p);
                    click();
                }
                return true;
            }
        }

        if (page == Page.SETTINGS) {
            for (int i = 0; i < Theme.ALL.length; i++) {
                int[] r = themeCard(i);
                if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                    Theme.set(Theme.ALL[i]);
                    click();
                    return true;
                }
            }
            return false;
        }
        if (!isBrowse(page)) {
            return false;
        }

        for (Pill pill : pills) {
            if (mx >= pill.x && mx < pill.x + pill.w && my >= pill.y && my < pill.y + PILL_H) {
                filter = pill.filter;
                scrollTarget = 0;
                refilter();
                restartPageAnim();
                click();
                return true;
            }
        }

        int index = indexAt(mx, my);
        if (index >= 0) {
            Cosmetic hit = visible.get(index);
            int x = cardX(index);
            int y = cardY(index);
            if (mx >= x + CARD_W - 14 && mx < x + CARD_W - 3 && my >= y + 3 && my < y + 13) { // favorite star
                CosmeticConfig.toggleFavorite(hit.key());
                if (CosmeticConfig.sort == 3 || page == Page.FAVORITES) {
                    refilter();
                }
                click();
                return true;
            }
            if (mx >= x + 6 && mx < x + CARD_W - 6 && my >= y + CARD_H - 16 && my < y + CARD_H - 4) { // equip chip
                select(hit.key());
                toggleEquip(hit);
                return true;
            }
            select(hit.key());
            if (doubled) {
                equipSelected();
            } else {
                click();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (popup == Popup.NONE && isBrowse(page) && mouseX >= contentX && mouseX < contentX + contentW
                && mouseY >= gridY && mouseY < gridY + gridH) {
            scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - verticalAmount * 28));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private int navY(Page p) {
        if (p == Page.SETTINGS) {
            return sideY + sideH - NAV_H - 4;
        }
        return sideY + 6 + p.ordinal() * NAV_H;
    }

    private int[] themeCard(int i) {
        int w = (contentW - 2 * 6) / 3;
        return new int[]{contentX + i * (w + 6), contentY + 14, w, 56};
    }

    // ================================================================== drawing
    // Custom panels are drawn in renderBackground so the vanilla widgets (search, buttons, sliders) end up on top.

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);

        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;

        Theme t = Theme.current();
        if (t != appliedTheme) {
            applyThemeToWidgets();
        }
        scrollPos += (scrollTarget - scrollPos) * Math.min(1.0, dt * 16.0);
        if (Math.abs(scrollTarget - scrollPos) < 0.3) {
            scrollPos = scrollTarget;
        }

        hoveredKey = null;
        int hoverIndex = indexAt(mouseX, mouseY);
        if (hoverIndex >= 0) {
            hoveredKey = visible.get(hoverIndex).key();
        }
        CosmeticState.setPreview(hoveredKey != null ? hoveredKey : selectedKey);

        drawPanel(ctx, t);
        drawHeader(ctx, t);
        drawSidebar(ctx, t, mouseX, mouseY);
        drawRightColumn(ctx, t, mouseX, mouseY);
        switch (page) {
            case HOME -> drawHome(ctx, t);
            case SETTINGS -> drawSettings(ctx, t, mouseX, mouseY);
            default -> {
                drawPills(ctx, t, mouseX, mouseY);
                drawToolbar(ctx, t);
                drawGrid(ctx, t);
            }
        }
        if (popup != Popup.NONE) {
            drawPopup(ctx, t);
        }
    }

    private void txt(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(textRenderer, s, x, y, color, false);
    }

    private void txt(DrawContext ctx, Text s, int x, int y, int color) {
        ctx.drawText(textRenderer, s, x, y, color, false);
    }

    private String fit(String s, int w) {
        return textRenderer.getWidth(s) <= w ? s : textRenderer.trimToWidth(s, w - 6) + "...";
    }

    private void drawPanel(DrawContext ctx, Theme t) {
        UiDraw.rrect(ctx, panelX + 3, panelY + 4, panelW, panelH, t.radius + 3, 0x44000000);
        UiDraw.card(ctx, panelX, panelY, panelW, panelH, t.radius + 3, t.border, t.panel);
        // accent strip
        int segs = 40;
        for (int i = 0; i < segs; i++) {
            int c = t.kitty ? Theme.lerp(t.accent, 0xFFFFB3D1, i / (float) segs)
                    : t.id.equals("midnight") ? Theme.lerp(0xFF3C6E8C, t.accent, i / (float) segs) : t.accent;
            ctx.fill(panelX + t.radius + 3 + i * (panelW - 2 * (t.radius + 3)) / segs, panelY + 1,
                    panelX + t.radius + 3 + (i + 1) * (panelW - 2 * (t.radius + 3)) / segs, panelY + 3, c);
        }
        ctx.fill(panelX + 6, panelY + HEADER_H, panelX + panelW - 6, panelY + HEADER_H + 1, t.border);
        if (t.kitty) {
            UiIcons.bow(ctx, panelX + panelW - 16, panelY - 2, t.accent);
        }
    }

    private void drawHeader(DrawContext ctx, Theme t) {
        if (t.kitty) {
            UiIcons.kittyLogo(ctx, panelX + 12, panelY + 8);
        } else {
            UiDraw.rrect(ctx, panelX + 10, panelY + 8, 18, 18, t.radius, t.accent);
            Text eq = Text.literal("eq").formatted(Formatting.BOLD);
            ctx.drawText(textRenderer, eq, panelX + 19 - textRenderer.getWidth(eq) / 2, panelY + 13, t.onAccent, false);
        }
        ctx.drawText(textRenderer, Text.literal("eqsual").formatted(Formatting.BOLD), panelX + 38, panelY + 7, t.text, false);
        txt(ctx, "COSMETICS", panelX + 38, panelY + 18, t.accent);

        if (t.kitty && panelW >= 480) { // gently rising hearts
            double ms = System.currentTimeMillis() / 38.0;
            for (int i = 0; i < 3; i++) {
                double ph = ((ms + i * 37) % 100) / 100.0;
                int hx = panelX + 130 + i * 38 + (int) (Math.sin(ph * 6.283) * 3);
                int hy = panelY + 26 - (int) (ph * 20);
                UiIcons.heart(ctx, hx, hy, Theme.alpha(t.accent, (float) (1.0 - ph)));
            }
        }

        if (isBrowse(page)) {
            boolean focused = search.isFocused();
            UiDraw.card(ctx, searchBoxX, panelY + 8, searchBoxW, 18, t.buttonRadius(18),
                    focused ? t.accent : t.border, t.card);
            txt(ctx, "?", searchBoxX + 3, panelY + 13, t.dim);
        }
    }

    // ------------------------------------------------------------------ sidebar

    private String[] navIcon(Page p) {
        return switch (p) {
            case HOME -> UiIcons.HOME;
            case ALL -> UiIcons.GRID;
            case HEAD -> UiIcons.HEAD;
            case BACK -> UiIcons.BACK;
            case FLOATING -> UiIcons.FLOAT;
            case SHOULDER -> UiIcons.SHOULDER;
            case CAPE -> UiIcons.CAPE;
            case FAVORITES -> UiIcons.HEART;
            case SETTINGS -> UiIcons.GEAR;
        };
    }

    private void drawSidebar(DrawContext ctx, Theme t, int mx, int my) {
        UiDraw.rrect(ctx, sideX, sideY, sideW, sideH, t.radius + 1, t.panelAlt);

        float target = navY(page);
        if (navHighlightY < -50) {
            navHighlightY = target;
        }
        navHighlightY += (target - navHighlightY) * Math.min(1f, dt * 16f);
        UiDraw.rrect(ctx, sideX + 3, (int) navHighlightY, sideW - 6, NAV_H - 2, t.buttonRadius(NAV_H - 2), t.accent);

        for (Page p : Page.values()) {
            int iy = navY(p);
            boolean active = p == page;
            boolean hover = mx >= sideX && mx < sideX + sideW && my >= iy && my < iy + NAV_H - 2 && popup == Popup.NONE;
            int color = active ? t.onAccent : hover ? t.text : t.muted;
            if (hover && !active) {
                UiDraw.rrect(ctx, sideX + 3, iy, sideW - 6, NAV_H - 2, t.buttonRadius(NAV_H - 2), Theme.alpha(t.accent, 0.14f));
            }
            UiDraw.mono(ctx, navIcon(p), sideX + 9, iy + 5, color);
            if (sideW > 40) {
                txt(ctx, fit(I18n.translate("eqsual_cosmetics.page." + p.name().toLowerCase(Locale.ROOT)), sideW - 28),
                        sideX + 22, iy + 5, color);
            }
        }
        if (sideW > 40) {
            if (t.kitty) {
                UiDraw.mono(ctx, UiIcons.PAW, sideX + 8, sideY + sideH - 40, t.borderStrong);
                UiDraw.mono(ctx, UiIcons.PAW, sideX + 20, sideY + sideH - 46, t.border);
            }
            txt(ctx, "v2.0", sideX + sideW - 24, sideY + sideH - 40, t.dim);
        }
    }

    // ------------------------------------------------------------------ right column

    private void drawRightColumn(DrawContext ctx, Theme t, int mx, int my) {
        // preview stage
        UiDraw.card(ctx, rightX, rightY, rightW, previewH, t.radius + 2, t.border, t.panelAlt);
        ctx.fillGradient(rightX + 2, rightY + 2, rightX + rightW - 2, rightY + previewH - 2,
                0x00000000, Theme.alpha(t.accent, t.kitty ? 0.22f : 0.14f));
        int floor = rightY + previewH - 12;
        UiDraw.rrect(ctx, rightX + 24, floor, rightW - 48, 3, 1, Theme.alpha(t.accent, 0.45f));
        if (t.kitty) {
            UiIcons.heart(ctx, rightX + 8, rightY + 8, Theme.alpha(t.accent, 0.6f));
            UiIcons.heart(ctx, rightX + rightW - 14, rightY + 14, Theme.alpha(t.accent, 0.4f));
        }
        if (client != null && client.player != null && previewH > 20) {
            InventoryScreen.drawEntity(ctx, rightX + 4, rightY + 4, rightX + rightW - 4, rightY + previewH - 4,
                    (int) (previewH * 0.40f), 0.0625f, mx, my, client.player);
        }

        // details
        Cosmetic shown = CosmeticRegistry.get(hoveredKey != null ? hoveredKey : selectedKey);
        int x = rightX + 2;
        if (shown != null) {
            txt(ctx, Text.literal(fit(shown.name(), rightW - 4)).formatted(Formatting.BOLD), x, infoY, t.text);
            String meta = I18n.translate(shown.slot().langKey()) + "  |  "
                    + CosmeticCategories.label(shown.definition().category()).getString()
                    + (shown.definition().og() ? "  |  OG" : "");
            txt(ctx, fit(meta, rightW - 4), x, infoY + 12, t.muted);
            boolean eq = CosmeticState.isEquipped(shown.key());
            txt(ctx, Text.translatable(eq ? "eqsual_cosmetics.menu.equipped" : "eqsual_cosmetics.menu.not_equipped"),
                    x, infoY + 24, eq ? t.accent : t.dim);
        } else {
            txt(ctx, Text.translatable("eqsual_cosmetics.menu.nothing_selected"), x, infoY, t.muted);
            txt(ctx, fit(I18n.translate("eqsual_cosmetics.menu.pick_hint"), rightW - 4), x, infoY + 12, t.dim);
        }
        if (customShown) {
            txt(ctx, Text.translatable("eqsual_cosmetics.custom.title"), x, customY - 10, t.accent);
        }
    }

    // ------------------------------------------------------------------ cosmetics pages

    private void drawPills(DrawContext ctx, Theme t, int mx, int my) {
        for (Pill pill : pills) {
            boolean active = pill.filter.equals(filter);
            boolean hover = mx >= pill.x && mx < pill.x + pill.w && my >= pill.y && my < pill.y + PILL_H && popup == Popup.NONE;
            int bg = active ? t.accent : hover ? t.cardHover : t.card;
            UiDraw.card(ctx, pill.x, pill.y, pill.w, PILL_H, t.buttonRadius(PILL_H), active ? t.accent : t.border, bg);
            Text label = CosmeticCategories.label(pill.filter);
            txt(ctx, label, pill.x + (pill.w - textRenderer.getWidth(label)) / 2, pill.y + 3,
                    active ? t.onAccent : hover ? t.text : t.muted);
        }
    }

    private void drawToolbar(DrawContext ctx, Theme t) {
        Text count = Text.translatable("eqsual_cosmetics.menu.count", visible.size(), scope().size());
        txt(ctx, count, contentX + contentW - textRenderer.getWidth(count), toolY + 4, t.muted);
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.menu.hint"), contentW), contentX, contentY + contentH - 8, t.dim);
    }

    private void drawGrid(DrawContext ctx, Theme t) {
        UiDraw.card(ctx, contentX, gridY, contentW, gridH, t.radius + 1, t.border, t.panelAlt);
        ctx.enableScissor(contentX + 1, gridY + 1, contentX + contentW - 1, gridY + gridH - 1);

        if (visible.isEmpty()) {
            boolean favs = page == Page.FAVORITES && searchText.isBlank();
            Text empty = Text.translatable(favs ? "eqsual_cosmetics.menu.empty_favorites" : "eqsual_cosmetics.menu.empty");
            int cx = contentX + contentW / 2;
            int cy = gridY + gridH / 2;
            if (t.kitty) {
                UiDraw.mono(ctx, UiIcons.PAW, cx - 3, cy - 20, t.borderStrong);
            }
            txt(ctx, empty, cx - textRenderer.getWidth(empty) / 2, cy - 4, t.muted);
        }

        long elapsed = System.currentTimeMillis() - pageChangeMillis;
        for (int i = 0; i < visible.size(); i++) {
            int x = cardX(i);
            int y = cardY(i);
            if (y + CARD_H < gridY || y > gridY + gridH) {
                continue;
            }
            Cosmetic c = visible.get(i);
            float target = c.key().equals(hoveredKey) ? 1f : 0f;
            float hv = hoverAnim.getOrDefault(c.key(), 0f);
            hv += (target - hv) * Math.min(1f, dt * 14f);
            hoverAnim.put(c.key(), hv);

            float p = Math.max(0f, Math.min(1f, elapsed / 220f - Math.min(i, 12) * 0.03f));
            float eased = 1f - (1f - p) * (1f - p);
            drawCard(ctx, t, c, x, y + (int) ((1f - eased) * 8f), hv);
        }
        ctx.disableScissor();

        if (maxScroll > 0) {
            int trackX = contentX + contentW - 7;
            UiDraw.rrect(ctx, trackX, gridY + 4, 3, gridH - 8, 1, t.track);
            int thumbH = Math.max(16, (int) ((gridH - 8) * (gridH / (float) (gridH + maxScroll))));
            int thumbY = gridY + 4 + (int) ((gridH - 8 - thumbH) * (scrollPos / maxScroll));
            UiDraw.rrect(ctx, trackX, thumbY, 3, thumbH, 1, t.accent);
        }
    }

    private void drawCard(DrawContext ctx, Theme t, Cosmetic c, int x, int y, float hover) {
        boolean selected = c.key().equals(selectedKey);
        boolean equipped = CosmeticState.isEquipped(c.key());
        boolean favorite = CosmeticConfig.isFavorite(c.key());
        int r = t.radius + 1;

        int fill = selected ? t.cardSelected : Theme.lerp(t.card, t.cardHover, hover);
        int border = selected ? t.accent : equipped ? t.accentHover : Theme.lerp(t.border, t.borderStrong, hover);
        UiDraw.card(ctx, x, y, CARD_W, CARD_H, r, border, fill);
        if (selected) {
            float pulse = 0.35f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 260.0);
            UiDraw.card(ctx, x + 1, y + 1, CARD_W - 2, CARD_H - 2, r - 1, Theme.alpha(t.accent, pulse), fill);
            UiDraw.rrect(ctx, x + 2, y + 2, CARD_W - 4, CARD_H - 4, Math.max(0, r - 2), fill);
            if (t.kitty) {
                UiIcons.bow(ctx, x + CARD_W / 2 - 3, y - 2, t.accent);
            }
        }

        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, c.definition().icon(),
                x + (CARD_W - 32) / 2, y + 8 - (int) (hover * 2), 0f, 0f, 32, 32, 32, 32);

        if (c.definition().og()) {
            txt(ctx, "OG", x + 5, y + 5, t.accent);
        }
        // favorite star
        UiDraw.mono(ctx, UiIcons.STAR, x + CARD_W - 12, y + 4,
                favorite ? t.accent : Theme.lerp(t.border, t.muted, hover));

        if (equipped) { // badge on the icon corner
            int bx = x + CARD_W / 2 + 12;
            int by = y + 30;
            UiDraw.rrect(ctx, bx, by, 11, 11, t.kitty ? 5 : 2, t.accent);
            if (t.kitty) {
                UiIcons.heart(ctx, bx + 3, by + 3, t.onAccent);
            } else {
                UiDraw.mono(ctx, UiIcons.CHECK, bx + 2, by + 3, t.onAccent);
            }
        }

        List<OrderedText> lines = textRenderer.wrapLines(Text.literal(c.name()), CARD_W - 8);
        int ty = y + 42;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            OrderedText line = lines.get(i);
            ctx.drawText(textRenderer, line, x + (CARD_W - textRenderer.getWidth(line)) / 2, ty,
                    selected || hover > 0.5f ? t.text : Theme.lerp(t.muted, t.text, 0.6f), false);
            ty += 9;
        }
        String cat = fit(CosmeticCategories.label(c.definition().category()).getString(), CARD_W - 8);
        txt(ctx, cat, x + (CARD_W - textRenderer.getWidth(cat)) / 2, y + 62, t.dim);

        // equip / remove chip
        int cx = x + 6, cy = y + CARD_H - 16, cw = CARD_W - 12;
        int chipFill = equipped ? t.accentSoft : Theme.lerp(t.panelAlt, t.accent, hover);
        UiDraw.rrect(ctx, cx, cy, cw, 12, t.buttonRadius(12), chipFill);
        Text chip = Text.translatable(equipped ? "eqsual_cosmetics.menu.remove" : "eqsual_cosmetics.menu.equip");
        txt(ctx, chip, cx + (cw - textRenderer.getWidth(chip)) / 2, cy + 2,
                equipped ? t.accent : hover > 0.5f ? t.onAccent : t.muted);
    }

    // ------------------------------------------------------------------ home

    private void drawHome(DrawContext ctx, Theme t) {
        // welcome banner
        UiDraw.card(ctx, contentX, contentY, contentW, 50, t.radius + 2, t.border, t.accentSoft);
        ctx.fill(contentX + 10, contentY + 10, contentX + 13, contentY + 40, t.accent);
        txt(ctx, Text.translatable("eqsual_cosmetics.home.title").formatted(Formatting.BOLD), contentX + 20, contentY + 12, t.text);
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.home.subtitle"), contentW - 34), contentX + 20, contentY + 26, t.muted);
        if (t.kitty) {
            UiIcons.heart(ctx, contentX + contentW - 24, contentY + 10, t.accent);
            UiIcons.heart(ctx, contentX + contentW - 14, contentY + 22, Theme.alpha(t.accent, 0.6f));
            UiIcons.bow(ctx, contentX + contentW - 40, contentY + 30, t.accent);
        }

        // stat tiles
        String[] labels = {"eqsual_cosmetics.home.stat_total", "eqsual_cosmetics.home.stat_favorites", "eqsual_cosmetics.home.stat_wearing"};
        String[] values = {String.valueOf(CosmeticRegistry.all().size()), String.valueOf(CosmeticConfig.favorites.size()),
                CosmeticState.equippedCount() + "/" + SLOTS.length};
        int tw = (contentW - 12) / 3;
        for (int i = 0; i < 3; i++) {
            int x = contentX + i * (tw + 6);
            UiDraw.card(ctx, x, contentY + 56, tw, 34, t.radius + 1, t.border, t.card);
            txt(ctx, Text.literal(values[i]).formatted(Formatting.BOLD), x + 8, contentY + 62, t.accent);
            txt(ctx, fit(I18n.translate(labels[i]), tw - 12), x + 8, contentY + 74, t.muted);
        }

        // currently wearing
        txt(ctx, Text.translatable("eqsual_cosmetics.home.wearing"), contentX + 2, contentY + 98, t.accent);
        int rowH = Math.max(14, Math.min(20, (contentH - 112 - 30) / 5));
        for (int i = 0; i < SLOTS.length; i++) {
            int y = homeRowY(i, rowH);
            UiDraw.card(ctx, contentX, y, contentW, rowH, t.radius, t.border, t.card);
            txt(ctx, fit(I18n.translate(SLOTS[i].langKey()), 70), contentX + 8, y + (rowH - 8) / 2, t.muted);
            Cosmetic c = CosmeticRegistry.get(CosmeticState.equippedKey(SLOTS[i]));
            if (c != null) {
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, c.definition().icon(), contentX + 80, y + (rowH - 12) / 2,
                        0f, 0f, 12, 12, 32, 32, 32, 32);
                txt(ctx, fit(c.name(), contentW - 130), contentX + 96, y + (rowH - 8) / 2, t.text);
            } else {
                txt(ctx, Text.translatable("eqsual_cosmetics.home.none"), contentX + 80, y + (rowH - 8) / 2, t.dim);
            }
        }
    }

    // ------------------------------------------------------------------ settings

    private void drawSettings(DrawContext ctx, Theme t, int mx, int my) {
        txt(ctx, Text.translatable("eqsual_cosmetics.settings.theme"), contentX + 2, contentY + 2, t.accent);
        for (int i = 0; i < Theme.ALL.length; i++) {
            Theme th = Theme.ALL[i];
            int[] r = themeCard(i);
            boolean active = th == t;
            boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3] && popup == Popup.NONE;
            UiDraw.card(ctx, r[0], r[1], r[2], r[3], t.radius + 2,
                    active ? t.accent : hover ? t.borderStrong : t.border, t.card);
            // mini preview of that theme
            int px = r[0] + 6, py = r[1] + 6, pw = r[2] - 12;
            UiDraw.rrect(ctx, px, py, pw, 28, th.radius, th.panel);
            UiDraw.rrect(ctx, px + 3, py + 3, 14, 22, th.radius, th.panelAlt);
            UiDraw.rrect(ctx, px + 20, py + 3, pw - 23, 7, th.radius, th.accent);
            UiDraw.rrect(ctx, px + 20, py + 13, (pw - 26) / 2, 12, th.radius, th.card);
            UiDraw.rrect(ctx, px + 23 + (pw - 26) / 2, py + 13, (pw - 26) / 2, 12, th.radius, th.card);
            Text name = Text.translatable(th.nameKey);
            txt(ctx, name, r[0] + 8, r[1] + 40, active ? t.accent : t.text);
            if (active) {
                UiDraw.mono(ctx, UiIcons.CHECK, r[0] + r[2] - 14, r[1] + 41, t.accent);
            }
        }
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.settings.kitty_hint"), contentW), contentX + 2, contentY + 110, t.dim);

        txt(ctx, Text.translatable("eqsual_cosmetics.settings.display"), contentX + 2, contentY + 116 + 0, t.accent);
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.settings.show_hint"), contentW - 200), contentX + 198, contentY + 133, t.dim);
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.settings.anim_hint"), contentW - 200), contentX + 198, contentY + 155, t.dim);

        Text key = Keybinds.openMenu != null ? Keybinds.openMenu.getBoundKeyLocalizedText() : Text.literal("K");
        txt(ctx, Text.translatable("eqsual_cosmetics.settings.controls"), contentX + 2, contentY + 176, t.accent);
        txt(ctx, Text.translatable("eqsual_cosmetics.settings.keybind", key), contentX + 2, contentY + 188, t.text);
        txt(ctx, fit(I18n.translate("eqsual_cosmetics.settings.keybind_hint"), contentW), contentX + 2, contentY + 199, t.dim);
    }

    // ------------------------------------------------------------------ popup

    private void drawPopup(DrawContext ctx, Theme t) {
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, t.overlay);
        int pw = 250, ph = 84;
        int px = panelX + (panelW - pw) / 2;
        int py = panelY + (panelH - ph) / 2;
        UiDraw.rrect(ctx, px + 2, py + 3, pw, ph, t.radius + 3, 0x55000000);
        UiDraw.card(ctx, px, py, pw, ph, t.radius + 3, t.accent, t.panel);
        String base = popup == Popup.CLEAR_ALL ? "eqsual_cosmetics.popup.clear" : "eqsual_cosmetics.popup.reset";
        txt(ctx, Text.translatable(base + ".title").formatted(Formatting.BOLD), px + 16, py + 12, t.text);
        txt(ctx, fit(I18n.translate(base + ".body"), pw - 32), px + 16, py + 28, t.muted);
        if (t.kitty) {
            UiIcons.heart(ctx, px + pw - 24, py + 12, t.accent);
        }
    }
}
