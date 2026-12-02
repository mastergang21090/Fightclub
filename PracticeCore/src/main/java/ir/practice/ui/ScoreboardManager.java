package ir.practice.ui;

import ir.practice.PracticePlugin;
import ir.practice.kit.KitRule;
import ir.practice.match.Match;
import ir.practice.match.MatchTeam;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;

public final class ScoreboardManager {
    private final PracticePlugin plugin;

    public ScoreboardManager(PracticePlugin plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                update(player);
            }
        }, 20L, 20L);
    }

    public void update(Player player) {
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null) return;

        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = board.registerNewObjective("practice", Criteria.DUMMY, Text.parse("<gold><bold>PRACTICE</bold></gold>"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        List<String> lines = new ArrayList<>();
        lines.add("&8&m------------------");

        if (profile.getState() == PlayerState.MATCH || profile.getState() == PlayerState.SPECTATING) {
            Match match = plugin.getMatchManager().getMatch(player);
            if (match != null) {
                lines.add("&fKit: &e" + match.getKit().getId());
                lines.add("&fTime: &a" + formatTime(match.getElapsedSeconds()));
                if (match.getKit().hasRule(KitRule.HAS_BED)) {
                    lines.add("&cRed Bed: " + (match.isBedAlive(MatchTeam.RED) ? "&a✔" : "&c✘"));
                    lines.add("&9Blue Bed: " + (match.isBedAlive(MatchTeam.BLUE) ? "&a✔" : "&c✘"));
                } else if (match.getKit().hasRule(KitRule.PORTAL_GOAL)) {
                    lines.add("&cRed Goals: &f" + match.getGoals(MatchTeam.RED) + "/" + match.getKit().getGoalsToWin());
                    lines.add("&9Blue Goals: &f" + match.getGoals(MatchTeam.BLUE) + "/" + match.getKit().getGoalsToWin());
                }
            }
        } else {
            lines.add("&fOnline: &e" + Bukkit.getOnlinePlayers().size());
            lines.add("&fPlaying: &a" + plugin.getMatchManager().getTotalPlaying());
            lines.add("&fQueued: &b" + plugin.getQueueManager().getTotalQueued());
            lines.add(" ");
            lines.add("&fWins: &a" + profile.getWins() + " &8| &fLosses: &c" + profile.getLosses());
            if (profile.getState() == PlayerState.QUEUE) {
                lines.add("&eQueue: &f" + profile.getQueuedKitId());
            }
        }

        lines.add("&8&m------------------ ");

        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String colored = ChatColor.translateAlternateColorCodes('&', lines.get(i));
            // Guarantee unique scoreboard entry keys
            String unique = colored + ChatColor.values()[i % 10];
            obj.getScore(unique).setScore(score--);
        }
        player.setScoreboard(board);
    }

    private String formatTime(long totalSec) {
        long min = totalSec / 60;
        long sec = totalSec % 60;
        return String.format("%02d:%02d", min, sec);
    }
}
