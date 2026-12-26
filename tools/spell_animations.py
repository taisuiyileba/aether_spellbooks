"""Generates original PlayerAnimator (Bedrock 1.8.0) spell-casting animations for Aether Spellbooks.

Usage:
    python tools/spell_animations.py            # write player_animations JSON
    python tools/spell_animations.py --check    # verify committed JSON matches generator output

Coordinate conventions (verified against Iron's Spells' casting_animations.json in PlayerAnimator 1.0.2 & 2.0.1):
    rotation [X, Y, Z] in degrees:
      - right_arm / left_arm: X < 0 raises forward/up (-90 = forward, -180 = overhead), X > 0 swings back.
      - right_arm: Z > 0 lifts outward right (+90 = side), Z < 0 pulls across chest.
      - left_arm:  Z < 0 lifts outward left (-90 = side), Z > 0 pulls across chest.
      - torso:     X > 0 leans forward, X < 0 leans back; Y < 0 turns left (right shoulder forward), Y > 0 turns right.
      - head:      X > 0 nods down, X < 0 tilts skyward.
    position [X, Y, Z] in model pixels (1/16 block):
      - +Y up, -Y down; -Z forward, +Z back; -X player's right, +X player's left.
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any


def kf(vec: list[float], easing: str | None = None) -> dict[str, Any]:
    out: dict[str, Any] = {"vector": vec}
    if easing:
        out["easing"] = easing
    return out


def track(points: list[tuple[float, list[float], str | None]]) -> dict[str, Any]:
    return {f"{t:.4f}".rstrip("0").rstrip(".") if t != 0 else "0.0": kf(v, e) for t, v, e in points}


def bone(
    rot: list[tuple[float, list[float], str | None]] | None = None,
    pos: list[tuple[float, list[float], str | None]] | None = None,
) -> dict[str, Any]:
    out: dict[str, Any] = {}
    if rot is not None:
        out["rotation"] = track(rot)
    if pos is not None:
        out["position"] = track(pos)
    return out


def build_animations() -> dict[str, Any]:
    animations: dict[str, Any] = {}

    # 1. Slider Charge: braced monolith bull-rush (arms crossed forward like a stone shield, athletic forward lean)
    animations["slider_charge_rush"] = {
        "animation_length": 0.65,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [8, 0, 0], "easeOutQuad"),
                    (0.10, [22, -8, 0], "easeOutCubic"),
                    (0.46, [20, -6, 0], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], "easeOutQuad"),
                    (0.10, [0, -0.4, -0.6], "easeOutCubic"),
                    (0.46, [0, -0.3, -0.5], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [0, 0, 0], "easeOutQuad"),
                    (0.10, [10, 4, 0], "easeOutCubic"),
                    (0.46, [8, 3, 0], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], "easeOutQuad"),
                    (0.10, [0, -0.4, -0.6], "easeOutCubic"),
                    (0.46, [0, -0.3, -0.5], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-35, -10, -10], "easeOutQuad"),
                    (0.10, [-82, -32, -26], "easeOutCubic"),
                    (0.28, [-86, -34, -28], "easeInOutSine"),
                    (0.46, [-80, -30, -24], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, -1], "easeOutQuad"),
                    (0.10, [1.5, -0.6, -3.5], "easeOutCubic"),
                    (0.46, [1.2, -0.5, -3.0], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-30, 10, 10], "easeOutQuad"),
                    (0.10, [-74, 30, 28], "easeOutCubic"),
                    (0.28, [-78, 32, 30], "easeInOutSine"),
                    (0.46, [-72, 28, 26], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, -1], "easeOutQuad"),
                    (0.10, [-1.5, -0.8, -2.8], "easeOutCubic"),
                    (0.46, [-1.2, -0.6, -2.4], "easeInOutSine"),
                    (0.65, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 2. Aercloud Step Hop: both palms push cleanly downward/outward with a buoyant updraft lift
    animations["aercloud_step_hop"] = {
        "animation_length": 0.42,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [6, 0, 0], "easeOutQuad"),
                    (0.16, [-10, 0, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, -0.5, 0], None),
                    (0.16, [0, 1.8, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "head": bone(
                pos=[
                    (0.0, [0, -0.5, 0], None),
                    (0.16, [0, 1.8, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-70, 0, 26], "easeOutQuad"),
                    (0.16, [-18, 8, 66], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-0.5, 0.5, -1.5], None),
                    (0.16, [-1.5, -0.8, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-70, 0, -26], "easeOutQuad"),
                    (0.16, [-18, -8, -66], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0.5, 0.5, -1.5], None),
                    (0.16, [1.5, -0.8, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 8. Aether Whirlwind Swirl (looping): weaving a spiral wind vortex with orbiting arms
    animations["aether_whirlwind_swirl"] = {
        "loop": True,
        "animation_length": 0.80,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, -12, -4], "easeInOutSine"),
                    (0.20, [-4, 0, 0], "easeInOutSine"),
                    (0.40, [0, 12, 4], "easeInOutSine"),
                    (0.60, [4, 0, 0], "easeInOutSine"),
                    (0.80, [0, -12, -4], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-128, -28, 18], "easeInOutSine"),
                    (0.20, [-152, 0, 44], "easeInOutSine"),
                    (0.40, [-118, 28, 30], "easeInOutSine"),
                    (0.60, [-98, 0, 10], "easeInOutSine"),
                    (0.80, [-128, -28, 18], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [1.0, 0.5, -3.0], "easeInOutSine"),
                    (0.20, [-1.0, 2.0, -2.5], "easeInOutSine"),
                    (0.40, [-1.5, 0.5, -2.0], "easeInOutSine"),
                    (0.60, [0.5, -0.5, -3.2], "easeInOutSine"),
                    (0.80, [1.0, 0.5, -3.0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-78, 22, -26], "easeInOutSine"),
                    (0.20, [-96, 8, -12], "easeInOutSine"),
                    (0.40, [-84, -18, -36], "easeInOutSine"),
                    (0.60, [-68, 4, -44], "easeInOutSine"),
                    (0.80, [-78, 22, -26], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-0.5, -0.5, -2.0], "easeInOutSine"),
                    (0.40, [1.2, 0.5, -2.5], "easeInOutSine"),
                    (0.80, [-0.5, -0.5, -2.0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 9. Aether Whirlwind Release: spiraling forward palm-thrust unleashing the whirlwind
    animations["aether_whirlwind_release"] = {
        "animation_length": 0.42,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 18, 0], None),
                    (0.18, [8, -22, 0], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-120, 20, 32], None),
                    (0.18, [-96, -12, 16], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-1.0, 1.0, -1.0], None),
                    (0.18, [0.5, 0.5, -4.5], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-84, -12, -32], None),
                    (0.18, [28, 16, -42], "easeOutCubic"),
                    (0.42, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 10. Cloud Sentinels Beckon: symmetrical shoulder-height flare calling twin cloud minions
    animations["cloud_sentinels_beckon"] = {
        "animation_length": 0.48,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.16, [-10, 0, 0], "easeOutCubic"),
                    (0.30, [-8, 0, 0], "easeInOutSine"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.16, [-8, 0, 0], "easeOutCubic"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-40, 0, 20], "easeOutQuad"),
                    (0.16, [-88, -16, 72], "easeOutCubic"),
                    (0.30, [-94, -12, 78], "easeInOutSine"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.16, [-1.6, 1.2, -1.2], "easeOutCubic"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-40, 0, -20], "easeOutQuad"),
                    (0.16, [-88, 16, -72], "easeOutCubic"),
                    (0.30, [-94, 12, -78], "easeInOutSine"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.16, [1.6, 1.2, -1.2], "easeOutCubic"),
                    (0.48, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 11. Sky Call Channel: right arm reaches high to the heavens (Z < 0 opens arm outward above -90 deg)
    # while left arm extends forward locking onto the target
    animations["sky_call_channel"] = {
        "loop": "hold_on_last_frame",
        "animation_length": 3.0,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-10, 14, -4], "easeOutCubic"),
                    (1.5, [-12, 16, -5], "easeInOutSine"),
                    (3.0, [-10, 14, -4], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-14, -6, 0], "easeOutCubic"),
                    (3.0, [-16, -6, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-60, 0, 12], "easeOutQuad"),
                    (0.35, [-166, 8, -24], "easeOutCubic"),
                    (1.5, [-172, 8, -28], "easeInOutSine"),
                    (3.0, [-166, 8, -24], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-1.2, 2.8, -0.5], "easeOutCubic"),
                    (1.5, [-1.2, 3.4, -0.5], "easeInOutSine"),
                    (3.0, [-1.2, 2.8, -0.5], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-40, 0, -10], "easeOutQuad"),
                    (0.35, [-104, -10, 14], "easeOutCubic"),
                    (3.0, [-108, -10, 14], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [0.5, 0.5, -2.5], "easeOutCubic"),
                    (3.0, [0.5, 0.5, -2.5], "easeInOutSine"),
                ],
            ),
        },
    }

    # 12. Sky Call Descend: heavy downward sky-wrench pulling an Icestone Meteor crashing down
    animations["sky_call_descend"] = {
        "animation_length": 0.50,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [-10, 14, 0], None),
                    (0.20, [18, -16, 0], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.20, [0, -0.4, -0.5], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [-14, 0, 0], None),
                    (0.20, [10, 0, 0], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.20, [0, -0.4, -0.5], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-166, 8, -24], None),
                    (0.20, [-42, -14, 10], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-1.2, 2.8, -0.5], None),
                    (0.20, [0.4, -1.8, -3.5], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-104, -10, 14], None),
                    (0.20, [22, 12, -34], "easeOutCubic"),
                    (0.50, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 13. Aerwhale Song Channel: graceful open-armed choral conducting skyward (wide Y-shape above head)
    animations["aerwhale_song_channel"] = {
        "loop": "hold_on_last_frame",
        "animation_length": 2.5,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.50, [-8, 0, 3], "easeInOutSine"),
                    (1.25, [-10, 0, -3], "easeInOutSine"),
                    (2.5, [-8, 0, 2], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.50, [-14, 0, 0], "easeInOutSine"),
                    (2.5, [-16, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-40, 0, 24], "easeOutQuad"),
                    (0.50, [-136, 10, -36], "easeInOutSine"),
                    (1.25, [-146, 6, -46], "easeInOutSine"),
                    (2.5, [-138, 10, -38], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.50, [-1.6, 1.8, -1.2], "easeInOutSine"),
                    (1.25, [-2.0, 2.4, -1.0], "easeInOutSine"),
                    (2.5, [-1.6, 1.8, -1.2], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-40, 0, -24], "easeOutQuad"),
                    (0.50, [-136, -10, 36], "easeInOutSine"),
                    (1.25, [-146, -6, 46], "easeInOutSine"),
                    (2.5, [-138, -10, 38], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.50, [1.6, 1.8, -1.2], "easeInOutSine"),
                    (1.25, [2.0, 2.4, -1.0], "easeInOutSine"),
                    (2.5, [1.6, 1.8, -1.2], "easeInOutSine"),
                ],
            ),
        },
    }

    # 14. Aerwhale Song Call: sweeping forward conductor's flourish guiding the spectral Aerwhale
    animations["aerwhale_song_call"] = {
        "animation_length": 0.52,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [-8, 0, 0], None),
                    (0.22, [8, 0, 0], "easeOutCubic"),
                    (0.52, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-138, 10, -38], None),
                    (0.22, [-84, 18, 36], "easeOutCubic"),
                    (0.52, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-1.6, 1.8, -1.2], None),
                    (0.22, [-1.2, 0.6, -4.0], "easeOutCubic"),
                    (0.52, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-138, -10, 38], None),
                    (0.22, [-84, -18, -36], "easeOutCubic"),
                    (0.52, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [1.6, 1.8, -1.2], None),
                    (0.22, [1.2, 0.6, -4.0], "easeOutCubic"),
                    (0.52, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 15. Frost Bat Strike: crisp forehand swat batting conjured Aether ice crystals straight forward
    animations["frost_bat_strike"] = {
        "animation_length": 0.40,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 22, 0], "easeOutQuad"),
                    (0.09, [4, 28, 0], "easeInQuad"),
                    (0.22, [8, -32, 0], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-58, 22, 56], "easeOutQuad"),
                    (0.09, [-64, 34, 72], "easeInQuad"),
                    (0.22, [-78, -56, -24], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-1.6, 0, 0.8], "easeOutQuad"),
                    (0.09, [-2.4, 0, 1.4], "easeInQuad"),
                    (0.22, [2.6, 0.4, -3.6], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-28, 16, -18], None),
                    (0.22, [30, 14, -44], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 16. Stone Hurl: weighted wide sidearm discus-whip hurling spinning holystone shards
    animations["stone_hurl"] = {
        "animation_length": 0.40,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [4, 20, 0], "easeOutQuad"),
                    (0.10, [8, 28, 4], "easeInQuad"),
                    (0.22, [6, -24, -4], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-24, 18, 68], "easeOutQuad"),
                    (0.10, [-18, 28, 86], "easeInQuad"),
                    (0.22, [-86, 12, 42], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-1.8, -0.6, 1.2], "easeOutQuad"),
                    (0.10, [-2.8, -0.8, 2.2], "easeInQuad"),
                    (0.22, [-0.6, 0.4, -4.4], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [-42, 18, -28], None),
                    (0.22, [24, 14, -38], "easeOutCubic"),
                    (0.40, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    # 17. Moa Call Channel: proud sky-whistle beckon summoning the spectral Moa mount
    animations["moa_call_channel"] = {
        "loop": "hold_on_last_frame",
        "animation_length": 2.5,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-8, -14, 0], "easeOutCubic"),
                    (1.4, [-10, -16, 0], "easeInOutSine"),
                    (2.5, [-8, -14, 0], "easeInOutSine"),
                ],
            ),
            "head": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-12, 6, 0], "easeOutCubic"),
                    (2.5, [-14, 6, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-60, 0, 12], "easeOutQuad"),
                    (0.35, [-142, 10, -24], "easeOutCubic"),
                    (1.4, [-148, 8, -28], "easeInOutSine"),
                    (2.5, [-142, 10, -24], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [-1.2, 2.0, -1.8], "easeOutCubic"),
                    (2.5, [-1.2, 2.0, -1.8], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [0, 0, 0], None),
                    (0.35, [16, 0, -34], "easeOutCubic"),
                    (2.5, [18, 0, -38], "easeInOutSine"),
                ],
            ),
        },
    }

    # 18. Crimson Flick: sleek vampiric claw-snap forward for Crimson Bolt
    animations["crimson_flick"] = {
        "animation_length": 0.28,
        "bones": {
            "torso": bone(
                rot=[
                    (0.0, [4, 12, 0], "easeOutQuad"),
                    (0.13, [6, -18, 0], "easeOutCubic"),
                    (0.28, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "right_arm": bone(
                rot=[
                    (0.0, [-116, 10, 22], "easeOutQuad"),
                    (0.13, [-86, -16, 8], "easeOutCubic"),
                    (0.28, [0, 0, 0], "easeInOutSine"),
                ],
                pos=[
                    (0.0, [-0.5, 0.8, -1.2], "easeOutQuad"),
                    (0.13, [0.8, -0.2, -4.4], "easeOutCubic"),
                    (0.28, [0, 0, 0], "easeInOutSine"),
                ],
            ),
            "left_arm": bone(
                rot=[
                    (0.0, [14, 10, -22], None),
                    (0.13, [26, 12, -32], "easeOutCubic"),
                    (0.28, [0, 0, 0], "easeInOutSine"),
                ],
            ),
        },
    }

    return {
        "format_version": "1.8.0",
        "animations": animations,
    }


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="Fail if generated JSON differs from committed file.")
    parser.add_argument(
        "--out",
        type=Path,
        default=Path("src/main/resources/assets/aether_spellbooks/player_animations/aether_casting.json"),
        help="Output JSON path relative to repo root.",
    )
    args = parser.parse_args()

    payload = json.dumps(build_animations(), indent=2) + "\n"
    out_path: Path = args.out
    if args.check:
        if not out_path.exists():
            print(f"MISSING: {out_path}", file=sys.stderr)
            return 1
        actual = out_path.read_text(encoding="utf-8").replace("\r\n", "\n")
        if actual != payload:
            print(f"OUT OF DATE: {out_path} (run python tools/spell_animations.py)", file=sys.stderr)
            return 1
        print(f"OK: {out_path} ({len(build_animations()['animations'])} animations)")
        return 0

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(payload, encoding="utf-8", newline="\n")
    print(f"Wrote {out_path} ({len(build_animations()['animations'])} animations)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
