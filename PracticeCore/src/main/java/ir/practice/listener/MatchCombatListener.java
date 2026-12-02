package ir.practice.listener;

import ir.practice.PracticePlugin;
import ir.practice.kit.KitRule;
import ir.practice.match.Match;
import ir.practice.match.MatchState;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Iterator;

public final class MatchCombatListener implements Listener {
    private final PracticePlugin plugin;

    public MatchCombatListener(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * MMC-style Explosion Filter:
     * - Never breaks beds (Tag.BEDS)
     * - Never breaks arena terrain (checks resetTracker.isBreakable)
     * - Fireball breaks Wool & Planks; TNT breaks Wool, Planks & End Stone
     * - Yield = 0 so no item clutter drops
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof TNTPrimed) && !(entity instanceof Fireball)) {
            return;
        }

        Match match = plugin.getMatchManager().getMatchAt(event.getLocation());
        if (match == null) {
            event.blockList().clear();
            return;
        }

        boolean isFireball = entity instanceof Fireball;
        Iterator<Block> it = event.blockList().iterator();
        while (it.hasNext()) {
            Block block = it.next();
            Material type = block.getType();

            if (Tag.BEDS.isTagged(type)) {
                it.remove();
                continue;
            }
            if (!match.getResetTracker().isBreakable(block)) {
                it.remove();
                continue;
            }

            boolean allowed = isFireball
                    ? (Tag.WOOL.isTagged(type) || Tag.PLANKS.isTagged(type))
                    : (Tag.WOOL.isTagged(type) || Tag.PLANKS.isTagged(type) || type == Material.END_STONE);

            if (!allowed) {
                it.remove();
            } else {
                match.getResetTracker().recordOriginal(block);
            }
        }
        event.setYield(0f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Match match = plugin.getMatchManager().getMatch(victim);
        if (match == null) return;

        if (match.getState() != MatchState.RUNNING || match.isRespawning(victim.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        // Custom Fireball & TNT Jump physics + controlled damage
        if (event.getDamager() instanceof Fireball fireball) {
            boolean self = fireball.getShooter() instanceof Player shooter && shooter.getUniqueId().equals(victim.getUniqueId());
            double dmg = plugin.getConfig().getDouble(self ? "combat.fireball.self-damage" : "combat.fireball.enemy-damage", self ? 2.0 : 3.5);
            event.setDamage(dmg);
            applyExplosionBoost(victim, fireball.getLocation(),
                    plugin.getConfig().getDouble("combat.fireball.jump-horizontal", 1.35),
                    plugin.getConfig().getDouble("combat.fireball.jump-vertical", 0.92));
        } else if (event.getDamager() instanceof TNTPrimed tnt) {
            boolean self = tnt.getSource() instanceof Player shooter && shooter.getUniqueId().equals(victim.getUniqueId());
            double dmg = plugin.getConfig().getDouble(self ? "combat.tnt.self-damage" : "combat.tnt.enemy-damage", self ? 3.0 : 5.0);
            event.setDamage(dmg);
            applyExplosionBoost(victim, tnt.getLocation(),
                    plugin.getConfig().getDouble("combat.tnt.jump-horizontal", 1.55),
                    plugin.getConfig().getDouble("combat.tnt.jump-vertical", 1.05));
        }
    }

    private void applyExplosionBoost(Player player, org.bukkit.Location origin, double horiz, double vert) {
        Vector dir = player.getLocation().toVector().subtract(origin.toVector());
        dir.setY(0);
        if (dir.lengthSquared() < 0.001) {
            dir = player.getLocation().getDirection().setY(0);
        }
        dir.normalize().multiply(horiz);
        dir.setY(vert);
        player.setVelocity(dir);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Match match = plugin.getMatchManager().getMatch(victim);
        if (match == null) return;

        if (match.getState() != MatchState.RUNNING || match.isRespawning(victim.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && match.getKit().hasRule(KitRule.NO_FALL_DAMAGE)) {
            event.setCancelled(true);
            return;
        }

        // Intercept lethal damage so there is no vanilla death screen
        if (victim.getHealth() - event.getFinalDamage() <= 0.0) {
            event.setCancelled(true);
            match.handleDeath(victim);
        }
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        if (item.getItemMeta().getPersistentDataContainer().has(plugin.getGoldenHeadKey(), PersistentDataType.STRING)) {
            Player player = event.getPlayer();
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 2));
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120, 0));
        }
    }
}
