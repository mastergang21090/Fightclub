package ir.practice.command;

import ir.practice.PracticePlugin;
import ir.practice.arena.Arena;
import ir.practice.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class PracticeAdminCommand implements CommandExecutor {
    private final PracticePlugin plugin;

    public PracticeAdminCommand(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (!player.hasPermission("practice.admin")) {
            Text.msg(player, "<red>No permission.</red>");
            return true;
        }
        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "setlobby" -> {
                plugin.getLobbyManager().setLobbySpawn(player.getLocation());
                Text.msg(player, "<green>Lobby spawn saved at your current location.</green>");
            }
            case "reload" -> {
                plugin.reloadConfig();
                plugin.getKitManager().load();
                plugin.getArenaManager().load();
                plugin.getLobbyManager().loadSpawn();
                Text.msg(player, "<green>Configuration, kits, and arenas reloaded.</green>");
            }
            case "arena" -> handleArena(player, args);
            default -> sendHelp(player);
        }
        return true;
    }

    private void handleArena(Player player, String[] args) {
        if (args.length < 2) {
            sendHelp(player);
            return;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("list")) {
            Text.msg(player, "<yellow>Arenas:</yellow>");
            for (Arena a : plugin.getArenaManager().getAllArenas()) {
                Text.msg(player, " <gray>- <white>" + a.getName() + "</white> | ready=" + a.isReady() + " | kits=" + a.getKits() + "</gray>");
            }
            return;
        }
        if (args.length < 3) {
            sendHelp(player);
            return;
        }

        String name = args[2];
        if (sub.equals("create")) {
            plugin.getArenaManager().createArena(name);
            plugin.getArenaManager().save();
            Text.msg(player, "<green>Created arena <white>" + name + "</white>.</green>");
            return;
        }

        Arena arena = plugin.getArenaManager().getArena(name);
        if (arena == null) {
            Text.msg(player, "<red>Arena not found: " + name + "</red>");
            return;
        }

        switch (sub) {
            case "pos1" -> { arena.setPos1(player.getLocation()); Text.msg(player, "<green>Set pos1.</green>"); }
            case "pos2" -> { arena.setPos2(player.getLocation()); Text.msg(player, "<green>Set pos2.</green>"); }
            case "spawnred" -> { arena.setSpawnRed(player.getLocation()); Text.msg(player, "<green>Set Red spawn.</green>"); }
            case "spawnblue" -> { arena.setSpawnBlue(player.getLocation()); Text.msg(player, "<green>Set Blue spawn.</green>"); }
            case "bedred" -> { arena.setBedRed(player.getLocation()); Text.msg(player, "<green>Set Red bed.</green>"); }
            case "bedblue" -> { arena.setBedBlue(player.getLocation()); Text.msg(player, "<green>Set Blue bed.</green>"); }
            case "goalred" -> { arena.setGoalRed(player.getLocation()); Text.msg(player, "<green>Set Red goal.</green>"); }
            case "goalblue" -> { arena.setGoalBlue(player.getLocation()); Text.msg(player, "<green>Set Blue goal.</green>"); }
            case "center" -> { arena.setCenter(player.getLocation()); Text.msg(player, "<green>Set center / emerald generator.</green>"); }
            case "maxy" -> {
                if (args.length >= 4) {
                    try {
                        arena.setMaxBuildY(Integer.parseInt(args[3]));
                        Text.msg(player, "<green>Set maxBuildY = " + arena.getMaxBuildY() + "</green>");
                    } catch (NumberFormatException e) {
                        Text.msg(player, "<red>Invalid number: " + args[3] + "</red>");
                    }
                }
            }
            case "voidy" -> {
                if (args.length >= 4) {
                    try {
                        arena.setVoidY(Integer.parseInt(args[3]));
                        Text.msg(player, "<green>Set voidY = " + arena.getVoidY() + "</green>");
                    } catch (NumberFormatException e) {
                        Text.msg(player, "<red>Invalid number: " + args[3] + "</red>");
                    }
                }
            }
            case "addkit" -> {
                if (args.length >= 4) {
                    arena.getKits().add(args[3].toLowerCase(Locale.ROOT));
                    Text.msg(player, "<green>Added kit <yellow>" + args[3] + "</yellow> to " + arena.getName() + "</green>");
                }
            }
            default -> {
                sendHelp(player);
                return;
            }
        }
        plugin.getArenaManager().save();
    }

    private void sendHelp(Player p) {
        Text.msg(p, "<gold>PracticeCore Admin Commands:</gold>");
        Text.msg(p, "<gray>/practice setlobby</gray>");
        Text.msg(p, "<gray>/practice arena create <name></gray>");
        Text.msg(p, "<gray>/practice arena <pos1|pos2|spawnred|spawnblue|bedred|bedblue|goalred|goalblue|center> <name></gray>");
        Text.msg(p, "<gray>/practice arena <maxy|voidy> <name> <number></gray>");
        Text.msg(p, "<gray>/practice arena addkit <name> <kitId></gray>");
        Text.msg(p, "<gray>/practice arena list</gray>");
    }
}
