package ir.practice.listener;

import ir.practice.PracticePlugin;
import ir.practice.kit.PracticeKit;
import ir.practice.lobby.QueueMenu;
import ir.practice.match.Match;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class LobbyListener implements Listener {
    private final PracticePlugin plugin;

    public LobbyListener(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.joinMessage(null); // Clean UI, no chat spam
        plugin.getLobbyManager().sendToLobby(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.quitMessage(null);
        Player player = event.getPlayer();
        plugin.getQueueManager().leaveQueue(player, false);
        Match match = plugin.getMatchManager().getMatch(player);
        if (match != null) {
            PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
            if (profile != null && profile.getState() == PlayerState.SPECTATING) {
                match.removeSpectator(player);
            } else {
                match.forfeit(player.getUniqueId());
            }
        }
        plugin.getProfileManager().remove(player.getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null) return;

        if (profile.getState() == PlayerState.LOBBY || profile.getState() == PlayerState.QUEUE) {
            double minY = plugin.getConfig().getDouble("lobby.min-y-bounce", 40.0);
            if (event.getTo().getY() < minY && plugin.getLobbyManager().getLobbySpawn() != null) {
                player.teleport(plugin.getLobbyManager().getLobbySpawn());
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        Player player = event.getPlayer();
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null || (profile.getState() != PlayerState.LOBBY && profile.getState() != PlayerState.QUEUE)) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String action = item.getItemMeta().getPersistentDataContainer()
                .get(plugin.getLobbyManager().getActionKey(), PersistentDataType.STRING);
        if (action == null) return;

        event.setCancelled(true);
        switch (action) {
            case "open_queue" -> plugin.getQueueMenu().open(player);
            case "leave_queue" -> plugin.getQueueManager().leaveQueue(player, true);
            case "stats" -> Text.actionBar(player, "<green>Wins: " + profile.getWins() + "</green> <dark_gray>|</dark_gray> <red>Losses: " + profile.getLosses() + "</red>");
            case "matches_info" -> Text.actionBar(player, "<aqua>Active players in matches: " + plugin.getMatchManager().getTotalPlaying() + "</aqua>");
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (event.getInventory().getHolder() instanceof QueueMenu.MenuHolder) {
            event.setCancelled(true);
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String kitId = clicked.getItemMeta().getPersistentDataContainer()
                    .get(plugin.getQueueMenu().getKitKey(), PersistentDataType.STRING);
            if (kitId != null) {
                PracticeKit kit = plugin.getKitManager().getKit(kitId);
                if (kit != null) {
                    player.closeInventory();
                    plugin.getQueueManager().joinQueue(player, kit);
                }
            }
            return;
        }

        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile != null && (profile.getState() == PlayerState.LOBBY || profile.getState() == PlayerState.QUEUE)) {
            if (!player.hasPermission("practice.admin") || player.getGameMode() != org.bukkit.GameMode.CREATIVE) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onLobbyDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile != null && profile.getState() != PlayerState.MATCH) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null) return;
        if (profile.getState() != PlayerState.MATCH) {
            event.setCancelled(true);
            return;
        }
        Match match = plugin.getMatchManager().getMatch(player);
        if (match != null && match.getKit().hasRule(ir.practice.kit.KitRule.NO_HUNGER)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        PracticeProfile profile = plugin.getProfileManager().get(event.getPlayer().getUniqueId());
        if (profile != null && profile.getState() != PlayerState.MATCH) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLobbyBreak(BlockBreakEvent event) {
        PracticeProfile profile = plugin.getProfileManager().get(event.getPlayer().getUniqueId());
        if (profile != null && profile.getState() != PlayerState.MATCH
                && event.getPlayer().getGameMode() != org.bukkit.GameMode.CREATIVE) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLobbyPlace(BlockPlaceEvent event) {
        PracticeProfile profile = plugin.getProfileManager().get(event.getPlayer().getUniqueId());
        if (profile != null && profile.getState() != PlayerState.MATCH
                && event.getPlayer().getGameMode() != org.bukkit.GameMode.CREATIVE) {
            event.setCancelled(true);
        }
    }
}
