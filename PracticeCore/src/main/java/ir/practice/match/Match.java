package ir.practice.match;

import ir.practice.PracticePlugin;
import ir.practice.arena.Arena;
import ir.practice.arena.ArenaResetTracker;
import ir.practice.kit.KitRule;
import ir.practice.kit.PracticeKit;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public final class Match {
    private final PracticePlugin plugin;
    private final UUID id = UUID.randomUUID();
    private final PracticeKit kit;
    private final Arena arena;
    private final ArenaResetTracker resetTracker;
    private final UUID redPlayer;
    private final UUID bluePlayer;
    private final Set<UUID> spectators = new HashSet<>();
    private final Set<UUID> respawning = new HashSet<>();

    private MatchState state = MatchState.STARTING;
    private boolean redBedAlive;
    private boolean blueBedAlive;
    private int redGoals = 0;
    private int blueGoals = 0;
    private long startTimeMs;
    private BukkitTask emeraldTask;

    public Match(PracticePlugin plugin, PracticeKit kit, Arena arena, Player red, Player blue) {
        this.plugin = plugin;
        this.kit = kit;
        this.arena = arena;
        this.resetTracker = new ArenaResetTracker(arena);
        this.redPlayer = red.getUniqueId();
        this.bluePlayer = blue.getUniqueId();
        this.redBedAlive = kit.hasRule(KitRule.HAS_BED);
        this.blueBedAlive = kit.hasRule(KitRule.HAS_BED);
    }

    public UUID getId() { return id; }
    public PracticeKit getKit() { return kit; }
    public Arena getArena() { return arena; }
    public ArenaResetTracker getResetTracker() { return resetTracker; }
    public MatchState getState() { return state; }
    public boolean isRespawning(UUID uuid) { return respawning.contains(uuid); }
    public int getGoals(MatchTeam team) { return team == MatchTeam.RED ? redGoals : blueGoals; }
    public boolean isBedAlive(MatchTeam team) { return team == MatchTeam.RED ? redBedAlive : blueBedAlive; }

    public MatchTeam getTeam(UUID uuid) {
        if (redPlayer.equals(uuid)) return MatchTeam.RED;
        if (bluePlayer.equals(uuid)) return MatchTeam.BLUE;
        return null;
    }

    public UUID getOpponent(UUID uuid) {
        return redPlayer.equals(uuid) ? bluePlayer : redPlayer;
    }

    public List<Player> getParticipants() {
        List<Player> list = new ArrayList<>(2);
        Player r = Bukkit.getPlayer(redPlayer);
        Player b = Bukkit.getPlayer(bluePlayer);
        if (r != null) list.add(r);
        if (b != null) list.add(b);
        return list;
    }

    public List<Player> getAllViewers() {
        List<Player> list = new ArrayList<>(getParticipants());
        for (UUID spec : spectators) {
            Player p = Bukkit.getPlayer(spec);
            if (p != null) list.add(p);
        }
        return list;
    }

    public void start() {
        if (kit.hasRule(KitRule.HAS_BED)) {
            int radius = plugin.getConfig().getInt("match.bed-defense-scan-radius", 4);
            resetTracker.scanInitialBedDefenses(radius);
        }

        setupPlayer(Bukkit.getPlayer(redPlayer), MatchTeam.RED);
        setupPlayer(Bukkit.getPlayer(bluePlayer), MatchTeam.BLUE);
        syncMatchVisibility();

        int countdown = plugin.getConfig().getInt("match.countdown-seconds", 3);
        startCountdown(countdown);
    }

    private void setupPlayer(Player p, MatchTeam team) {
        if (p == null) return;
        PracticeProfile profile = plugin.getProfileManager().getOrCreate(p.getUniqueId());
        profile.setState(PlayerState.MATCH);
        profile.setMatchId(id);
        profile.setQueuedKitId(null);

        plugin.getLobbyManager().clearPlayerBorder(p);
        plugin.getProfileManager().resetPlayerVitals(p);
        plugin.getProfileManager().applyCombatAttributes(p);
        p.setGameMode(GameMode.SURVIVAL);
        p.setAllowFlight(false);
        p.setFlying(false);

        Location spawn = team == MatchTeam.RED ? arena.getSpawnRed() : arena.getSpawnBlue();
        p.teleport(spawn);
        kit.applyTo(p, team, plugin.getGoldenHeadKey());
        plugin.getScoreboardManager().update(p);
    }

    private void startCountdown(int seconds) {
        state = MatchState.STARTING;
        final int[] left = {seconds};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (state == MatchState.ENDING) {
                task.cancel();
                return;
            }
            if (left[0] <= 0) {
                state = MatchState.RUNNING;
                startTimeMs = System.currentTimeMillis();
                for (Player p : getAllViewers()) {
                    Text.title(p, "<green>FIGHT!</green>", kit.getDisplayName(), 0, 700, 200);
                    p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                    plugin.getScoreboardManager().update(p);
                }
                startEmeraldGeneratorIfNeeded();
                task.cancel();
                return;
            }
            for (Player p : getAllViewers()) {
                Text.title(p, "<yellow>" + left[0] + "</yellow>", "<gray>Get ready</gray>", 0, 800, 150);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
            }
            left[0]--;
        }, 0L, 20L);
    }

    private void startEmeraldGeneratorIfNeeded() {
        if (!kit.hasRule(KitRule.EMERALD_RUSH) || arena.getCenter() == null) return;
        long ticks = plugin.getConfig().getInt("match.emerald-spawn-interval-seconds", 12) * 20L;
        emeraldTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (state != MatchState.RUNNING) return;
            Location center = arena.getCenter();
            if (center.getWorld() != null) {
                center.getWorld().dropItemNaturally(center.clone().add(0, 1, 0), new ItemStack(Material.EMERALD));
            }
        }, ticks, ticks);
    }

    public void handleBedBreak(Player breaker, MatchTeam bedTeam) {
        if (state != MatchState.RUNNING) return;
        if (bedTeam == MatchTeam.RED) redBedAlive = false;
        else blueBedAlive = false;

        for (Player p : getAllViewers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.8f, 1.1f);
            Text.title(p, "<red>BED DESTROYED!</red>", bedTeam.coloredName() + " <gray>can no longer respawn</gray>", 100, 1200, 300);
            plugin.getScoreboardManager().update(p);
        }
    }

    public void handleDeath(Player victim) {
        if (state != MatchState.RUNNING || respawning.contains(victim.getUniqueId())) return;
        MatchTeam team = getTeam(victim.getUniqueId());
        if (team == null) return;

        // Bridge mode: instant respawn at base
        if (kit.hasRule(KitRule.PORTAL_GOAL)) {
            respawnImmediate(victim, team);
            return;
        }

        // Bed modes: respawn if bed is alive
        if (kit.hasRule(KitRule.HAS_BED) && isBedAlive(team)) {
            startRespawnTimer(victim, team, Math.max(1, kit.getRespawnSeconds()));
            return;
        }

        // Final elimination
        end(team.opposite());
    }

    public void handleGoalScored(Player scorer, MatchTeam scorerTeam) {
        if (state != MatchState.RUNNING || !kit.hasRule(KitRule.PORTAL_GOAL)) return;
        if (scorerTeam == MatchTeam.RED) redGoals++;
        else blueGoals++;

        int target = Math.max(1, kit.getGoalsToWin());
        if (getGoals(scorerTeam) >= target) {
            end(scorerTeam);
            return;
        }

        for (Player p : getAllViewers()) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            Text.title(p, scorerTeam.coloredName() + " <gold>SCORED!</gold>",
                    "<red>" + redGoals + "</red> <gray>-</gray> <blue>" + blueGoals + "</blue>",
                    100, 1000, 200);
            plugin.getScoreboardManager().update(p);
        }

        Player r = Bukkit.getPlayer(redPlayer);
        Player b = Bukkit.getPlayer(bluePlayer);
        if (r != null) respawnImmediate(r, MatchTeam.RED);
        if (b != null) respawnImmediate(b, MatchTeam.BLUE);
        startCountdown(2);
    }

    private void respawnImmediate(Player player, MatchTeam team) {
        plugin.getProfileManager().resetPlayerVitals(player);
        player.teleport(team == MatchTeam.RED ? arena.getSpawnRed() : arena.getSpawnBlue());
        kit.applyTo(player, team, plugin.getGoldenHeadKey());
    }

    private void startRespawnTimer(Player victim, MatchTeam team, int seconds) {
        respawning.add(victim.getUniqueId());
        plugin.getProfileManager().resetPlayerVitals(victim);
        victim.setGameMode(GameMode.SPECTATOR);
        victim.teleport(arena.getSpectatorSpawn());

        final int[] left = {seconds};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (state != MatchState.RUNNING || !victim.isOnline()) {
                respawning.remove(victim.getUniqueId());
                task.cancel();
                return;
            }
            if (left[0] <= 0) {
                respawning.remove(victim.getUniqueId());
                victim.setGameMode(GameMode.SURVIVAL);
                respawnImmediate(victim, team);
                Text.actionBar(victim, "<green>Respawned!</green>");
                task.cancel();
                return;
            }
            Text.title(victim, "<red>YOU DIED</red>", "<gray>Respawning in <yellow>" + left[0] + "s</yellow></gray>", 0, 800, 100);
            left[0]--;
        }, 0L, 20L);
    }

    public void addSpectator(Player spectator) {
        spectators.add(spectator.getUniqueId());
        PracticeProfile profile = plugin.getProfileManager().getOrCreate(spectator.getUniqueId());
        profile.setState(PlayerState.SPECTATING);
        profile.setMatchId(id);

        plugin.getLobbyManager().clearPlayerBorder(spectator);
        spectator.setGameMode(GameMode.SPECTATOR);
        spectator.teleport(arena.getSpectatorSpawn());
        syncMatchVisibility();
        plugin.getScoreboardManager().update(spectator);
        Text.actionBar(spectator, "<gray>Spectating </gray>" + kit.getDisplayName() + " <dark_gray>|</dark_gray> <yellow>/leave</yellow>");
    }

    public void removeSpectator(Player spectator) {
        if (spectators.remove(spectator.getUniqueId())) {
            plugin.getLobbyManager().sendToLobby(spectator);
        }
    }

    public void forfeit(UUID quitter) {
        MatchTeam team = getTeam(quitter);
        if (team != null && state != MatchState.ENDING) {
            end(team.opposite());
        }
    }

    public void end(MatchTeam winnerTeam) {
        if (state == MatchState.ENDING) return;
        state = MatchState.ENDING;
        if (emeraldTask != null) emeraldTask.cancel();

        UUID winnerId = winnerTeam == MatchTeam.RED ? redPlayer : bluePlayer;
        UUID loserId = winnerTeam == MatchTeam.RED ? bluePlayer : redPlayer;

        PracticeProfile winProf = plugin.getProfileManager().get(winnerId);
        PracticeProfile loseProf = plugin.getProfileManager().get(loserId);
        if (winProf != null) winProf.incrementWins();
        if (loseProf != null) loseProf.incrementLosses();

        Player winner = Bukkit.getPlayer(winnerId);
        String winnerName = winner != null ? winner.getName() : winnerTeam.name();

        for (Player p : getAllViewers()) {
            boolean isWinner = p.getUniqueId().equals(winnerId);
            String title = isWinner ? "<green>VICTORY!</green>" : "<red>DEFEAT</red>";
            Text.title(p, title, "<gray>Winner: <gold>" + winnerName + "</gold></gray>", 100, 2000, 400);
            p.playSound(p.getLocation(), isWinner ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_VILLAGER_NO, 1f, 1f);
        }

        long delayTicks = plugin.getConfig().getInt("match.end-delay-seconds", 4) * 20L;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : getAllViewers()) {
                plugin.getLobbyManager().sendToLobby(p);
            }
            spectators.clear();
            respawning.clear();
            resetTracker.restore();
            arena.setInUse(false);
            plugin.getMatchManager().unregister(id);
        }, delayTicks);
    }

    public void forceCleanupImmediate() {
        if (emeraldTask != null) emeraldTask.cancel();
        resetTracker.restore();
        arena.setInUse(false);
    }

    public long getElapsedSeconds() {
        return startTimeMs == 0L ? 0L : Math.max(0L, (System.currentTimeMillis() - startTimeMs) / 1000L);
    }

    private void syncMatchVisibility() {
        Set<UUID> matchPlayers = new HashSet<>();
        matchPlayers.add(redPlayer);
        matchPlayers.add(bluePlayer);

        for (Player viewer : getAllViewers()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.equals(viewer)) continue;
                if (matchPlayers.contains(online.getUniqueId())) {
                    viewer.showPlayer(plugin, online);
                } else {
                    viewer.hidePlayer(plugin, online);
                }
            }
        }
    }
}
