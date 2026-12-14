# Sephira: Seraph of the Six Wings — Minecraft 1.20.1 Forge Boss Mod

An ultra-endgame aerial & magic boss mod for **Minecraft Java Edition 1.20.1** (**Forge 47+** / **GeckoLib 4.4+**).\
Featuring a high-poly (808 cubes, 117 bones) Seraphim 3D model with 10 expression-synced GeckoLib 4 animations, a full-skybox **Golden Doors of Guf** renderer, client-side apocalyptic rubble & villager/animal phantom ascension VFX, phase-synced orchestral battle music, multiplicative magic debuff execution combos, and craftable endgame counter-potions.

* **Mod ID**: `sephira_boss`
* **Latest Version**: `1.3.1`
* **Intended Tier**: World-Class to God-Tier Endgame (built for modded high-DPS progression)
* **Japanese README**: `README.md`

## Requirements

| Component | Requirement |
| :--- | :--- |
| Minecraft | Java Edition `1.20.1` |
| Minecraft Forge | `47.0.0` or newer (tested on `47.3.0`) |
| GeckoLib 4 | `geckolib-forge-1.20.1` `4.4.0+` (recommended: `4.7.4`) |
| Java | Java 17 |

## Installation

1. Place `sephira_boss-1.20.1-1.3.1.jar` and `geckolib-forge-1.20.1-*.jar` into your `.minecraft/mods/` folder.
2. Launch the game. A floating temple structure, **Sanctuary Above the Clouds (`sephira_boss:sanctuary`)**, naturally generates in the Overworld around `Y=186`.
3. Craft **Seraphim's Sacred Feather** and offer it to the **Golden Altar** (or Sneak + Right-Click in open air) to open the Golden Doors of Guf and summon **Sephira, Seraph of the Six Wings**.

## Boss Overview: Sephira, Seraph of the Six Wings

### Base Stats & Permanent Passives

| Attribute | Value / Behavior | Notes |
| :--- | :--- | :--- |
| Entity ID | `sephira_boss:sephira` | Supports Spawn Egg & `/summon` |
| Max HP | **10,000** | **200,000 Effective HP** with permanent 95% DR |
| Armor / Toughness | Armor `28` / Toughness `16` | Knockback Resistance `1.0` |
| Permanent Damage Reduction | **95% reduction on all damage** | Only `BYPASSES_INVULNERABILITY` (e.g., `/kill`) bypasses |
| Permanent Self-Healing | **Regeneration I** active at all times | Punishes passive stalling |
| Mobility & Immunities | Full aerial flight & teleportation | Immune to fall, fire, lava, and suffocation damage |

### Custom Debuffs & Multiplicative Damage Combos

Sephira's debuffs work on **both Players and Mobs**—including Undead, Wither, Ender Dragon, and modded bosses that normally resist potion effects.

| Debuff | ID | Effect | Duration / Cap |
| :--- | :--- | :--- | :--- |
| Magic Vulnerability (Sacred Judgment) | `sephira_boss:magic_vulnerability` | Multiplies incoming magic damage by **5x × Level** (including Poison V & Wither V) | 12s / Max Lv5 (up to 25x) |
| Divine Punishment | `sephira_boss:divine_punishment` | Multiplies **ALL incoming damage by 5x** (stacks multiplicatively with Magic Vulnerability) | 10s / Fixed Lv1 |
| Stun | `sephira_boss:stun` | Full paralysis: 0 movement/flight, no jump, no melee, no projectiles, no teleport | 2.5s / Fixed Lv1 |
| Poison V & Wither V | Vanilla Effects | Rapid DoT (scales with Magic Vulnerability) | 15s each |

#### Multiplicative Damage Table (Lance of Longinus: Base 10 Magic Damage)

| Magic Vulnerability Level | Without Divine Punishment | With Divine Punishment (×5) |
| :--- | ---: | ---: |
| None | 10 | 50 |
| Lv 1 (5x) | 50 | **250** |
| Lv 2 (10x) | 100 | **500** |
| Lv 3 (15x) | 150 | **750** |
| Lv 5 (25x) | 250 | **1,250** |

*Sun Strike (base 15) reaches **375** at Lv1 + Divine Punishment, while God Spark (base 20/tick) reaches **2,500/tick** at Lv5 + Divine Punishment.*

### Boss Skillset (7 Signature Attacks)

1. **Angel Beam (Cross Explosion)**: Fires a massive golden beam that triggers a **non-griefing power-10 explosion** accompanied by a towering cross-shaped pillar of light.
2. **Lance of Longinus**: Telegraphs with crimson magic circles before erupting spears across a **10-block radius** from the ground (base 10 magic damage).
3. **Divine Lightning**: Drops a massive golden lightning pillar from the overhead Doors of Guf (base 15 magic damage + **2.5s Stun** + **10s Divine Punishment**). Landing a stun triggers an immediate AI execution follow-up with Longinus or Angel Beam.
4. **Corrupt Anthem**: Launches homing magic orbs from all six wings, inflicting **Poison V (15s)** and **Wither V (15s)**.
5. **Soul Imprint Wave**: Releases a golden shockwave linked to the Doors of Guf that stacks **Magic Vulnerability (5x × Level)**.
6. **Sun Strike**: Calls down **20 giant pillars of light** around the battlefield (base 15 magic damage per pillar).
7. **God Spark**: Phase 3 signature ultimate. Fires a sweeping Golden Master Spark beam that resets `invulnerableTime` to deal **20 magic damage every single tick** (400 base damage/sec).

### Irreversible 3-Phase Progression

| Phase | HP Threshold | New Mechanics & Escalation | Battle BGM | Phantom Ascension VFX (10–88 Block Radius) |
| :--- | :--- | :--- | :--- | :--- |
| Phase I: Mercy & Judgment | 100% – 65% | Angel Beam, Lance of Longinus, Corrupt Anthem | When the Roll Is Called Up Yonder | Rubble only (up to 110) |
| Phase II: Doors of Guf Unsealed | 65% – 25% | Unlocks Divine Lightning execution combo, Soul Imprint, and Sun Strike | When the Roll Is Called Up Yonder | Up to 240 rubble + 30 villager/animal phantoms |
| Phase III: Golden Sky of the End | 25% – 0% | 30% shorter cooldowns, multi-wave attacks, God Spark, Phase 3 celestial texture | Dies Irae (Verdi Requiem) | Up to 400 rubble + 75 villager/animal phantoms |

## Visual Atmosphere & Orchestral BGM

* **Golden Doors of Guf Skybox**: While Sephira is active, the sky and horizon fog turn fiery golden-amber and a full-dome vortex with an iridescent abyss core opens overhead, expanding across all three phases.
* **Client-Only Phantom Ascension VFX (`GufAscensionRenderer`)**: Rubble cloned from nearby ground blocks and golden-aura phantoms of villagers, sheep, cows, pigs, and chickens spiral upward into the overhead Doors of Guf across an **88-block radius**. Rendered 100% client-side with zero block breaking and zero harm to real villagers, pets, or server TPS.
* **Phase-Synced Orchestral Battle BGM**:
  * Phases I & II: *When the Roll Is Called Up Yonder* (`sephira_phase1.ogg`, streamed)
  * Phase III: *Dies Irae* from Verdi's Requiem (`sephira_phase3.ogg`, streamed)
  * Automatically mutes vanilla Minecraft music while active and respects the Music volume slider (`SoundSource.MUSIC`).

## Items, Rewards & Custom Potions

### Summoning & Boss Drops

| Item | ID | Details |
| :--- | :--- | :--- |
| Seraphim's Sacred Feather | `sephira_boss:seraphim_sacred_feather` | Crafted with 1 Nether Star + 4 Gold Blocks + 4 End Crystals. Right-Click to locate the Sanctuary; Right-Click Golden Altar (or Sneak + Right-Click) to summon Sephira |
| Golden Altar | `sephira_boss:golden_altar` | Generates in the Sanctuary Above the Clouds (also craftable) |
| Lance of Longinus (Replica) | `sephira_boss:lance_of_longinus` | Right-Click to erupt Lances of Longinus in a 10-block radius (10 magic damage + Magic Vulnerability); melee hits also stack Magic Vulnerability |
| Sephira's Halo & Six Wings | `sephira_boss:sephira_halo` / `sephira_wings` | High-speed creative-like flight, fire & fall immunity, and 35% magic damage reduction per piece (70% combined) |
| Fragment of Guf | `sephira_boss:guf_fragment` | Boss drop crafting material for celestial gear and elixirs |
| Elixir of Guf | `sephira_boss:elixir_of_guf` | Instantly cleanses all harmful debuffs and grants 90s **Blessing of Guf** (immunity to Divine Punishment, Magic Vulnerability, Stun, Poison & Wither) |

### Easy-Craft Custom Potions

#### Brewing Ingredient: Seraphim Electrum Catalyst (`sephira_boss:seraphim_alloy_catalyst`)

* **Shapeless Crafting Recipe**: **1 Gold Nugget + 1 Iron Nugget** (craftable directly in the 2×2 inventory grid)

#### 1. Potion of Seraphic Aegis (Multiplicative 99% DR + 5x × Level Healing)

* **Brew**: `Awkward Potion` + `Seraphim Electrum Catalyst` → **Level I**
* **Upgrade (Max Level III)**: Re-brew with `Glowstone Dust` or another `Seraphim Electrum Catalyst`
* **Extend**: Brew with `Redstone Dust` (3:00 → 8:00)
* **Effects**:
  * **Level I**: **99% Damage Reduction** (×0.01) + **5x Healing**
  * **Level II**: **99.99% Damage Reduction** (×0.0001) + **10x Healing**
  * **Level III**: **99.9999% Damage Reduction** (×0.000001) + **15x Healing**

#### 2. Potion of Seraphic Might (5x × Level Attack Power — Melee, Bows & Magic)

* **Brew**: `Water Bottle` (or any `Strength Potion`) + `Seraphim Electrum Catalyst` → **Level I**
* **Upgrade (Max Level III)**: Re-brew with `Glowstone Dust` or another `Seraphim Electrum Catalyst`
* **Extend**: Brew with `Redstone Dust` (3:00 → 8:00)
* **Effects**: Multiplies outgoing damage for melee weapons, bows/arrows, crossbows, tridents, projectiles, and magic
  * **Level I**: **5x Attack Damage**
  * **Level II**: **10x Attack Damage**
  * **Level III**: **15x Attack Damage**

*All custom potions support Splash Potions, Lingering Potions, and Tipped Arrows, and are available in the mod's Creative Tab.*

## Useful Commands

```text
# Summon Sephira directly
/summon sephira_boss:sephira ~ ~6 ~

# Locate the nearest Sanctuary Above the Clouds
/locate structure sephira_boss:sanctuary

# Grant custom potion effects for testing
/effect give @s sephira_boss:seraphic_aegis 180 2
/effect give @s sephira_boss:seraphic_might 180 2
```

## Building from Source

```bash
./gradlew test build
```

Output JAR: `build/libs/sephira_boss-1.20.1-1.3.1.jar`

## Changelog

* **v1.3.1**: Expanded phantom ascension radius to 10–88 blocks and increased rubble/phantom caps and spawn rates by 5x (up to 400 rubble + 75 phantoms in Phase III).
* **v1.3.0**: Added client-only `GufAscensionRenderer` (spiraling ground rubble + golden-aura villager & animal phantoms ascending into the Doors of Guf).
* **v1.2.0**: Added phase-synced orchestral battle BGM (*When the Roll Is Called Up Yonder* for Phases I–II, Verdi's *Dies Irae* for Phase III).
* **v1.1.0**: Added `Seraphim Electrum Catalyst` (Gold Nugget + Iron Nugget) and two new potion lines (`Seraphic Aegis I–III` and `Seraphic Might I–III`).
* **v1.0.0**: Initial release (Sephira boss entity, 7 attacks, 3-phase AI, Golden Doors of Guf skybox, Sanctuary Above the Clouds, and reward gear).