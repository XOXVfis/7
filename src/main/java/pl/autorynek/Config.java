package pl.autorynek;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Config {
    public static class Rule {
        public String item;     // np. minecraft:diamond_sword
        public double maxBuy;   // max cena ZA SZTUKĘ, za którą kupujesz
        public double sell;     // cena ZA SZTUKĘ, za którą wystawiasz
        public String nameContains = "";  // opcjonalnie: fragment nazwy przedmiotu (np. własna nazwa miecza)
        public List<String> enchants = new ArrayList<>(); // "minecraft:sharpness:5" = min. poziom; puste = item bez enchantów

        public Map<String, Integer> enchantMap() {
            Map<String, Integer> m = new LinkedHashMap<>();
            if (enchants == null) return m;
            for (String e : enchants) {
                int i = e.lastIndexOf(':');
                if (i < 0) continue;
                try { m.put(e.substring(0, i), Integer.parseInt(e.substring(i + 1))); } catch (NumberFormatException ignored) {}
            }
            return m;
        }

        public void setEnchants(Map<String, Integer> m) {
            enchants = new ArrayList<>();
            new TreeMap<>(m).forEach((k, v) -> enchants.add(k + ":" + v));
        }

        public String key() { return item + "|" + (nameContains == null ? "" : nameContains.toLowerCase()) + "|" + String.join(",", enchants == null ? List.of() : enchants); }
    }

    public String marketCommand = "ah";                 // komenda otwierająca rynek (bez /)
    public String sellCommand = "ah sell {price}";    // komenda wystawiania, {price} = cena całego stacka
    public String priceLineContains = "cena";              // fragment linii lore z ceną ("" = pierwsza liczba w lore)
    public boolean priceIsPerUnit = false;                 // czy cena w lore jest za sztukę (false = za cały stack)
    public int sortSlot = -1;                              // slot przycisku sortowania (-1 = brak)
    public int sortClicks = 1;                             // ile razy kliknąć sortowanie
    public int nextPageSlot = -1;                          // slot "następna strona" (-1 = brak)
    public int maxPages = 3;                               // ile stron przeglądać
    public int actionDelayTicks = 6;                       // przerwa między akcjami (20 ticków = 1 s)
    public int refreshDelayTicks = 40;                     // przerwa między odświeżeniami rynku
    public double marketFee = 0.0;                         // prowizja rynku, np. 0.05 = 5%
    public List<String> confirmItems = new ArrayList<>(List.of(
            "minecraft:lime_stained_glass_pane", "minecraft:emerald_block", "minecraft:lime_wool"));
    public List<Rule> rules = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("autorynek.json");
    }

    public static Config load() {
        try {
            if (Files.exists(path())) {
                Config c = GSON.fromJson(Files.readString(path()), Config.class);
                if (c != null) return c;
            }
        } catch (Exception ignored) {}
        Config c = new Config();
        c.save();
        return c;
    }

    public void save() {
        try { Files.writeString(path(), GSON.toJson(this)); } catch (IOException ignored) {}
    }
}
