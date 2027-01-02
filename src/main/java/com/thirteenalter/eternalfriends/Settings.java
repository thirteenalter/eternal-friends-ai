package com.thirteenalter.eternalfriends;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class Settings {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue RECOVERY,DARKNESS;
    public static final ModConfigSpec.BooleanValue PULSE,COMBAT,AURA,SOUL_AUDIO;
    public static final ModConfigSpec.IntValue HOME_PROTECTION_RADIUS, WORKSITE_RADIUS;
    public static final ModConfigSpec.BooleanValue ALLOW_MINING, ALLOW_WOODCUTTING, ALLOW_FARMING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WORKSITE_DIMENSIONS;
    static {
        var b=new ModConfigSpec.Builder();
        RECOVERY=b.defineInRange("recoveryTicks",900,600,1200);
        DARKNESS=b.defineInRange("collapseDarknessTicks",100,0,200);
        PULSE=b.define("soulPulse",true); COMBAT=b.define("defendAgainstMonsters",true); AURA=b.define("milestoneAura",true); SOUL_AUDIO=b.define("soulAudio",true);
        b.push("expedition");
        HOME_PROTECTION_RADIUS = b.defineInRange("homeProtectionRadius", 16, 1, 128);
        WORKSITE_RADIUS = b.defineInRange("worksiteRadius", 16, 1, 64);
        ALLOW_MINING = b.define("allowMining", false);
        ALLOW_WOODCUTTING = b.define("allowWoodcutting", false);
        ALLOW_FARMING = b.define("allowFarming", false);
        WORKSITE_DIMENSIONS = b.defineListAllowEmpty("allowedDimensions", List.of("minecraft:overworld"),
                () -> "minecraft:overworld", value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
        b.pop();
        SPEC=b.build();
    }
}
