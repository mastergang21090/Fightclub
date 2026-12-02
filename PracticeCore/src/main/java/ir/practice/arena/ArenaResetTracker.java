package ir.practice.arena;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Zero-dependency, lag-free arena reset engine.
 * Records original BlockData for every modified block (player placement, bed defense breaks,
 * TNT/Fireball explosions, and UHC water/lava flow) and restores them without physics cascades.
 *
 * Note: If you later migrate to AdvancedSlimePaper (.slime RAM world cloning),
 * you can bypass block restoration and simply unload the cloned world with save=false.
 */
public final class ArenaResetTracker {
    private final Arena arena;
    private final Map<BlockPos, BlockData> originalBlocks = new HashMap<>();
    private final Set<BlockPos> breakableBlocks = new HashSet<>();

    public ArenaResetTracker(Arena arena) {
        this.arena = arena;
    }

    public void scanInitialBedDefenses(int radius) {
        scanAroundBed(arena.getBedRed(), radius);
        scanAroundBed(arena.getBedBlue(), radius);
    }

    private void scanAroundBed(Location bedLoc, int radius) {
        if (bedLoc == null || bedLoc.getWorld() == null) return;
        World world = bedLoc.getWorld();
        int bx = bedLoc.getBlockX();
        int by = bedLoc.getBlockY();
        int bz = bedLoc.getBlockZ();

        for (int x = -radius; x <= radius; x++) {
            for (int y = 0; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    Block block = world.getBlockAt(bx + x, by + y, bz + z);
                    Material type = block.getType();
                    if (Tag.WOOL.isTagged(type) || Tag.PLANKS.isTagged(type) || type == Material.END_STONE) {
                        BlockPos pos = BlockPos.of(block);
                        breakableBlocks.add(pos);
                        originalBlocks.putIfAbsent(pos, block.getBlockData().clone());
                    }
                }
            }
        }
    }

    public void recordOriginal(Block block) {
        originalBlocks.putIfAbsent(BlockPos.of(block), block.getBlockData().clone());
    }

    public void markPlayerPlaced(Block block) {
        BlockPos pos = BlockPos.of(block);
        originalBlocks.putIfAbsent(pos, Material.AIR.createBlockData());
        breakableBlocks.add(pos);
    }

    public boolean isBreakable(Block block) {
        return breakableBlocks.contains(BlockPos.of(block));
    }

    public void restore() {
        World world = arena.getWorld();
        if (world == null) return;

        // First pass: remove liquids/placed blocks without triggering physics
        for (Map.Entry<BlockPos, BlockData> entry : originalBlocks.entrySet()) {
            BlockPos pos = entry.getKey();
            Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
            block.setBlockData(entry.getValue(), false);
        }

        // Clean up dropped items, projectiles, and lingering TNT inside the arena
        for (Entity entity : world.getEntities()) {
            if ((entity instanceof Item || entity instanceof Projectile || entity instanceof TNTPrimed)
                    && arena.contains(entity.getLocation())) {
                entity.remove();
            }
        }

        originalBlocks.clear();
        breakableBlocks.clear();
    }
}
