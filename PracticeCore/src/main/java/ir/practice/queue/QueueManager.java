package ir.practice.queue;

import ir.practice.PracticePlugin;
import ir.practice.kit.PracticeKit;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public final class QueueManager {
    private final PracticePlugin plugin;
    private final Map<String, Deque<UUID>> queues = new HashMap<>();

    public QueueManager(PracticePlugin plugin) {
        this.plugin = plugin;
        startActionBarTask();
    }

    public void joinQueue(Player player, PracticeKit kit) {
        PracticeProfile profile = plugin.getProfileManager().getOrCreate(player.getUniqueId());
        if (profile.getState() == PlayerState.MATCH || profile.getState() == PlayerState.SPECTATING) {
            Text.actionBar(player, "<red>You are already in a match.</red>");
            return;
        }
        if (profile.getState() == PlayerState.QUEUE) {
            leaveQueue(player, false);
        }

        Deque<UUID> queue = queues.computeIfAbsent(kit.getId(), k -> new ArrayDeque<>());
        queue.addLast(player.getUniqueId());
        profile.setState(PlayerState.QUEUE);
        profile.setQueuedKitId(kit.getId());

        plugin.getLobbyManager().giveQueueItems(player);
        plugin.getScoreboardManager().update(player);
        Text.actionBar(player, "<gray>Queued for </gray>" + kit.getDisplayName());

        tryMatch(kit);
    }

    public void leaveQueue(Player player, boolean notify) {
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null || profile.getState() != PlayerState.QUEUE) return;

        String kitId = profile.getQueuedKitId();
        if (kitId != null) {
            Deque<UUID> queue = queues.get(kitId);
            if (queue != null) queue.remove(player.getUniqueId());
        }

        profile.setState(PlayerState.LOBBY);
        profile.setQueuedKitId(null);
        plugin.getLobbyManager().giveLobbyItems(player);
        plugin.getScoreboardManager().update(player);
        if (notify) {
            Text.actionBar(player, "<red>Left the queue.</red>");
        }
    }

    private void tryMatch(PracticeKit kit) {
        Deque<UUID> queue = queues.get(kit.getId());
        if (queue == null || queue.size() < 2) return;

        UUID firstId = queue.pollFirst();
        UUID secondId = queue.pollFirst();
        Player p1 = firstId != null ? Bukkit.getPlayer(firstId) : null;
        Player p2 = secondId != null ? Bukkit.getPlayer(secondId) : null;

        if (p1 == null || !p1.isOnline()) {
            if (p2 != null && p2.isOnline()) queue.addFirst(p2.getUniqueId());
            return;
        }
        if (p2 == null || !p2.isOnline()) {
            queue.addFirst(p1.getUniqueId());
            return;
        }

        boolean started = plugin.getMatchManager().startMatch(kit, p1, p2);
        if (!started) {
            queue.addFirst(p2.getUniqueId());
            queue.addFirst(p1.getUniqueId());
            Text.actionBar(p1, "<yellow>Waiting for a free arena...</yellow>");
            Text.actionBar(p2, "<yellow>Waiting for a free arena...</yellow>");
        }
    }

    public int getQueueSize(String kitId) {
        Deque<UUID> q = queues.get(kitId.toLowerCase(Locale.ROOT));
        return q == null ? 0 : q.size();
    }

    public int getTotalQueued() {
        return queues.values().stream().mapToInt(Deque::size).sum();
    }

    private void startActionBarTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            for (Map.Entry<String, Deque<UUID>> entry : queues.entrySet()) {
                PracticeKit kit = plugin.getKitManager().getKit(entry.getKey());
                if (kit == null) continue;
                if (entry.getValue().size() >= 2) {
                    tryMatch(kit);
                }
                for (UUID uuid : entry.getValue()) {
                    Player p = Bukkit.getPlayer(uuid);
                    PracticeProfile profile = plugin.getProfileManager().get(uuid);
                    if (p == null || profile == null) continue;
                    long seconds = Math.max(0, (now - profile.getQueueJoinTime()) / 1000L);
                    Text.actionBar(p, "<gray>Searching </gray>" + kit.getDisplayName() + " <dark_gray>|</dark_gray> <yellow>" + seconds + "s</yellow>");
                }
            }
        }, 20L, 20L);
    }
}
