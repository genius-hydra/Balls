package com.pixellith;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static com.pixellith.Constants.*;

/**
 * Achievement tracking manager.
 * 1:1 port of src/achievements.js.
 */
public final class AchievementManager {
    public final Set<String> unlocked = new HashSet<>();
    private final Consumer<AchievementDef> onUnlock;
    private double checkTimer = 0;

    public AchievementManager(Consumer<AchievementDef> onUnlock) {
        this.onUnlock = onUnlock;
    }

    public void check(double dt, Map<String, Double> stats) {
        checkTimer += dt;
        if (checkTimer < 0.75) return;
        checkTimer = 0;

        for (AchievementDef ach : ACHIEVEMENTS) {
            if (unlocked.contains(ach.id)) continue;
            double val = stats.getOrDefault(ach.stat, 0.0);
            if (val >= ach.target) {
                unlocked.add(ach.id);
                if (onUnlock != null) onUnlock.accept(ach);
            }
        }
    }

    public List<String> serialize() {
        return new ArrayList<>(unlocked);
    }

    public void deserialize(List<String> arr) {
        unlocked.clear();
        if (arr != null) unlocked.addAll(arr);
    }
}
