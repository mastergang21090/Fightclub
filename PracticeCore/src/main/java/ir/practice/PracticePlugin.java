package ir.practice;

import ir.practice.arena.ArenaManager;
import ir.practice.command.PlayerCommands;
import ir.practice.command.PracticeAdminCommand;
import ir.practice.kit.KitManager;
import ir.practice.listener.LobbyListener;
import ir.practice.listener.MatchCombatListener;
import ir.practice.listener.MatchWorldListener;
import ir.practice.lobby.LobbyManager;
import ir.practice.lobby.QueueMenu;
import ir.practice.match.MatchManager;
import ir.practice.player.ProfileManager;
import ir.practice.queue.QueueManager;
import ir.practice.ui.ScoreboardManager;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class PracticePlugin extends JavaPlugin {
    private NamespacedKey goldenHeadKey;
    private ProfileManager profileManager;
    private KitManager kitManager;
    private ArenaManager arenaManager;
    private LobbyManager lobbyManager;
    private QueueMenu queueMenu;
    private QueueManager queueManager;
    private MatchManager matchManager;
    private ScoreboardManager scoreboardManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.goldenHeadKey = new NamespacedKey(this, "golden_head");

        this.profileManager = new ProfileManager(this);
        this.kitManager = new KitManager(this);
        this.kitManager.load();

        this.arenaManager = new ArenaManager(this);
        this.arenaManager.load();

        this.scoreboardManager = new ScoreboardManager(this);
        this.lobbyManager = new LobbyManager(this);
        this.matchManager = new MatchManager(this);
        this.queueManager = new QueueManager(this);
        this.queueMenu = new QueueMenu(this);

        getServer().getPluginManager().registerEvents(new LobbyListener(this), this);
        getServer().getPluginManager().registerEvents(new MatchCombatListener(this), this);
        getServer().getPluginManager().registerEvents(new MatchWorldListener(this), this);

        PracticeAdminCommand adminCmd = new PracticeAdminCommand(this);
        registerCmd("practice", adminCmd);

        PlayerCommands playerCmd = new PlayerCommands(this);
        registerCmd("queue", playerCmd);
        registerCmd("duel", playerCmd);
        registerCmd("leave", playerCmd);
        registerCmd("spectate", playerCmd);

        getLogger().info("PracticeCore enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (matchManager != null) {
            matchManager.shutdownAll();
        }
    }

    private void registerCmd(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
        }
    }

    public NamespacedKey getGoldenHeadKey() { return goldenHeadKey; }
    public ProfileManager getProfileManager() { return profileManager; }
    public KitManager getKitManager() { return kitManager; }
    public ArenaManager getArenaManager() { return arenaManager; }
    public LobbyManager getLobbyManager() { return lobbyManager; }
    public QueueMenu getQueueMenu() { return queueMenu; }
    public QueueManager getQueueManager() { return queueManager; }
    public MatchManager getMatchManager() { return matchManager; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
}
