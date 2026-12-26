package com.aetherspellbooks.spells;

import com.aetherspellbooks.AetherSpellbooks;
import io.redspace.ironsspellbooks.IronsSpellbooks;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;

import java.util.List;

/**
 * Custom PlayerAnimator casting animations authored for Aether Spellbooks, plus selected Iron's Spells
 * animations that are present in both player and humanoid mob animation sets.
 *
 * <p>Custom {@code aether_spellbooks:*} animations are reserved for player-only spells; spells cast by
 * {@link com.aetherspellbooks.entity.mob.ValkyrieSorceress} or {@link com.aetherspellbooks.entity.mob.SolarAcolyte}
 * exclusively use {@code irons_spellbooks:*} animation IDs so GeckoLib mob animations remain intact.
 */
public final class ASSpellAnimations {
    public static final AnimationHolder SLIDER_CHARGE_RUSH = custom("slider_charge_rush", true);
    public static final AnimationHolder AERCLOUD_STEP_HOP = custom("aercloud_step_hop", true);
    public static final AnimationHolder AETHER_WHIRLWIND_SWIRL = custom("aether_whirlwind_swirl", false);
    public static final AnimationHolder AETHER_WHIRLWIND_RELEASE = custom("aether_whirlwind_release", true);
    public static final AnimationHolder CLOUD_SENTINELS_BECKON = custom("cloud_sentinels_beckon", true);
    public static final AnimationHolder SKY_CALL_CHANNEL = custom("sky_call_channel", false);
    public static final AnimationHolder SKY_CALL_DESCEND = custom("sky_call_descend", true);
    public static final AnimationHolder AERWHALE_SONG_CHANNEL = custom("aerwhale_song_channel", false);
    public static final AnimationHolder AERWHALE_SONG_CALL = custom("aerwhale_song_call", true);
    public static final AnimationHolder FROST_BAT_STRIKE = custom("frost_bat_strike", true);
    public static final AnimationHolder STONE_HURL = custom("stone_hurl", true);
    public static final AnimationHolder MOA_CALL_CHANNEL = custom("moa_call_channel", false);
    public static final AnimationHolder CRIMSON_FLICK = custom("crimson_flick", true);

    /** Built-in Iron's Spells lunge stab (exists in both player and mob casting_animations.json). */
    public static final AnimationHolder VALKYRIE_LUNGE_STAB =
            new AnimationHolder(IronsSpellbooks.id("simple_sword_lunge_stab"), true, true);

    /** All custom PlayerAnimator animations defined in {@code aether_casting.json}. */
    public static final List<AnimationHolder> ALL_CUSTOM = List.of(
            SLIDER_CHARGE_RUSH,
            AERCLOUD_STEP_HOP,
            AETHER_WHIRLWIND_SWIRL,
            AETHER_WHIRLWIND_RELEASE,
            CLOUD_SENTINELS_BECKON,
            SKY_CALL_CHANNEL,
            SKY_CALL_DESCEND,
            AERWHALE_SONG_CHANNEL,
            AERWHALE_SONG_CALL,
            FROST_BAT_STRIKE,
            STONE_HURL,
            MOA_CALL_CHANNEL,
            CRIMSON_FLICK
    );

    private ASSpellAnimations() {
    }

    private static AnimationHolder custom(String path, boolean isInstant) {
        return new AnimationHolder(AetherSpellbooks.id(path), isInstant);
    }
}
