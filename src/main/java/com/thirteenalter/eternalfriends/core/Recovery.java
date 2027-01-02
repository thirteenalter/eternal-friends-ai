package com.thirteenalter.eternalfriends.core;

public final class Recovery {
    public static final int MAX_DURATION_TICKS = 72_000;
    private int remaining, duration;
    private long cycle;
    public Recovery(int remaining, int duration, long cycle) {
        this.duration=Math.clamp(duration,1,MAX_DURATION_TICKS);
        this.remaining=Math.clamp(remaining,0,this.duration);
        this.cycle=Math.max(0,cycle);
    }
    public boolean downed() {return remaining>0;}
    public int remaining(){return remaining;}
    public int duration(){return duration;}
    public long cycle(){return cycle;}
    public boolean collapse(int ticks) {
        if(downed()) return false;
        duration=Math.clamp(ticks,1,MAX_DURATION_TICKS); remaining=duration;
        if(cycle<Long.MAX_VALUE) cycle++;
        return true;
    }
    public boolean tick(boolean active) { if(!active || remaining==0)return false; return --remaining==0; }
    public float fraction(){return 1f-(float)remaining/duration;}
    public static float pulse(float lost,float max){return max<=0||!Float.isFinite(lost)||!Float.isFinite(max)?0:Math.clamp(lost/max*2,0,1);}
    public static int distress(float fraction){return !Float.isFinite(fraction)?0:fraction<.1f?3:fraction<.25f?2:fraction<.5f?1:0;}
}
