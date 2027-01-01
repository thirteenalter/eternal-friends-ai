package com.thirteenalter.eternalfriends.core;

/** Pure Java domain model. No client or Minecraft dependency. */
public final class Progression {
    public static final int MAX_LEVEL = 200;
    private int level, xp;
    public Progression(int level, int xp) {
        this.level = Math.clamp(level, 1, MAX_LEVEL);
        this.xp = this.level == MAX_LEVEL ? 0 : Math.clamp(xp, 0, required(this.level)-1);
    }
    public int level() { return level; }
    public int xp() { return xp; }
    public static int required(int l) { return l >= MAX_LEVEL ? 0 : 100 + 25 * (Math.clamp(l,1,MAX_LEVEL)-1); }
    public int award(int amount) {
        if (amount <= 0 || level == MAX_LEVEL) return 0;
        int before = level;
        long total = (long) xp + amount;
        while (level < MAX_LEVEL && total >= required(level)) total -= required(level++);
        xp = level == MAX_LEVEL ? 0 : (int)total;
        return level-before;
    }
    public static double health(int l) { return 40+2*(Math.clamp(l,1,200)-1); }
    public static double mana(int l) { return 100+5*(Math.clamp(l,1,200)-1); }
    public static double attack(int l) { return 6+.5*(Math.clamp(l,1,200)-1); }
    public static double defense(int l) { return attack(l); }
    public static double efficiency(int l) { return 100+.75*(Math.clamp(l,1,200)-1); }
    public static double reduction(int l) { double d=defense(l); return Math.min(.65,d/(d+100)); }
    public static int milestones(int l) { return Math.clamp(l,1,200)/10; }
    public static int rank(int l) { return l>=200?5:l>=150?4:l>=100?3:l>=50?2:l>=20?1:0; }
}
