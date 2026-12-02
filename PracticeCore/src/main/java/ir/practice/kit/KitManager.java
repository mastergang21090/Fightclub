package ir.practice.kit;

import ir.practice.PracticePlugin;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.*;

public final class KitManager {
    private final PracticePlugin plugin;
    private final Map<String, PracticeKit> kits = new LinkedHashMap<>();

    public KitManager(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        kits.clear();
        File file = new File(plugin.getDataFolder(), "kits.yml");
        if (!file.exists()) {
            plugin.saveResource("kits.yml", false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = cfg.getConfigurationSection("kits");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;

            String display = sec.getString("display-name", id);
            Material icon = parseMat(sec.getString("icon", "IRON_SWORD"), Material.IRON_SWORD);
            int slot = sec.getInt("slot", 10);
            int respawn = sec.getInt("respawn-seconds", 0);
            int goals = sec.getInt("goals-to-win", 0);

            Set<KitRule> rules = EnumSet.noneOf(KitRule.class);
            for (String r : sec.getStringList("rules")) {
                try {
                    rules.add(KitRule.valueOf(r.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Unknown KitRule '" + r + "' in kit " + id);
                }
            }

            Map<Integer, ItemStack> items = new HashMap<>();
            ConfigurationSection itemSec = sec.getConfigurationSection("items");
            if (itemSec != null) {
                for (String key : itemSec.getKeys(false)) {
                    try {
                        int invSlot = Integer.parseInt(key);
                        String raw = itemSec.getString(key, "AIR:1");
                        String[] parts = raw.split(":");
                        Material mat = parseMat(parts[0], Material.AIR);
                        int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
                        if (mat != Material.AIR) {
                            items.put(invSlot, new ItemStack(mat, amount));
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }

            ConfigurationSection armorSec = sec.getConfigurationSection("armor");
            Material helmet = armorSec != null ? parseMat(armorSec.getString("helmet"), Material.AIR) : Material.AIR;
            Material chest = armorSec != null ? parseMat(armorSec.getString("chestplate"), Material.AIR) : Material.AIR;
            Material legs = armorSec != null ? parseMat(armorSec.getString("leggings"), Material.AIR) : Material.AIR;
            Material boots = armorSec != null ? parseMat(armorSec.getString("boots"), Material.AIR) : Material.AIR;

            kits.put(id.toLowerCase(Locale.ROOT), new PracticeKit(
                    id.toLowerCase(Locale.ROOT), display, icon, slot, respawn, goals,
                    rules, items, helmet, chest, legs, boots
            ));
        }
        plugin.getLogger().info("Loaded " + kits.size() + " practice kits.");
    }

    private Material parseMat(String name, Material fallback) {
        if (name == null) return fallback;
        Material mat = Material.matchMaterial(name);
        return mat != null ? mat : fallback;
    }

    public PracticeKit getKit(String id) {
        return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<PracticeKit> getAllKits() {
        return Collections.unmodifiableCollection(kits.values());
    }
}
