# PracticeCore (Paper 1.21.1 - Gradle Kotlin DSL)

Unified MMC-style Practice Core plugin combining Lobby, Matchmaking, and modular Flag-Based Kits (`BedFight`, `Fireball Fight`, `The Bridge`, `Emerald Rush`, `Build UHC`).

## Build
Open the folder in IntelliJ IDEA (Gradle with Java 21) or run:
```bash
gradle build
```
Output JAR: `build/libs/PracticeCore-1.0.0.jar`

## Setup In-Game
1. Stand at your lobby spawn: `/practice setlobby`
2. Paste an arena map (e.g. converted 1.8.9 MMC map) and create it:
   - `/practice arena create bedfight1`
   - `/practice arena pos1 bedfight1` & `/practice arena pos2 bedfight1` (bounding box of the arena)
   - `/practice arena spawnred bedfight1` & `/practice arena spawnblue bedfight1`
   - `/practice arena bedred bedfight1` & `/practice arena bedblue bedfight1` (for BedFight / FireballFight / EmeraldRush)
   - `/practice arena goalred bedfight1` & `/practice arena goalblue bedfight1` (for The Bridge)
   - `/practice arena center bedfight1` (for Emerald Rush generator & Spectator spawn)
   - `/practice arena maxy bedfight1 125` & `/practice arena voidy bedfight1 70`
   - `/practice arena addkit bedfight1 bedfight` (or `fireballfight`, `thebridge`, `emeraldrush`, `uhc`)
