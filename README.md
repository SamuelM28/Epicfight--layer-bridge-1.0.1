# MCA Arcane Combat

Forge addon targeting Minecraft 1.20.1.

## Target environment
- Forge 47.4.23
- MCA Reborn 7.7.6+
- Heartstead (latest Forge 1.20.1 release; optional)
- Iron's Spells 'n Spellbooks 1.20.1-3.16.3
- No Curios dependency in this addon

## Implemented in this branch
- MCA resident inventory adapter using the resident's normal getInventory() container.
- Direct access to the native MCA 27-slot inventory from the resident interaction menu, without copying or replacing its inventory data.
- Armor equipping for any MCA resident: right-click while holding a helmet, chestplate, leggings, or boots. The resident equips it in the real Mob equipment slot; replaced armor is returned to the player's inventory (or dropped if full).
- Reads real Iron's ISpellContainer data from spellbooks and imbued items; extracts the actual registered spell and stored level from each slot.
- Detects Iron's staff/casting implement classes independently from the spellbook.
- Persistent per-resident Iron's MagicData, mana regeneration, and cooldown ticking.
- MCA resident target resolution from getMCABrain().getMemory(ATTACK_TARGET), with vanilla target fallback.
- Mixin bridge implementing Iron's IMagicEntity on MCA residents, so Iron's mob spell code resolves the same persistent MagicData capability.
- Final Mob.doHurtTarget guard that cancels MCA melee hits while an enabled offensive spell remains in an inventory book, even if an MCA/Heartstead Brain task attempts a sword swing.
- Spell-first AI goal: if the resident has at least one enabled offensive spell in an inventory book, it takes priority over melee. During cooldown or mana regeneration it holds/repositions and waits instead of reverting to sword attacks. It yields only when the book is removed/empty, contains no combat spell, or there is no valid hostile target.
- Native Iron's mob cast lifecycle (CastSource.MOB), including pre-cast, cast duration/channel ticks, effect execution, mana cost, and spell cooldown.
- Staff swap into main hand when a staff is present in the resident's normal inventory; the previous main-hand item is moved into the staff's inventory slot rather than discarded.
- Golem Magicka-inspired spell categories and configurable priority weights for range, mana cost, spell level, AoE radius, and nearby-target bonus. Values are in the common config file.

## Design constraints
The addon does not change MCA professions, does not require the mage profession, does not use Curios, and does not replace Heartstead schedules or resident routines. It adds a lightweight combat goal to MCA residents, regardless of profession. The inventory button and armor interaction are separate from the spell AI: they do not require parent status, hearts, a profession, or a spellbook. It activates only when the resident already has a valid hostile target and an inventory book contains an enabled combat spell. The goal owns MOVE/LOOK during the engagement, waits through cooldowns, and yields when the book or hostile target is gone.

## Build
Java 17, Gradle 8.1.1 with MixinGradle/refmap generation. Iron's Spells 3.16.3 (Curse Maven file 8680180) and Iron's Lib 2.4.0 (Curse Maven file 9687937) are resolved from Curse Maven; neither is bundled in the addon JAR. Third-party mod JARs are not bundled.

## Verification status
Source implementation is in place, but it must still pass the GitHub Actions compile and an in-game Forge test with MCA 7.7.6 + Heartstead + Iron's 3.16.3 before it should be treated as a release build. Armor rendering depends on the MCA/Heartstead resident renderer honoring vanilla Mob equipment slots and must be checked in-game.
