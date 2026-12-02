package ir.practice.match;

import ir.practice.PracticePlugin;
import ir.practice.arena.Arena;
import ir.practice.kit.PracticeKit;
import ir.practice.player.PracticeProfile;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class MatchManager {
    private final PracticePlugin plugin;
    private final Map<UUID, Match> matches = new ConcurrentHashMap<>();
    // target -> (challenger -> kitId)
    private final Map<UUID, Map<UUID, String>> duelRequests = new ConcurrentHashMap<>();

    public MatchManager(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    public boolean startMatch(PracticeKit kit, Player red, Player blue) {
        Arena arena = plugin.getArenaManager().allocateFreeArena(kit.getId());
        if (arena == null) return false;

        Match match = new Match(plugin, kit, arena, red, blue);
        matches.put(match.getId(), match);
        match.start();
        return true;
    }

    public Match getMatch(UUID matchId) {
        return matchId == null ? null : matches.get(matchId);
    }

    public Match getMatch(Player player) {
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null || profile.getMatchId() == null) return null;
        return matches.get(profile.getMatchId());
    }

    public Match getMatchAt(Location loc) {
        for (Match match : matches.values()) {
            if (match.getArena().contains(loc)) {
                return match;
            }
        }
        return null;
    }

    public void unregister(UUID matchId) {
        matches.remove(matchId);
    }

    public int getPlayingCount(String kitId) {
        int count = 0;
        for (Match match : matches.values()) {
            if (match.getKit().getId().equalsIgnoreCase(kitId)) {
                count += 2;
            }
        }
        return count;
    }

    public int getTotalPlaying() {
        return matches.size() * 2;
    }

    public void addDuelRequest(UUID challenger, UUID target, String kitId) {
        duelRequests.computeIfAbsent(target, k -> new ConcurrentHashMap<>()).put(challenger, kitId);
    }

    public String consumeDuelRequest(UUID target, UUID challenger) {
        Map<UUID, String> reqs = duelRequests.get(target);
        return reqs == null ? null : reqs.remove(challenger);
    }

    public void shutdownAll() {
        for (Match match : matches.values()) {
            match.forceCleanupImmediate();
        }
        matches.clear();
    }
}
