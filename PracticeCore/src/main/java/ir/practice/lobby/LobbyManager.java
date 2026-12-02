package ir.practice.lobby;

import ir.practice.PracticePlugin;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.ItemBuilder;
import ir.practice.util.LocationUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.WorldBorder;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class LobbyManager {
    private final PracticePlugin plugin;
    private final NamespacedKey actionKey;
    private Location lobbySpawn;

    public LobbyManager(PracticePlugin plugin) {
        this.plugin = plugin;
        this.actionKey = new NamespacedKey(plugin, "lobby_action");
        loadSpawn();
    }

    public void loadSpawn() {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("lobby.spawn");
        Location loaded = LocationUtil.read(sec);
        if (loaded == null && !Bukkit.getWorlds().isEmpty()) {
            loaded = Bukkit.getWorlds().get(0).getSpawnLocation();
        }
        this.lobbySpawn = loaded;
    }

    public void setLobbySpawn(Location loc) {
        this.lobbySpawn = loc.clone();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("lobby.spawn");
        if (sec == null) sec = plugin.getConfig().createSection("lobby.spawn");
        LocationUtil.write(sec, loc);
        plugin.saveConfig();
    }

    public Location getLobbySpawn() {
        return lobbySpawn;
    }

    public NamespacedKey getActionKey() {
        return actionKey;
    }

    public void sendToLobby(Player player) {
        PracticeProfile profile = plugin.getProfileManager().getOrCreate(player.getUniqueId());
        profile.setState(PlayerState.LOBBY);
        profile.setMatchId(null);
        profile.setQueuedKitId(null);

        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.setFlying(false);
        plugin.getProfileManager().resetPlayerVitals(player);
        plugin.getProfileManager().applyCombatAttributes(player);

        if (lobbySpawn != null) {
            player.teleport(lobbySpawn);
            applyLobbyBorder(player);
        }

        giveLobbyItems(player);
        updateLobbyVisibility(player);
        plugin.getScoreboardManager().update(player);
    }

    public void giveLobbyItems(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);

        player.getInventory().setItem(0, new ItemBuilder(Material.IRON_SWORD)
                .name("<gold>Unranked Queue</gold>")
                .lore("<gray>Right-click to choose a mode</gray>")
                .unbreakable()
                .tag(actionKey, "open_queue")
                .build());

        player.getInventory().setItem(4, new ItemBuilder(Material.COMPASS)
                .name("<aqua>Active Matches</aqua>")
                .lore("<gray>Use /spectate <player></gray>")
                .tag(actionKey, "matches_info")
                .build());

        player.getInventory().setItem(8, new ItemBuilder(Material.BOOK)
                .name("<yellow>Your Stats</yellow>")
                .lore("<gray>Right-click to view stats</gray>")
                .tag(actionKey, "stats")
                .build());
    }

    public void giveQueueItems(Player player) {
        player.getInventory().clear();
        player.getInventory().setItem(8, new ItemBuilder(Material.RED_DYE)
                .name("<red>Leave Queue</red>")
                .lore("<gray>Right-click to cancel matchmaking</gray>")
                .tag(actionKey, "leave_queue")
                .build());
    }

    public void applyLobbyBorder(Player player) {
        if (!plugin.getConfig().getBoolean("lobby.use-player-worldborder", true) || lobbySpawn == null) {
            player.setWorldBorder(null);
            return;
        }
        double size = plugin.getConfig().getDouble("lobby.worldborder-size", 160.0);
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(lobbySpawn.getX(), lobbySpawn.getZ());
        border.setSize(size);
        border.setWarningDistance(4);
        player.setWorldBorder(border);
    }

    public void clearPlayerBorder(Player player) {
        player.setWorldBorder(null);
    }

    public void updateLobbyVisibility(Player player) {
        boolean hideInLobby = plugin.getConfig().getBoolean("lobby.hide-other-players-in-lobby", false);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            PracticeProfile otherProfile = plugin.getProfileManager().get(other.getUniqueId());
            if (otherProfile == null) continue;
            boolean otherInLobby = otherProfile.getState() == PlayerState.LOBBY || otherProfile.getState() == PlayerState.QUEUE;
            if (otherInLobby && !hideInLobby) {
                player.showPlayer(plugin, other);
                other.showPlayer(plugin, player);
            } else {
                player.hidePlayer(plugin, other);
                other.hidePlayer(plugin, player);
            }
        }
    }
}
