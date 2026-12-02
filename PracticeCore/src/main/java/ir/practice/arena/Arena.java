package ir.practice.arena;

import ir.practice.util.LocationUtil;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashSet;
import java.util.Set;

public final class Arena {
    private final String name;
    private Location pos1;
    private Location pos2;
    private Location spawnRed;
    private Location spawnBlue;
    private Location bedRed;
    private Location bedBlue;
    private Location goalRed;
    private Location goalBlue;
    private Location center;
    private int maxBuildY = 120;
    private int voidY = 60;
    private final Set<String> kits = new HashSet<>();
    private boolean inUse = false;

    public Arena(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public Location getPos1() { return pos1; }
    public void setPos1(Location pos1) { this.pos1 = pos1; }
    public Location getPos2() { return pos2; }
    public void setPos2(Location pos2) { this.pos2 = pos2; }
    public Location getSpawnRed() { return spawnRed; }
    public void setSpawnRed(Location spawnRed) { this.spawnRed = spawnRed; }
    public Location getSpawnBlue() { return spawnBlue; }
    public void setSpawnBlue(Location spawnBlue) { this.spawnBlue = spawnBlue; }
    public Location getBedRed() { return bedRed; }
    public void setBedRed(Location bedRed) { this.bedRed = bedRed; }
    public Location getBedBlue() { return bedBlue; }
    public void setBedBlue(Location bedBlue) { this.bedBlue = bedBlue; }
    public Location getGoalRed() { return goalRed; }
    public void setGoalRed(Location goalRed) { this.goalRed = goalRed; }
    public Location getGoalBlue() { return goalBlue; }
    public void setGoalBlue(Location goalBlue) { this.goalBlue = goalBlue; }
    public Location getCenter() { return center; }
    public void setCenter(Location center) { this.center = center; }
    public int getMaxBuildY() { return maxBuildY; }
    public void setMaxBuildY(int maxBuildY) { this.maxBuildY = maxBuildY; }
    public int getVoidY() { return voidY; }
    public void setVoidY(int voidY) { this.voidY = voidY; }
    public Set<String> getKits() { return kits; }
    public boolean isInUse() { return inUse; }
    public void setInUse(boolean inUse) { this.inUse = inUse; }

    public World getWorld() {
        if (spawnRed != null) return spawnRed.getWorld();
        if (pos1 != null) return pos1.getWorld();
        return null;
    }

    public boolean isReady() {
        return pos1 != null && pos2 != null && spawnRed != null && spawnBlue != null && !kits.isEmpty();
    }

    public boolean contains(Location loc) {
        return LocationUtil.isInside(loc, pos1, pos2);
    }

    public Location getSpectatorSpawn() {
        if (center != null) return center.clone().add(0, 6, 0);
        if (spawnRed != null && spawnBlue != null) {
            return new Location(
                    spawnRed.getWorld(),
                    (spawnRed.getX() + spawnBlue.getX()) / 2.0,
                    Math.max(spawnRed.getY(), spawnBlue.getY()) + 6.0,
                    (spawnRed.getZ() + spawnBlue.getZ()) / 2.0
            );
        }
        return spawnRed;
    }
}
