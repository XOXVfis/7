package pl.autorynek;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.*;

public class RynekScreen extends Screen {
    static final int BG = 0xF00E1217, PANEL = 0xFF171D24, PANEL2 = 0xFF202934, HOVER = 0xFF2B3744;
    static final int ACC = 0xFFFFB347, GREEN = 0xFF4CD6A5, RED = 0xFFE5534B, TXT = 0xFFE6EDF3, MUT = 0xFF8B98A5, DARK = 0xFF0E1217;

    static final String[] TABS = {"Dodaj przedmiot", "Reguły", "Kupowanie"};
    static final String[] CATS = {"Wszystkie", "Bronie", "Zbroje", "Narzędzia", "Książki", "Surowce", "Jedzenie", "Bloki", "Inne"};
    static final Item[] ICONS = {Items.CHEST, Items.DIAMOND_SWORD, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_PICKAXE,
            Items.ENCHANTED_BOOK, Items.IRON_INGOT, Items.GOLDEN_APPLE, Items.GRASS_BLOCK, Items.ENDER_CHEST};

    // id, max poziom, typ (A zbroja, W melee, R dystans, T narzędzia, X wszystko), nazwa
    static final String[][] ENCH = {
            {"mending", "1", "X", "Naprawa"}, {"unbreaking", "3", "X", "Niezniszczalność"},
            {"efficiency", "5", "T", "Wydajność"}, {"fortune", "3", "T", "Szczęście"}, {"silk_touch", "1", "T", "Jedwabny dotyk"},
            {"luck_of_the_sea", "3", "T", "Szczęście rybaka"}, {"lure", "3", "T", "Przynęta"},
            {"sharpness", "5", "W", "Ostrość"}, {"smite", "5", "W", "Pogromca nieumarłych"}, {"bane_of_arthropods", "5", "W", "Zmora stawonogów"},
            {"knockback", "2", "W", "Odrzut"}, {"fire_aspect", "2", "W", "Aspekt ognia"}, {"looting", "3", "W", "Grabież"},
            {"sweeping_edge", "3", "W", "Szerokie cięcie"}, {"impaling", "5", "W", "Przebijanie"}, {"riptide", "3", "W", "Torpeda"},
            {"channeling", "1", "W", "Przewodnictwo"}, {"loyalty", "3", "W", "Lojalność"}, {"density", "5", "W", "Gęstość"},
            {"breach", "4", "W", "Przełamanie"}, {"wind_burst", "3", "W", "Podmuch wiatru"},
            {"power", "5", "R", "Moc"}, {"punch", "2", "R", "Uderzenie"}, {"flame", "1", "R", "Płomień"}, {"infinity", "1", "R", "Nieskończoność"},
            {"multishot", "1", "R", "Wielostrzał"}, {"quick_charge", "3", "R", "Szybkie ładowanie"}, {"piercing", "4", "R", "Przebicie"},
            {"protection", "4", "A", "Ochrona"}, {"fire_protection", "4", "A", "Ochrona przed ogniem"},
            {"blast_protection", "4", "A", "Ochrona przed wybuchami"}, {"projectile_protection", "4", "A", "Ochrona przed pociskami"},
            {"feather_falling", "4", "A", "Miękkie lądowanie"}, {"respiration", "3", "A", "Oddychanie"}, {"aqua_affinity", "1", "A", "Powinowactwo wodne"},
            {"thorns", "3", "A", "Ciernie"}, {"depth_strider", "3", "A", "Podwodny chód"}, {"frost_walker", "2", "A", "Mroźny chód"},
            {"soul_speed", "3", "A", "Prędkość dusz"}, {"swift_sneak", "3", "A", "Szybkie skradanie"},
            {"binding_curse", "1", "A", "Klątwa uwiązania"}, {"vanishing_curse", "1", "X", "Klątwa zniknięcia"}
    };

    static final String[] SKEYS = {"marketCommand", "sellCommand", "sortSlot", "nextPageSlot", "maxPages",
            "actionDelayTicks", "refreshDelayTicks", "marketFee", "confirmItems"};
    static final String[] SLABELS = {"Komenda rynku (bez /)", "Komenda wystawiania ({price})", "Slot sortowania (-1 = brak)",
            "Slot następnej strony (-1 = brak)", "Ile stron skanować", "Przerwa między akcjami (ticki)",
            "Odświeżanie rynku (ticki)", "Prowizja rynku (0.05 = 5%)", "Przyciski potwierdzenia (id po przecinku)"};

    static Map<String, List<Item>> BY_CAT;
    static List<Item> ALL;

    static void ensureBuilt() {
        if (BY_CAT != null) return;
        BY_CAT = new LinkedHashMap<>();
        for (String c : CATS) BY_CAT.put(c, new ArrayList<>());
        ALL = new ArrayList<>();
        for (Item it : Registries.ITEM) {
            String p = Registries.ITEM.getId(it).getPath();
            if (it == Items.AIR || p.contains("spawn_egg") || p.contains("command_block") || p.startsWith("structure_")
                    || p.startsWith("test_") || Set.of("barrier", "light", "debug_stick", "knowledge_book", "bedrock",
                    "jigsaw", "spawner", "reinforced_deepslate", "petrified_oak_slab", "chorus_plant", "farmland",
                    "end_portal_frame", "budding_amethyst", "infested_stone").contains(p)) continue;
            BY_CAT.get(catOf(it)).add(it);
            ALL.add(it);
        }
        Comparator<Item> byName = Comparator.comparing(i -> i.getName().getString());
        BY_CAT.values().forEach(l -> l.sort(byName));
        ALL.sort(byName);
        BY_CAT.put("Wszystkie", ALL);
    }

    static String catOf(Item it) {
        String p = Registries.ITEM.getId(it).getPath();
        if (p.equals("enchanted_book")) return "Książki";
        if (p.endsWith("_sword") || Set.of("bow", "crossbow", "trident", "mace", "arrow", "spectral_arrow", "tipped_arrow").contains(p)) return "Bronie";
        if (p.endsWith("_helmet") || p.endsWith("_chestplate") || p.endsWith("_leggings") || p.endsWith("_boots")
                || Set.of("elytra", "shield", "totem_of_undying").contains(p)) return "Zbroje";
        if (p.endsWith("_pickaxe") || p.endsWith("_axe") || p.endsWith("_shovel") || p.endsWith("_hoe")
                || Set.of("fishing_rod", "shears", "flint_and_steel", "carrot_on_a_stick").contains(p)) return "Narzędzia";
        if (it.getDefaultStack().contains(DataComponentTypes.FOOD)) return "Jedzenie";
        if (p.contains("ingot") || p.contains("nugget") || p.startsWith("raw_") || p.endsWith("_scrap")
                || Set.of("diamond", "emerald", "coal", "charcoal", "lapis_lazuli", "redstone", "quartz", "amethyst_shard",
                "ender_pearl", "blaze_rod", "blaze_powder", "gunpowder", "string", "leather", "slime_ball", "bone", "ghast_tear",
                "phantom_membrane", "prismarine_shard", "echo_shard", "nether_star", "shulker_shell", "heart_of_the_sea",
                "glowstone_dust", "flint", "feather", "ender_eye").contains(p)) return "Surowce";
        if (it instanceof BlockItem) return "Bloki";
        return "Inne";
    }

    static String enchName(String fullId) {
        String id = fullId.startsWith("minecraft:") ? fullId.substring(10) : fullId;
        for (String[] e : ENCH) if (e[0].equals(id)) return e[3];
        return Text.translatable("enchantment." + fullId.replace(':', '.')).getString();
    }

    // ---- stan ----
    final Bot bot = AutoRynekClient.BOT;
    final Config cfg = AutoRynekClient.CFG;
    int mode = 0, cat = 0;
    final List<Item> shown = new ArrayList<>();
    int scroll, ovScroll;
    Item selected;
    final Map<String, Integer> selEnch = new LinkedHashMap<>();
    String searchText = "", buyText = "", sellText = "";
    boolean overlay;
    String toast = ""; int toastColor = GREEN; long toastUntil;
    ItemStack hoverStack;

    TextFieldWidget search, buyField, sellField;
    final TextFieldWidget[] sf = new TextFieldWidget[SKEYS.length];
    int x0, y0, W, H, sideW, rightW, cx, cw, rx, gx, gy, gw, gh, cols, vis;

    public RynekScreen() { super(Text.literal("AutoRynek")); ensureBuilt(); }

    @Override public boolean shouldPause() { return false; }

    String sval(int i) {
        return switch (i) {
            case 0 -> cfg.marketCommand;
            case 1 -> cfg.sellCommand;
            case 2 -> String.valueOf(cfg.sortSlot);
            case 3 -> String.valueOf(cfg.nextPageSlot);
            case 4 -> String.valueOf(cfg.maxPages);
            case 5 -> String.valueOf(cfg.actionDelayTicks);
            case 6 -> String.valueOf(cfg.refreshDelayTicks);
            case 7 -> Bot.fmt(cfg.marketFee);
            default -> String.join(",", cfg.confirmItems);
        };
    }

    @Override
    protected void init() {
        W = Math.min(width - 8, 620); H = Math.min(height - 8, 340);
        x0 = (width - W) / 2; y0 = (height - H) / 2;
        sideW = 100; rightW = W >= 480 ? 164 : 140;
        cx = x0 + sideW + 8; cw = W - sideW - rightW - 16; rx = x0 + W - rightW;
        gx = cx; gy = y0 + 56; gw = cw; gh = y0 + H - 8 - gy;
        cols = Math.max(1, gw / 22); vis = Math.max(1, gh / 22);

        search = new TextFieldWidget(textRenderer, cx, y0 + 34, cw, 16, Text.literal("Szukaj"));
        search.setPlaceholder(Text.literal("Nazwa przedmiotu, np. miecz..."));
        search.setMaxLength(40); search.setText(searchText);
        search.setChangedListener(s -> { searchText = s; scroll = 0; refresh(); });

        buyField = new TextFieldWidget(textRenderer, rx + 6, y0 + 78, rightW - 12, 16, Text.literal("kup"));
        buyField.setPlaceholder(Text.literal("np. 1500 albo 1.5k"));
        buyField.setTextPredicate(t -> t.matches("[0-9.,kKmM]*")); buyField.setText(buyText);
        buyField.setChangedListener(s -> buyText = s);

        sellField = new TextFieldWidget(textRenderer, rx + 6, y0 + 110, rightW - 12, 16, Text.literal("sprzedaj"));
        sellField.setPlaceholder(Text.literal("np. 2500 albo 2.5k"));
        sellField.setTextPredicate(t -> t.matches("[0-9.,kKmM]*")); sellField.setText(sellText);
        sellField.setChangedListener(s -> sellText = s);

        addSelectableChild(search); addSelectableChild(buyField); addSelectableChild(sellField);

        int fx0 = x0 + 12, fw = W - 24, colW = (fw - 12) / 2;
        for (int i = 0; i < SKEYS.length; i++) {
            int row = i < 8 ? i / 2 : 4, col = i < 8 ? i % 2 : 0, w = i < 8 ? colW : fw;
            TextFieldWidget f = new TextFieldWidget(textRenderer, fx0 + col * (colW + 12), y0 + 64 + row * 30, w, 16, Text.literal(SKEYS[i]));
            f.setMaxLength(80); f.setText(sval(i));
            final String key = SKEYS[i];
            f.setChangedListener(v -> AutoRynekClient.set(cfg, key, v));
            sf[i] = f; addSelectableChild(f);
        }
        updateVis();
        refresh();
    }

    void updateVis() {
        search.setVisible(mode == 0); buyField.setVisible(mode == 0); sellField.setVisible(mode == 0);
        for (TextFieldWidget f : sf) f.setVisible(mode == 2);
    }

    void refresh() {
        shown.clear();
        String q = searchText.toLowerCase(Locale.ROOT).trim();
        List<Item> src = q.isEmpty() ? BY_CAT.get(CATS[cat]) : ALL;
        for (Item it : src) {
            if (q.isEmpty() || it.getName().getString().toLowerCase(Locale.ROOT).contains(q)
                    || Registries.ITEM.getId(it).getPath().contains(q.replace(' ', '_'))) shown.add(it);
        }
    }

    // ---- pomocnicze ----
    static void border(DrawContext g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
    }
    static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    String fit(String s, int w) {
        if (textRenderer.getWidth(s) <= w) return s;
        return textRenderer.trimToWidth(s, Math.max(0, w - textRenderer.getWidth("…"))) + "…";
    }
    void button(DrawContext g, int x, int y, int w, int h, String label, int color, int mx, int my, boolean on) {
        boolean hov = on && in(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, !on ? PANEL2 : hov ? color : (color & 0x00FFFFFF) | 0xCC000000);
        g.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2 + 1, on ? DARK : MUT, false);
    }
    static double parse(String s) {
        try {
            s = s.trim().toLowerCase(Locale.ROOT).replace(',', '.');
            double m = 1;
            if (s.endsWith("k")) { m = 1e3; s = s.substring(0, s.length() - 1); }
            else if (s.endsWith("m")) { m = 1e6; s = s.substring(0, s.length() - 1); }
            return Double.parseDouble(s) * m;
        } catch (Exception e) { return -1; }
    }
    String enchSummary(Map<String, Integer> m) {
        if (m.isEmpty()) return "bez enchantów";
        StringJoiner j = new StringJoiner(", ");
        m.forEach((k, v) -> j.add(enchName(k) + " " + v));
        return j.toString();
    }
    void say(String s, int color) { toast = s; toastColor = color; toastUntil = System.currentTimeMillis() + 2500; }

    boolean fits(String[] e) {
        String c = selected == null ? "" : catOf(selected), t = e[2];
        return c.equals("Książki") || t.equals("X") || (c.equals("Zbroje") && t.equals("A"))
                || (c.equals("Narzędzia") && t.equals("T")) || (c.equals("Bronie") && (t.equals("W") || t.equals("R")));
    }

    /** Wszystkie enchanty; pasujące do przedmiotu na początku. */
    List<String[]> enchList() {
        List<String[]> a = new ArrayList<>(), b = new ArrayList<>();
        for (String[] e : ENCH) (fits(e) ? a : b).add(e);
        a.addAll(b);
        return a;
    }

    int[] ovGeom() {
        int ox = cx, oy = y0 + 30, ow = cw, oh = H - 38;
        int oc = ow >= 300 ? 3 : 2, cellW = (ow - 16) / oc, ly = oy + 24;
        int ovis = Math.max(1, (oy + oh - 6 - ly) / 16);
        return new int[]{ox, oy, ow, oh, oc, cellW, ly, ovis};
    }

    // ---- akcje ----
    void selectItem(Item it) { selected = it; selEnch.clear(); }

    void loadRule(Config.Rule r) {
        Identifier id = Identifier.tryParse(r.item);
        if (id == null) return;
        selected = Registries.ITEM.get(id);
        selEnch.clear(); selEnch.putAll(r.enchantMap());
        buyField.setText(Bot.fmt(r.maxBuy)); sellField.setText(Bot.fmt(r.sell));
        mode = 0; scroll = 0; overlay = false; updateVis();
    }

    Config.Rule makeRule(double b, double s) {
        Config.Rule r = new Config.Rule();
        r.item = Registries.ITEM.getId(selected).toString();
        r.maxBuy = b; r.sell = s; r.setEnchants(selEnch);
        return r;
    }

    boolean existsRule() {
        if (selected == null) return false;
        String k = makeRule(0, 0).key();
        for (Config.Rule r : cfg.rules) if (r.key().equals(k)) return true;
        return false;
    }

    void saveRule() {
        if (selected == null) { say("Najpierw wybierz przedmiot.", RED); return; }
        double b = parse(buyText), s = parse(sellText);
        if (b <= 0 || s <= 0) { say("Wpisz obie ceny (za sztukę).", RED); return; }
        Config.Rule r = makeRule(b, s);
        boolean upd = existsRule();
        cfg.rules.removeIf(x -> x.key().equals(r.key()));
        cfg.rules.add(r); cfg.save();
        say(upd ? "Zapisano zmiany." : "Zapisano regułę!", GREEN);
    }

    void toggleBot() { bot.setEnabled(MinecraftClient.getInstance(), !bot.enabled); }

    String keyName() {
        try { return AutoRynekClient.MARKET_KEY.getBoundKeyLocalizedText().getString(); } catch (Exception e) { return "F6"; }
    }

    void openMarketNow() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        String cmd = Bot.strip(cfg.marketCommand);
        mc.setScreen(null);
        mc.player.networkHandler.sendChatCommand(cmd);
    }

    // ---- rysowanie ----
    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        hoverStack = null;
        g.fill(0, 0, width, height, 0xA0000000);
        border(g, x0 - 1, y0 - 1, W + 2, H + 2, ACC);
        g.fill(x0, y0, x0 + W, y0 + H, BG);

        g.fill(x0, y0, x0 + W, y0 + 26, PANEL);
        g.fill(x0, y0 + 25, x0 + W, y0 + 26, ACC);
        g.drawText(textRenderer, Text.literal("AutoRynek").formatted(Formatting.BOLD), x0 + 10, y0 + 9, ACC, true);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x0 + 78 + i * 88;
            boolean a = i == mode, hov = in(mx, my, tx, y0 + 3, 84, 22);
            g.fill(tx, y0 + 3, tx + 84, y0 + 25, a ? PANEL2 : hov ? HOVER : PANEL);
            if (a) g.fill(tx, y0 + 23, tx + 84, y0 + 25, ACC);
            String label = i == 1 ? TABS[i] + " (" + cfg.rules.size() + ")" : TABS[i];
            g.drawText(textRenderer, fit(label, 78), tx + 42 - textRenderer.getWidth(fit(label, 78)) / 2, y0 + 10, a ? ACC : TXT, false);
        }
        String st = bot.enabled ? "● ON" : "● OFF";
        g.drawText(textRenderer, st, x0 + W - 80 - textRenderer.getWidth(st), y0 + 9, bot.enabled ? GREEN : RED, false);
        button(g, x0 + W - 72, y0 + 4, 64, 18, bot.enabled ? "STOP" : "START", bot.enabled ? RED : GREEN, mx, my, true);

        if (mode == 0) drawAdd(g, mx, my, delta);
        else if (mode == 1) drawRules(g, mx, my);
        else drawBuying(g, mx, my, delta);

        if (System.currentTimeMillis() < toastUntil) {
            int tw = textRenderer.getWidth(toast) + 16, tx = x0 + (W - tw) / 2, ty = y0 + H - 26;
            g.fill(tx, ty, tx + tw, ty + 16, 0xFF000000 | (toastColor & 0xFFFFFF));
            g.drawText(textRenderer, toast, tx + 8, ty + 4, DARK, false);
        }
        if (hoverStack != null && !overlay) {
            String tip = hoverStack.getName().getString();
            int tw = textRenderer.getWidth(tip) + 10, tx = Math.min(mx + 10, width - tw - 2), ty = Math.max(2, my - 6);
            g.fill(tx, ty, tx + tw, ty + 15, 0xF0121820);
            border(g, tx, ty, tw, 15, ACC);
            g.drawText(textRenderer, tip, tx + 5, ty + 4, TXT, false);
        }
    }

    void drawAdd(DrawContext g, int mx, int my, float delta) {
        g.fill(x0, y0 + 26, x0 + sideW, y0 + H, PANEL);
        for (int i = 0; i < CATS.length; i++) {
            int by = y0 + 32 + i * 24;
            boolean sel = i == cat, hov = in(mx, my, x0 + 4, by, sideW - 8, 22);
            g.fill(x0 + 4, by, x0 + sideW - 4, by + 22, sel ? PANEL2 : hov ? HOVER : PANEL);
            if (sel) g.fill(x0 + 4, by, x0 + 6, by + 22, ACC);
            g.drawItem(new ItemStack(ICONS[i]), x0 + 9, by + 3);
            g.drawText(textRenderer, fit(CATS[i], sideW - 36), x0 + 29, by + 7, sel ? ACC : TXT, false);
        }
        drawGrid(g, mx, my);
        search.render(g, mx, my, delta);
        drawRight(g, mx, my, delta);
        if (overlay) drawOverlay(g, mx, my);
    }

    void drawGrid(DrawContext g, int mx, int my) {
        int n = shown.size();
        int rowsTotal = (n + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rowsTotal - vis)));
        if (n == 0) g.drawText(textRenderer, "Brak wyników.", gx + 4, gy + 4, MUT, false);
        for (int r = 0; r < vis; r++) {
            for (int c = 0; c < cols; c++) {
                int idx = (scroll + r) * cols + c;
                if (idx >= n) break;
                Item it = shown.get(idx);
                int ix = gx + c * 22, iy = gy + r * 22;
                boolean hov = !overlay && in(mx, my, ix, iy, 20, 20);
                g.fill(ix, iy, ix + 20, iy + 20, hov ? HOVER : PANEL);
                if (it == selected) border(g, ix, iy, 20, 20, ACC);
                ItemStack st = it.getDefaultStack();
                g.drawItem(st, ix + 2, iy + 2);
                if (hov) hoverStack = st;
            }
        }
        if (rowsTotal > vis) {
            int bh = Math.max(12, gh * vis / rowsTotal);
            int by = gy + (gh - bh) * scroll / Math.max(1, rowsTotal - vis);
            g.fill(gx + gw - 3, gy, gx + gw, gy + gh, PANEL);
            g.fill(gx + gw - 3, by, gx + gw, by + bh, ACC);
        }
    }

    void drawRight(DrawContext g, int mx, int my, float delta) {
        g.fill(rx, y0 + 26, x0 + W, y0 + H, PANEL);
        g.fill(rx, y0 + 26, rx + 1, y0 + H, PANEL2);
        g.fill(rx + 6, y0 + 34, rx + 32, y0 + 60, PANEL2);
        if (selected == null) {
            g.drawText(textRenderer, "Wybierz przedmiot", rx + 38, y0 + 42, MUT, false);
        } else {
            g.drawItem(selected.getDefaultStack(), rx + 13, y0 + 41);
            g.drawText(textRenderer, fit(selected.getName().getString(), rightW - 44), rx + 38, y0 + 38, TXT, false);
            g.drawText(textRenderer, fit(enchSummary(selEnch), rightW - 44), rx + 38, y0 + 50, MUT, false);
        }
        g.drawText(textRenderer, "Kup do (za sztukę)", rx + 6, y0 + 67, ACC, false);
        g.drawText(textRenderer, "Sprzedaj za (za sztukę)", rx + 6, y0 + 99, ACC, false);
        buyField.render(g, mx, my, delta);
        sellField.render(g, mx, my, delta);

        button(g, rx + 6, y0 + 134, rightW - 12, 18, "Enchanty (" + selEnch.size() + ")", ACC, mx, my, selected != null);

        double b = parse(buyText), s = parse(sellText);
        if (b > 0 && s > 0) {
            double profit = s * (1 - cfg.marketFee) - b;
            g.drawText(textRenderer, "Zysk/szt: " + (profit >= 0 ? "+" : "") + Bot.fmt(Math.round(profit * 100) / 100.0)
                    + " (" + Math.round(profit / b * 100) + "%)", rx + 6, y0 + 160, profit > 0 ? GREEN : RED, false);
        }
        int n = 0;
        for (Map.Entry<String, Integer> e : selEnch.entrySet()) {
            if (n >= 4) { g.drawText(textRenderer, "…", rx + 6, y0 + 176 + n * 11, MUT, false); break; }
            g.drawText(textRenderer, fit("• " + enchName(e.getKey()) + " " + e.getValue(), rightW - 12), rx + 6, y0 + 176 + n * 11, TXT, false);
            n++;
        }
        button(g, rx + 6, y0 + H - 30, rightW - 12, 22, existsRule() ? "Zapisz zmiany" : "Zapisz", GREEN, mx, my, selected != null);
    }

    void drawOverlay(DrawContext g, int mx, int my) {
        int[] o = ovGeom();
        int ox = o[0], oy = o[1], ow = o[2], oh = o[3], oc = o[4], cellW = o[5], ly = o[6], ovis = o[7];
        g.fill(ox, oy, ox + ow, oy + oh, 0xFF121820);
        border(g, ox, oy, ow, oh, ACC);
        g.drawText(textRenderer, fit("Enchanty: LPM +1, PPM -1", ow - 70), ox + 8, oy + 8, ACC, false);
        button(g, ox + ow - 54, oy + 4, 48, 16, "Gotowe", GREEN, mx, my, true);
        List<String[]> list = enchList();
        int rowsTotal = (list.size() + oc - 1) / oc;
        ovScroll = Math.max(0, Math.min(ovScroll, Math.max(0, rowsTotal - ovis)));
        for (int r = 0; r < ovis; r++) {
            for (int c = 0; c < oc; c++) {
                int idx = (ovScroll + r) * oc + c;
                if (idx >= list.size()) break;
                String[] e = list.get(idx);
                int x = ox + 8 + c * cellW, y = ly + r * 16;
                int lvl = selEnch.getOrDefault("minecraft:" + e[0], 0);
                boolean hov = in(mx, my, x, y, cellW - 4, 14);
                g.fill(x, y, x + cellW - 4, y + 14, lvl > 0 ? 0xFF3A2E14 : hov ? HOVER : PANEL);
                if (lvl > 0) border(g, x, y, cellW - 4, 14, ACC);
                String lv = lvl + "/" + e[1];
                int col = lvl > 0 ? ACC : fits(e) ? TXT : MUT;
                g.drawText(textRenderer, fit(e[3], cellW - 12 - textRenderer.getWidth(lv)), x + 3, y + 3, col, false);
                g.drawText(textRenderer, lv, x + cellW - 8 - textRenderer.getWidth(lv), y + 3, lvl > 0 ? ACC : MUT, false);
            }
        }
    }

    void drawRules(DrawContext g, int mx, int my) {
        int lx = x0 + 8, lw = W - 16, ly = y0 + 54, rv = Math.max(1, (y0 + H - 8 - ly) / 28);
        g.drawText(textRenderer, "Twoje reguły (" + cfg.rules.size() + ") - kliknij, żeby edytować", lx, y0 + 36, ACC, false);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, cfg.rules.size() - rv)));
        if (cfg.rules.isEmpty()) {
            g.drawText(textRenderer, fit("Brak reguł. Wejdź w \"Dodaj przedmiot\", wybierz przedmiot i enchanty, ustaw ceny i kliknij Zapisz.", lw), lx, ly + 4, MUT, false);
        }
        for (int i = 0; i < rv; i++) {
            int idx = scroll + i;
            if (idx >= cfg.rules.size()) break;
            Config.Rule r = cfg.rules.get(idx);
            int ry = ly + i * 28;
            boolean hov = in(mx, my, lx, ry, lw, 26);
            g.fill(lx, ry, lx + lw, ry + 26, hov ? HOVER : PANEL);
            Identifier id = Identifier.tryParse(r.item);
            Item it = id == null ? Items.BARRIER : Registries.ITEM.get(id);
            g.drawItem(it.getDefaultStack(), lx + 5, ry + 5);
            g.drawText(textRenderer, fit(it.getName().getString() + " · " + enchSummary(r.enchantMap()), lw - 60), lx + 26, ry + 4, TXT, false);
            g.drawText(textRenderer, "kup ≤ " + Bot.fmt(r.maxBuy) + "  →  sprzedaj za " + Bot.fmt(r.sell), lx + 26, ry + 15, MUT, false);
            boolean xh = in(mx, my, lx + lw - 22, ry + 6, 14, 14);
            g.fill(lx + lw - 22, ry + 6, lx + lw - 8, ry + 20, xh ? RED : PANEL2);
            g.drawText(textRenderer, "x", lx + lw - 18, ry + 9, xh ? DARK : RED, false);
        }
    }

    void drawBuying(DrawContext g, int mx, int my, float delta) {
        g.drawText(textRenderer, "Ustawienia kupowania", x0 + 12, y0 + 36, ACC, false);
        String stat = "zakupy: " + bot.bought;
        g.drawText(textRenderer, stat, x0 + W - 12 - textRenderer.getWidth(stat), y0 + 36, MUT, false);
        int fx0 = x0 + 12, fw = W - 24, colW = (fw - 12) / 2;
        for (int i = 0; i < SKEYS.length; i++) {
            int row = i < 8 ? i / 2 : 4, col = i < 8 ? i % 2 : 0, w = i < 8 ? colW : fw;
            g.drawText(textRenderer, fit(SLABELS[i], w), fx0 + col * (colW + 12), y0 + 54 + row * 30, MUT, false);
            sf[i].render(g, mx, my, delta);
        }
        int by = y0 + H - 30, bw = (fw - 8) / 2;
        button(g, fx0, by, bw, 22, "Otwórz rynek (" + keyName() + ")", ACC, mx, my, true);
        button(g, fx0 + bw + 8, by, bw, 22, bot.enabled ? "STOP kupowania" : "START kupowania", bot.enabled ? RED : GREEN, mx, my, true);
    }

    // ---- wejście ----
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        setFocused(null);
        if (btn == 0 || btn == 1) {
            if (in(mx, my, x0 + W - 72, y0 + 4, 64, 18)) { toggleBot(); return true; }
            for (int i = 0; i < TABS.length; i++) {
                if (in(mx, my, x0 + 78 + i * 88, y0 + 3, 84, 22)) { mode = i; scroll = 0; overlay = false; updateVis(); return true; }
            }
            if (mode == 0 && clickAdd(mx, my, btn)) return true;
            if (mode == 1 && clickRules(mx, my)) return true;
            if (mode == 2) {
                int fx0 = x0 + 12, fw = W - 24, by = y0 + H - 30, bw = (fw - 8) / 2;
                if (in(mx, my, fx0, by, bw, 22)) { openMarketNow(); return true; }
                if (in(mx, my, fx0 + bw + 8, by, bw, 22)) { toggleBot(); return true; }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    boolean clickAdd(double mx, double my, int btn) {
        if (overlay) {
            int[] o = ovGeom();
            int ox = o[0], oy = o[1], ow = o[2], oh = o[3], oc = o[4], cellW = o[5], ly = o[6], ovis = o[7];
            if (in(mx, my, ox + ow - 54, oy + 4, 48, 16)) { overlay = false; return true; }
            if (in(mx, my, ox, oy, ow, oh)) {
                List<String[]> list = enchList();
                for (int r = 0; r < ovis; r++) for (int c = 0; c < oc; c++) {
                    int idx = (ovScroll + r) * oc + c;
                    if (idx >= list.size()) continue;
                    if (in(mx, my, ox + 8 + c * cellW, ly + r * 16, cellW - 4, 14)) {
                        String[] e = list.get(idx);
                        String key = "minecraft:" + e[0];
                        int max = Integer.parseInt(e[1]), cur = selEnch.getOrDefault(key, 0);
                        int next = btn == 1 ? Math.max(0, cur - 1) : (cur + 1 > max ? 0 : cur + 1);
                        if (next == 0) selEnch.remove(key); else selEnch.put(key, next);
                        return true;
                    }
                }
                return true;
            }
        }
        for (int i = 0; i < CATS.length; i++) {
            if (in(mx, my, x0 + 4, y0 + 32 + i * 24, sideW - 8, 22)) { cat = i; scroll = 0; refresh(); return true; }
        }
        if (in(mx, my, rx + 6, y0 + 134, rightW - 12, 18) && selected != null) { overlay = true; ovScroll = 0; return true; }
        if (in(mx, my, rx + 6, y0 + H - 30, rightW - 12, 22)) { saveRule(); return true; }
        for (int r = 0; r < vis; r++) for (int c = 0; c < cols; c++) {
            int idx = (scroll + r) * cols + c;
            if (idx >= shown.size()) continue;
            if (in(mx, my, gx + c * 22, gy + r * 22, 20, 20)) { selectItem(shown.get(idx)); return true; }
        }
        return false;
    }

    boolean clickRules(double mx, double my) {
        int lx = x0 + 8, lw = W - 16, ly = y0 + 54, rv = Math.max(1, (y0 + H - 8 - ly) / 28);
        for (int i = 0; i < rv; i++) {
            int idx = scroll + i;
            if (idx >= cfg.rules.size()) break;
            int ry = ly + i * 28;
            if (in(mx, my, lx + lw - 22, ry + 6, 14, 14)) { cfg.rules.remove(idx); cfg.save(); say("Usunięto.", RED); return true; }
            if (in(mx, my, lx, ry, lw, 26)) { loadRule(cfg.rules.get(idx)); return true; }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        int dir = (int) -Math.signum(vAmount);
        if (mode == 0 && overlay) { ovScroll += dir; return true; }
        if (mode == 1) { scroll += dir; return true; }
        if (mode == 0 && in(mx, my, cx, y0 + 30, cw, H - 30)) { scroll += dir; return true; }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }
}
