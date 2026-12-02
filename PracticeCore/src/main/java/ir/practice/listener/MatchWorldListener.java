package ir.practice.listener;

import ir.practice.PracticePlugin;
import ir.practice.kit.KitRule;
import ir.practice.match.Match;
import ir.practice.match.MatchState;
import ir.practice.match.MatchTeam;
import ir.practice.player.PracticeProfile;
import ir.practice.util.Text;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public final class MatchWorldListener implements Listener {
    private final PracticePlugin plugin;

    public MatchWorldListener(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(player);
        if (match == null) return;

        if (match.getState() != MatchState.RUNNING || !match.getKit().hasRule(KitRule.BUILD)) {
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlockPlaced();
        if (!match.getArena().contains(block.getLocation()) || block.getY() > match.getArena().getMaxBuildY()) {
            event.setCancelled(true);
            Text.actionBar(player, "<red>Build limit reached!</red>");
            return;
        }

        // Auto-primed TNT for FireballFight / EmeraldRush
        if (block.getType() == Material.TNT && match.getKit().hasRule(KitRule.TNT_AUTO_IGNITE)) {
            event.setCancelled(true);
            consumeOneFromHand(player, Material.TNT);
            Location center = block.getLocation().add(0.5, 0.0, 0.5);
            TNTPrimed tnt = center.getWorld().spawn(center, TNTPrimed.class);
            tnt.setSource(player);
            tnt.setFuseTicks(plugin.getConfig().getInt("combat.tnt.fuse-ticks", 45));
            tnt.setYield((float) plugin.getConfig().getDouble("combat.tnt.yield", 3.2));
            return;
        }

        match.getResetTracker().markPlayerPlaced(block);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(player);
        if (match == null) return;

        if (match.getState() != MatchState.RUNNING) {
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlock();
        MatchTeam playerTeam = match.getTeam(player.getUniqueId());

        // Bed breaking logic
        if (Tag.BEDS.isTagged(block.getType()) && match.getKit().hasRule(KitRule.HAS_BED)) {
            MatchTeam bedTeam = identifyBedTeam(match, block.getLocation());
            if (bedTeam == null || bedTeam == playerTeam) {
                event.setCancelled(true);
                Text.actionBar(player, "<red>You cannot break your own bed!</red>");
                return;
            }
            event.setDropItems(false);
            match.getResetTracker().recordOriginal(block);
            if (block.getBlockData() instanceof Bed bedData) {
                BlockFace face = bedData.getPart() == Bed.Part.HEAD
                        ? bedData.getFacing().getOppositeFace()
                        : bedData.getFacing();
                Block otherHalf = block.getRelative(face);
                if (Tag.BEDS.isTagged(otherHalf.getType())) {
                    match.getResetTracker().recordOriginal(otherHalf);
                }
            }
            match.handleBedBreak(player, bedTeam);
            return;
        }

        if (!match.getResetTracker().isBreakable(block)) {
            event.setCancelled(true);
            Text.actionBar(player, "<red>You can only break player blocks and bed defenses.</red>");
            return;
        }

        event.setDropItems(false);
        match.getResetTracker().recordOriginal(block);
    }

    private MatchTeam identifyBedTeam(Match match, Location loc) {
        Location redBed = match.getArena().getBedRed();
        Location blueBed = match.getArena().getBedBlue();
        if (redBed != null && redBed.getWorld().equals(loc.getWorld()) && redBed.distanceSquared(loc) <= 9.0) {
            return MatchTeam.RED;
        }
        if (blueBed != null && blueBed.getWorld().equals(loc.getWorld()) && blueBed.distanceSquared(loc) <= 9.0) {
            return MatchTeam.BLUE;
        }
        return null;
    }

    @EventHandler
    public void onFireballLaunch(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.FIRE_CHARGE) return;

        Player player = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(player);
        if (match == null || match.getState() != MatchState.RUNNING || !match.getKit().hasRule(KitRule.FIREBALL_JUMP)) {
            return;
        }

        event.setCancelled(true);
        PracticeProfile profile = plugin.getProfileManager().get(player.getUniqueId());
        long now = System.currentTimeMillis();
        long cd = plugin.getConfig().getLong("combat.fireball.cooldown-ms", 650L);
        if (profile != null && now - profile.getLastFireballUse() < cd) {
            return;
        }
        if (profile != null) profile.setLastFireballUse(now);

        consumeOneFromHand(player, Material.FIRE_CHARGE);
        Vector dir = player.getEyeLocation().getDirection().normalize();
        double speed = plugin.getConfig().getDouble("combat.fireball.speed", 1.35);

        Fireball fireball = player.launchProjectile(Fireball.class);
        fireball.setIsIncendiary(false);
        fireball.setYield((float) plugin.getConfig().getDouble("combat.fireball.yield", 2.2));
        fireball.setDirection(dir);
        fireball.setVelocity(dir.multiply(speed));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Player player = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(player);
        if (match == null) return;

        if (match.getState() != MatchState.RUNNING || !match.getKit().hasRule(KitRule.LIQUIDS)) {
            event.setCancelled(true);
            return;
        }

        Block target = event.getBlockClicked().getRelative(event.getBlockFace());
        if (!match.getArena().contains(target.getLocation()) || target.getY() > match.getArena().getMaxBuildY()) {
            event.setCancelled(true);
            return;
        }
        match.getResetTracker().recordOriginal(target);
    }

    /**
     * Tracks UHC water/lava flow and cobblestone/obsidian formation for 100% clean arena reset.
     */
    @EventHandler(ignoreCancelled = true)
    public void onLiquidFlow(BlockFromToEvent event) {
        Match match = plugin.getMatchManager().getMatchAt(event.getToBlock().getLocation());
        if (match == null) return;
        match.getResetTracker().recordOriginal(event.getToBlock());
    }

    @EventHandler
    public void onMatchMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Match match = plugin.getMatchManager().getMatch(player);
        if (match == null || match.isRespawning(player.getUniqueId())) return;

        // Freeze horizontal movement during STARTING countdown
        if (match.getState() == MatchState.STARTING) {
            if (event.getFrom().getX() != event.getTo().getX() || event.getFrom().getZ() != event.getTo().getZ()) {
                Location lock = event.getFrom().clone();
                lock.setYaw(event.getTo().getYaw());
                lock.setPitch(event.getTo().getPitch());
                event.setTo(lock);
            }
            return;
        }

        if (match.getState() != MatchState.RUNNING) return;

        // Void death detection
        if (event.getTo().getY() <= match.getArena().getVoidY()) {
            match.handleDeath(player);
            return;
        }

        // The Bridge portal goal detection
        if (match.getKit().hasRule(KitRule.PORTAL_GOAL)) {
            MatchTeam team = match.getTeam(player.getUniqueId());
            if (team == null) return;
            Location enemyGoal = team == MatchTeam.RED ? match.getArena().getGoalBlue() : match.getArena().getGoalRed();
            if (enemyGoal != null && enemyGoal.getWorld().equals(event.getTo().getWorld())
                    && enemyGoal.distanceSquared(event.getTo()) <= 6.25) {
                match.handleGoalScored(player, team);
            }
        }
    }

    private void consumeOneFromHand(Player player, Material mat) {
        ItemStack main = player.getInventory().getItemInMainHand();
        if (main.getType() == mat) {
            main.setAmount(main.getAmount() - 1);
            return;
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (off.getType() == mat) {
            off.setAmount(off.getAmount() - 1);
        }
    }
}
