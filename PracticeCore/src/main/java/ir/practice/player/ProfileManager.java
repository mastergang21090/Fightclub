package ir.practice.player;

import ir.practice.PracticePlugin;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ProfileManager {
    private final PracticePlugin plugin;
    private final Map<UUID, PracticeProfile> profiles = new ConcurrentHashMap<>();

    public ProfileManager(PracticePlugin plugin) {
        this.plugin = plugin;
    }

    public PracticeProfile getOrCreate(UUID uuid) {
        return profiles.computeIfAbsent(uuid, PracticeProfile::new);
    }

    public PracticeProfile get(UUID uuid) {
        return profiles.get(uuid);
    }

    public void remove(UUID uuid) {
        profiles.remove(uuid);
    }

    public void applyCombatAttributes(Player player) {
        AttributeInstance attackSpeed = player.getAttribute(Attribute.GENERIC_ATTACK_SPEED);
        if (attackSpeed != null) {
            if (plugin.getConfig().getBoolean("combat.legacy-attack-speed", true)) {
                attackSpeed.setBaseValue(1024.0);
            } else {
                attackSpeed.setBaseValue(4.0);
            }
        }
    }

    public void resetPlayerVitals(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        double max = maxHealth != null ? maxHealth.getValue() : 20.0;
        player.setHealth(max);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        player.setExp(0f);
        player.setLevel(0);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
    }
}
