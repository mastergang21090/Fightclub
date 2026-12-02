package ir.practice.arena;

import ir.practice.PracticePlugin;
import ir.practice.util.LocationUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class ArenaManager {
    private final PracticePlugin plugin;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final File file;

    public ArenaManager(PracticePlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
    }

    public void load() {
        arenas.clear();
        if (!file.exists()) {
            plugin.saveResource("arenas.yml", false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = cfg.getConfigurationSection("arenas");
        if (root == null) return;

        for (String name : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(name);
            if (sec == null) continue;
            Arena arena = new Arena(name);
            arena.setPos1(LocationUtil.read(sec.getConfigurationSection("pos1")));
            arena.setPos2(LocationUtil.read(sec.getConfigurationSection("pos2")));
            arena.setSpawnRed(LocationUtil.read(sec.getConfigurationSection("spawnRed")));
            arena.setSpawnBlue(LocationUtil.read(sec.getConfigurationSection("spawnBlue")));
            arena.setBedRed(LocationUtil.read(sec.getConfigurationSection("bedRed")));
            arena.setBedBlue(LocationUtil.read(sec.getConfigurationSection("bedBlue")));
            arena.setGoalRed(LocationUtil.read(sec.getConfigurationSection("goalRed")));
            arena.setGoalBlue(LocationUtil.read(sec.getConfigurationSection("goalBlue")));
            arena.setCenter(LocationUtil.read(sec.getConfigurationSection("center")));
            arena.setMaxBuildY(sec.getInt("maxBuildY", 120));
            arena.setVoidY(sec.getInt("voidY", 60));
            for (String k : sec.getStringList("kits")) {
                arena.getKits().add(k.toLowerCase(Locale.ROOT));
            }
            arenas.put(name.toLowerCase(Locale.ROOT), arena);
        }
        plugin.getLogger().info("Loaded " + arenas.size() + " arenas.");
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Arena arena : arenas.values()) {
            ConfigurationSection sec = cfg.createSection("arenas." + arena.getName());
            if (arena.getPos1() != null) LocationUtil.write(sec.createSection("pos1"), arena.getPos1());
            if (arena.getPos2() != null) LocationUtil.write(sec.createSection("pos2"), arena.getPos2());
            if (arena.getSpawnRed() != null) LocationUtil.write(sec.createSection("spawnRed"), arena.getSpawnRed());
            if (arena.getSpawnBlue() != null) LocationUtil.write(sec.createSection("spawnBlue"), arena.getSpawnBlue());
            if (arena.getBedRed() != null) LocationUtil.write(sec.createSection("bedRed"), arena.getBedRed());
            if (arena.getBedBlue() != null) LocationUtil.write(sec.createSection("bedBlue"), arena.getBedBlue());
            if (arena.getGoalRed() != null) LocationUtil.write(sec.createSection("goalRed"), arena.getGoalRed());
            if (arena.getGoalBlue() != null) LocationUtil.write(sec.createSection("goalBlue"), arena.getGoalBlue());
            if (arena.getCenter() != null) LocationUtil.write(sec.createSection("center"), arena.getCenter());
            sec.set("maxBuildY", arena.getMaxBuildY());
            sec.set("voidY", arena.getVoidY());
            sec.set("kits", new ArrayList<>(arena.getKits()));
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save arenas.yml: " + e.getMessage());
        }
    }

    public Arena createArena(String name) {
        Arena arena = new Arena(name);
        arenas.put(name.toLowerCase(Locale.ROOT), arena);
        return arena;
    }

    public Arena getArena(String name) {
        return arenas.get(name.toLowerCase(Locale.ROOT));
    }

    public Collection<Arena> getAllArenas() {
        return Collections.unmodifiableCollection(arenas.values());
    }

    public Arena allocateFreeArena(String kitId) {
        String key = kitId.toLowerCase(Locale.ROOT);
        List<Arena> candidates = new ArrayList<>();
        for (Arena arena : arenas.values()) {
            if (!arena.isInUse() && arena.isReady() && arena.getKits().contains(key)) {
                candidates.add(arena);
            }
        }
        if (candidates.isEmpty()) return null;
        Collections.shuffle(candidates);
        Arena chosen = candidates.get(0);
        chosen.setInUse(true);
        return chosen;
    }
}
