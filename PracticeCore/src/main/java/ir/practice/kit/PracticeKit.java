package ir.practice.kit;

import ir.practice.match.MatchTeam;
import ir.practice.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class PracticeKit {
    private final String id;
    private final String displayName;
    private final Material icon;
    private final int guiSlot;
    private final int respawnSeconds;
    private final int goalsToWin;
    private final Set<KitRule> rules;
    private final Map<Integer, ItemStack> items;
    private final Material helmet;
    private final Material chestplate;
    private final Material leggings;
    private final Material boots;

    public PracticeKit(
            String id,
            String displayName,
            Material icon,
            int guiSlot,
            int respawnSeconds,
            int goalsToWin,
            Set<KitRule> rules,
            Map<Integer, ItemStack> items,
            Material helmet,
            Material chestplate,
            Material leggings,
            Material boots
    ) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.guiSlot = guiSlot;
        this.respawnSeconds = respawnSeconds;
        this.goalsToWin = goalsToWin;
        this.rules = rules.isEmpty() ? EnumSet.noneOf(KitRule.class) : EnumSet.copyOf(rules);
        this.items = items;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public Material getIcon() { return icon; }
    public int getGuiSlot() { return guiSlot; }
    public int getRespawnSeconds() { return respawnSeconds; }
    public int getGoalsToWin() { return goalsToWin; }
    public boolean hasRule(KitRule rule) { return rules.contains(rule); }

    public void applyTo(Player player, MatchTeam team, NamespacedKey goldenHeadKey) {
        PlayerInventory inv = player.getInventory();
        inv.clear();
        inv.setArmorContents(null);

        Color teamColor = team == MatchTeam.RED ? Color.RED : Color.BLUE;
        Material teamWool = team == MatchTeam.RED ? Material.RED_WOOL : Material.BLUE_WOOL;
        Material teamClay = team == MatchTeam.RED ? Material.RED_TERRACOTTA : Material.BLUE_TERRACOTTA;

        for (Map.Entry<Integer, ItemStack> entry : items.entrySet()) {
            ItemStack item = entry.getValue().clone();
            if (item.getType() == Material.WHITE_WOOL) {
                item.setType(teamWool);
            } else if (item.getType() == Material.WHITE_TERRACOTTA) {
                item.setType(teamClay);
            }
            inv.setItem(entry.getKey(), item);
        }

        if (hasRule(KitRule.GOLDEN_HEADS)) {
            ItemStack ghead = new ItemBuilder(Material.GOLDEN_APPLE, 3)
                    .name("<gold>Golden Head</gold>")
                    .lore("<gray>Instant absorption & regeneration</gray>")
                    .tag(goldenHeadKey, "1")
                    .build();
            inv.addItem(ghead);
        }

        inv.setHelmet(buildArmor(helmet, teamColor));
        inv.setChestplate(buildArmor(chestplate, teamColor));
        inv.setLeggings(buildArmor(leggings, teamColor));
        inv.setBoots(buildArmor(boots, teamColor));
        player.updateInventory();
    }

    private ItemStack buildArmor(Material mat, Color color) {
        if (mat == null || mat == Material.AIR) return null;
        ItemBuilder builder = new ItemBuilder(mat).unbreakable();
        if (mat.name().startsWith("LEATHER_")) {
            builder.leatherColor(color);
        }
        return builder.build();
    }
}
