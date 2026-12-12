package pl.autorynek;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Bot {
    enum State { IDLE, OPENING, SCANNING, CONFIRMING, SELLING }

    private static final Pattern PRICE = Pattern.compile("(\\d[\\d\\s,.]*)\\s*([kKmM])?");

    final Config cfg;
    boolean enabled;
    State state = State.IDLE;
    int cooldown, timeout, page, sortLeft, marketSync, prevTotal = -1, sellFails;
    public int bought;

    Bot(Config cfg) { this.cfg = cfg; }

    void setEnabled(MinecraftClient mc, boolean on) {
        enabled = on; state = State.IDLE; cooldown = 0; prevTotal = -1; sellFails = 0;
        msg(mc, on ? "Włączony." : "Wyłączony.");
    }

    void tick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.interactionManager == null) return;
        if (cooldown > 0) { cooldown--; return; }
        switch (state) {
            case IDLE -> idle(mc);
            case OPENING -> opening(mc);
            case SCANNING -> scanning(mc);
            case CONFIRMING -> confirming(mc);
            case SELLING -> selling(mc);
        }
    }

    private void idle(MinecraftClient mc) {
        if (mc.currentScreen != null) {
            if (mc.currentScreen instanceof HandledScreen<?>) { mc.player.closeHandledScreen(); cooldown = cfg.actionDelayTicks; }
            return;
        }
        if (countSellable(mc) > 0) { state = State.SELLING; return; }
        mc.player.networkHandler.sendChatCommand(strip(cfg.marketCommand));
        state = State.OPENING; timeout = 60; cooldown = cfg.actionDelayTicks;
    }

    private void opening(MinecraftClient mc) {
        if (mc.currentScreen instanceof GenericContainerScreen) {
            page = 0; sortLeft = cfg.sortSlot >= 0 ? cfg.sortClicks : 0;
            state = State.SCANNING; cooldown = cfg.actionDelayTicks; return;
        }
        if (--timeout <= 0) { state = State.IDLE; cooldown = cfg.refreshDelayTicks; }
    }

    private void scanning(MinecraftClient mc) {
        if (!(mc.currentScreen instanceof GenericContainerScreen gs)) { state = State.IDLE; cooldown = cfg.refreshDelayTicks; return; }
        GenericContainerScreenHandler h = gs.getScreenHandler();
        int size = h.getRows() * 9;
        if (sortLeft > 0) { click(mc, h, cfg.sortSlot); sortLeft--; cooldown = cfg.actionDelayTicks; return; }

        for (int i = 0; i < size; i++) {
            ItemStack st = h.getSlot(i).getStack();
            Config.Rule r = find(st);
            if (r == null) continue;
            double p = parsePrice(st);
            if (p <= 0) continue;
            double unit = cfg.priceIsPerUnit ? p : p / st.getCount();
            if (unit <= r.maxBuy && r.sell * (1 - cfg.marketFee) > unit) {
                msg(mc, "Kupuję " + st.getCount() + "x " + id(st) + " po " + fmt(unit) + "/szt.");
                click(mc, h, i);
                bought++; marketSync = h.syncId; state = State.CONFIRMING; timeout = 40; cooldown = cfg.actionDelayTicks;
                return;
            }
        }
        if (cfg.nextPageSlot >= 0 && page + 1 < cfg.maxPages) {
            click(mc, h, cfg.nextPageSlot); page++; cooldown = cfg.actionDelayTicks; return;
        }
        mc.player.closeHandledScreen();
        state = State.IDLE; cooldown = cfg.refreshDelayTicks;
    }

    private void confirming(MinecraftClient mc) {
        if (mc.currentScreen instanceof GenericContainerScreen gs && gs.getScreenHandler().syncId != marketSync) {
            GenericContainerScreenHandler h = gs.getScreenHandler();
            int size = h.getRows() * 9;
            for (int i = 0; i < size; i++) {
                if (cfg.confirmItems.contains(id(h.getSlot(i).getStack()))) {
                    click(mc, h, i); state = State.IDLE; cooldown = cfg.actionDelayTicks * 2; return;
                }
            }
            mc.player.closeHandledScreen();
            state = State.IDLE; cooldown = cfg.actionDelayTicks; return;
        }
        if (--timeout <= 0) { state = State.IDLE; cooldown = cfg.actionDelayTicks; }
    }

    private void selling(MinecraftClient mc) {
        if (mc.currentScreen != null) {
            if (mc.currentScreen instanceof HandledScreen<?>) { mc.player.closeHandledScreen(); cooldown = cfg.actionDelayTicks; }
            return;
        }
        PlayerInventory inv = mc.player.getInventory();
        int total = countSellable(mc);
        if (total == 0) { state = State.IDLE; cooldown = cfg.actionDelayTicks; prevTotal = -1; sellFails = 0; return; }

        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getStack(i);
            Config.Rule r = find(st);
            if (r == null || r.sell <= 0) continue;
            if (i >= 9) { // przenieś do aktualnego slotu hotbara
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, i, inv.getSelectedSlot(), SlotActionType.SWAP, mc.player);
                cooldown = 4; return;
            }
            if (inv.getSelectedSlot() != i) { inv.setSelectedSlot(i); cooldown = 3; return; }

            if (prevTotal >= 0 && total >= prevTotal && ++sellFails >= 3) {
                msg(mc, "Wystawianie nie działa (3 próby). Sprawdź sellCommand. Wyłączam.");
                setEnabled(mc, false); return;
            }
            if (prevTotal >= 0 && total < prevTotal) sellFails = 0;
            prevTotal = total;
            String cmd = cfg.sellCommand.replace("{price}", fmt(r.sell * st.getCount()));
            msg(mc, "Wystawiam " + st.getCount() + "x " + id(st) + " za " + fmt(r.sell * st.getCount()));
            mc.player.networkHandler.sendChatCommand(strip(cmd));
            cooldown = cfg.actionDelayTicks * 2;
            return;
        }
    }

    // ---------- helpers ----------

    private int countSellable(MinecraftClient mc) {
        int n = 0;
        PlayerInventory pi = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack st = pi.getStack(i);
            Config.Rule r = find(st);
            if (r != null && r.sell > 0) n += st.getCount();
        }
        return n;
    }

    private void click(MinecraftClient mc, GenericContainerScreenHandler h, int slot) {
        mc.interactionManager.clickSlot(h.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    /** Najbardziej pasująca reguła: item + enchanty (co najmniej podane poziomy; brak enchantów w regule = item bez enchantów). */
    Config.Rule find(ItemStack st) {
        if (st.isEmpty()) return null;
        String id = id(st);
        Map<String, Integer> have = null;
        Config.Rule best = null;
        int bestScore = -1;
        for (Config.Rule r : cfg.rules) {
            if (!r.item.equals(id)) continue;
            if (r.nameContains != null && !r.nameContains.isBlank()
                    && !clean(st.getName().getString()).toLowerCase(Locale.ROOT).contains(r.nameContains.trim().toLowerCase(Locale.ROOT))) continue;
            if (have == null) have = enchantsOf(st);
            Map<String, Integer> need = r.enchantMap();
            if (need.isEmpty()) {
                if (!have.isEmpty()) continue;
            } else {
                boolean ok = true;
                for (Map.Entry<String, Integer> e : need.entrySet())
                    if (have.getOrDefault(e.getKey(), 0) < e.getValue()) { ok = false; break; }
                if (!ok) continue;
            }
            int score = need.values().stream().mapToInt(Integer::intValue).sum() + (r.nameContains != null && !r.nameContains.isBlank() ? 1 : 0);
            if (score > bestScore) { best = r; bestScore = score; }
        }
        return best;
    }

    static Map<String, Integer> enchantsOf(ItemStack st) {
        Map<String, Integer> m = new HashMap<>();
        ItemEnchantmentsComponent[] comps = {
                st.get(DataComponentTypes.ENCHANTMENTS), st.get(DataComponentTypes.STORED_ENCHANTMENTS) };
        for (ItemEnchantmentsComponent comp : comps) {
            if (comp == null) continue;
            for (var e : comp.getEnchantmentEntries()) {
                int lvl = e.getIntValue();
                e.getKey().getKey().ifPresent(k -> m.merge(k.getValue().toString(), lvl, Math::max));
            }
        }
        return m;
    }

    static String id(ItemStack st) { return Registries.ITEM.getId(st.getItem()).toString(); }
    static String strip(String s) { return s.startsWith("/") ? s.substring(1) : s; }
    static String clean(String s) { return s.replaceAll("§.", ""); }
    static String fmt(double v) { return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v); }

    double parsePrice(ItemStack st) {
        LoreComponent lore = st.get(DataComponentTypes.LORE);
        if (lore == null) return -1;
        String must = cfg.priceLineContains == null ? "" : cfg.priceLineContains.toLowerCase(Locale.ROOT);
        for (Text line : lore.lines()) {
            String s = clean(line.getString());
            if (!must.isEmpty() && !s.toLowerCase(Locale.ROOT).contains(must)) continue;
            Matcher m = PRICE.matcher(s);
            if (!m.find()) continue;
            String num = m.group(1).trim().replace(" ", "");
            if (num.matches("\\d{1,3}(\\.\\d{3})+")) num = num.replace(".", "");   // 1.500 -> 1500
            num = num.replace(",", "");
            while (num.endsWith(".")) num = num.substring(0, num.length() - 1);
            try {
                double v = Double.parseDouble(num);
                String suf = m.group(2);
                if (suf != null) v *= suf.equalsIgnoreCase("k") ? 1_000 : 1_000_000;
                return v;
            } catch (NumberFormatException ignored) {}
        }
        return -1;
    }

    /** F8 w GUI rynku: wypisuje sloty, itemy i wykrytą cenę – do ustawienia configu. */
    void dump(MinecraftClient mc) {
        if (!(mc.currentScreen instanceof GenericContainerScreen gs)) return;
        GenericContainerScreenHandler h = gs.getScreenHandler();
        for (int i = 0; i < h.getRows() * 9; i++) {
            ItemStack st = h.getSlot(i).getStack();
            if (st.isEmpty()) continue;
            StringBuilder sb = new StringBuilder("#" + i + " " + id(st) + " x" + st.getCount()
                    + " ench=" + enchantsOf(st) + " cena=" + fmt(parsePrice(st)) + " | " + clean(st.getName().getString()));
            LoreComponent lc = st.get(DataComponentTypes.LORE);
            if (lc != null) for (Text t : lc.lines()) sb.append(" / ").append(clean(t.getString()));
            msg(mc, sb.toString());
        }
    }

    static void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("§6[AutoRynek]§r " + s), false);
    }
}
