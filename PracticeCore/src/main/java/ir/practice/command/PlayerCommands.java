package ir.practice.command;

import ir.practice.PracticePlugin;
import ir.practice.kit.PracticeKit;
import ir.practice.match.Match;
import ir.practice.player.PlayerState;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class PlayerCommands implements CommandExecutor {
    private final PracticePlugin plugin;

    public PlayerCommands(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        return switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "queue" -> handleQueue(player, args);
            case "leave" -> handleLeave(player);
            case "spectate" -> handleSpectate(player, args);
            case "duel" -> handleDuel(player, args);
            default -> true;
        };
    }

    private boolean handleQueue(Player player, String[] args) {
        if (args.length == 0) {
            plugin.getQueueMenu().open(player);
            return true;
        }
        PracticeKit kit = plugin.getKitManager().getKit(args[0]);
        if (kit == null) {
            Text.msg(player, "<red>Unknown kit: " + args[0] + "</red>");
            return true;
        }
        plugin.getQueueManager().joinQueue(player, kit);
        return true;
    }

    private boolean handleLeave(Player player) {
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        if (profile == null) return true;

        switch (profile.getState()) {
            case QUEUE -> plugin.getQueueManager().leaveQueue(player, true);
            case SPECTATING -> {
                Match m = plugin.getMatchManager().getMatch(player);
                if (m != null) m.removeSpectator(player);
            }
            case MATCH -> {
                Match m = plugin.getMatchManager().getMatch(player);
                if (m != null) m.forfeit(player.getUniqueId());
            }
            default -> Text.actionBar(player, "<gray>You are already in the lobby.</gray>");
        }
        return true;
    }

    private boolean handleSpectate(Player player, String[] args) {
        if (args.length < 1) {
            Text.msg(player, "<gray>Usage: /spectate <player></gray>");
            return true;
        }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            Text.msg(player, "<red>Player not found.</red>");
            return true;
        }
        Match match = plugin.getMatchManager().getMatch(target);
        if (match == null) {
            Text.msg(player, "<red>That player is not in a match.</red>");
            return true;
        }
        plugin.getQueueManager().leaveQueue(player, false);
        match.addSpectator(player);
        return true;
    }

    private boolean handleDuel(Player player, String[] args) {
        if (args.length < 2) {
            Text.msg(player, "<gray>Usage: /duel <player> <kit> OR /duel accept <player></gray>");
            return true;
        }
        if (args[0].equalsIgnoreCase("accept")) {
            Player challenger = Bukkit.getPlayer(args[1]);
            if (challenger == null) {
                Text.msg(player, "<red>Player offline.</red>");
                return true;
            }
            String kitId = plugin.getMatchManager().consumeDuelRequest(player.getUniqueId(), challenger.getUniqueId());
            if (kitId == null) {
                Text.msg(player, "<red>No pending duel request from " + challenger.getName() + ".</red>");
                return true;
            }
            PracticeKit kit = plugin.getKitManager().getKit(kitId);
            if (kit == null) return true;
            plugin.getQueueManager().leaveQueue(player, false);
            plugin.getQueueManager().leaveQueue(challenger, false);
            if (!plugin.getMatchManager().startMatch(kit, challenger, player)) {
                Text.msg(player, "<red>No free arena available for " + kit.getId() + ".</red>");
            }
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        PracticeKit kit = plugin.getKitManager().getKit(args[1]);
        if (target == null || target.equals(player) || kit == null) {
            Text.msg(player, "<red>Invalid player or kit.</red>");
            return true;
        }
        plugin.getMatchManager().addDuelRequest(player.getUniqueId(), target.getUniqueId(), kit.getId());
        Text.msg(player, "<green>Duel request sent to <yellow>" + target.getName() + "</yellow> (" + kit.getDisplayName() + ").</green>");
        Text.msg(target, "<yellow>" + player.getName() + "</yellow> <gray>challenged you to</gray> " + kit.getDisplayName()
                + " <gray>- type <green>/duel accept " + player.getName() + "</green></gray>");
        return true;
    }
}
