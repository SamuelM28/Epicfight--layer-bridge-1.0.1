# MCA Arcane Combat

Forge addon for Minecraft 1.20.1. Target environment:

- MCA Reborn 7.7.6
- Heartstead (latest Forge release for 1.20.1; optional integration)
- Iron's Spells 'n Spellbooks 3.16.5
- No Curios dependency

## Intended behavior

A normal MCA combatant does **not** need the mage profession or a Heartstead class. The addon will inspect the NPC's ordinary inventory. If it finds a usable Iron's Spells spellbook or staff, it will select spells intelligently and give spellcasting priority over the sword. The sword is a fallback only when no valid spell can currently be cast (for example, no spell, insufficient mana, cooldown, or invalid range).

The implementation is being built around a separate spell-combat controller so Heartstead's schedules, professions, troop logic and other goals are not replaced wholesale.

## Development status

Initial Forge project scaffold only. The next implementation milestone is to inspect the exact MCA 7.7.6 combatant/guard goal classes and Iron's Spells 3.16.5 casting APIs, then add the inventory scanner and spell-selection/launch controller. This scaffold is not yet a playable addon.

## Build

Requires Java 17. Run gradle build. Dependencies are resolved from Maven/Curse Maven; no mod libraries are bundled.
