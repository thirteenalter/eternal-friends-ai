package com.thirteenalter.eternalfriends;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class Settings {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue RECOVERY,DARKNESS;
    public static final ModConfigSpec.BooleanValue PULSE,COMBAT,AURA,SOUL_AUDIO;
    static {
        var b=new ModConfigSpec.Builder();
        RECOVERY=b.defineInRange("recoveryTicks",900,600,1200);
        DARKNESS=b.defineInRange("collapseDarknessTicks",100,0,200);
        PULSE=b.define("soulPulse",true); COMBAT=b.define("defendAgainstMonsters",true); AURA=b.define("milestoneAura",true); SOUL_AUDIO=b.define("soulAudio",true);
        SPEC=b.build();
    }
}
