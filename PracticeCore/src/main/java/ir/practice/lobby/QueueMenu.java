package ir.practice.lobby;

import ir.practice.PracticePlugin;
import ir.practice.kit.PracticeKit;
import ir.practice.util.ItemBuilder;
import ir.practice.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class QueueMenu {
    private final PracticePlugin plugin;
    private final NamespacedKey kitKey;

    public QueueMenu(PracticePlugin plugin) {
        this.plugin = plugin;
        this.kitKey = new NamespacedKey(plugin, "gui_kit_id");
    }

    public NamespacedKey getKitKey() {
        return kitKey;
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder();
        Inventory inv = Bukkit.createInventory(holder, 27, Text.parse("<dark_gray>Unranked Practice</dark_gray>"));
        holder.setInventory(inv);

        for (PracticeKit kit : plugin.getKitManager().getAllKits()) {
            int inQueue = plugin.getQueueManager().getQueueSize(kit.getId());
            int inFight = plugin.getMatchManager().getPlayingCount(kit.getId());
            int slot = Math.max(0, Math.min(26, kit.getGuiSlot()));
            inv.setItem(slot, new ItemBuilder(kit.getIcon())
                    .name(kit.getDisplayName())
                    .lore(
                            "<gray>In Queue: <yellow>" + inQueue + "</yellow>",
                            "<gray>Playing: <green>" + inFight + "</green>",
                            "",
                            "<gold>Click to join queue</gold>"
                    )
                    .unbreakable()
                    .tag(kitKey, kit.getId())
                    .build());
        }
        player.openInventory(inv);
    }

    public static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;

        void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
