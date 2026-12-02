# Super Scythe (Fabric, Minecraft 1.21.11, Yarn mappings)

## Build
1. Install JDK 21. Copy `src/`, `build.gradle`, `gradle.properties`, `settings.gradle` into a fresh project from
   https://fabricmc.net/develop (pick 1.21.11 + Yarn) so you get the Gradle wrapper and the newest matching
   versions, or run `gradle wrapper --gradle-version 9.2.1` here.
2. `./gradlew build` -> `build/libs/super-scythe-1.0.0.jar`
3. Put the jar and Fabric API (1.21.11) in your `mods` folder.

Test with `/give @s super_scythe:super_scythe`, or craft it:

    N S N      N = Netherite Ingot, S = Nether Star
    C M C      C = Iron Chain, M = Mace
      B        B = Breeze Rod

## Controls
- Right-click (aim at a player): Chain Pull - drags you straight to them.
- Right-click (aim at wall/ceiling): chain anchors; swing, glide, wall-run. Sneak = reel in. Right-click again = let go.
- Passive: Strength I while held. Mace smash attack is inherited.
- Sneak + Right-click: Dark Tracker ping. Action-bar compass also shows while held.
