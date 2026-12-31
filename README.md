# CommandCraft

[![CommandCraft CI](https://github.com/Zer0x9O/CommandCraft/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/Zer0x9O/CommandCraft/actions/workflows/build.yml)

> [!WARNING]
> **Alpha 9 · In active development**
>
> Features are incomplete and may change or break between builds. Test in a new Creative world with LAN sharing turned off. Back up existing worlds before trying the mod.

**Minecraft Java Edition 26.4.1 · Fabric · v0.1.0-alpha.9**

CommandCraft is a real time strategy mod for Minecraft inspired by **Command & Conquer: Red Alert 2**. Open an RTS Tablet to try a commander camera with a fixed angle, organize infantry and tank markers into control groups, and preview orders over your own terrain.

Press **M** in Camera preview to command four infantry and two tanks. Press **T** to practice selection on fixed markers. Switching exercises clears the current squad. The models exist only in the preview. Combat and persistent armies are still planned. The economy exercise runs locally, and closing the tablet clears it.

[Controls](#controls) · [Build](#build-from-source) · [Source walkthrough](docs/walkthrough.md) · [Architecture](docs/design.md) · [Tests](docs/testing.md) · [Roadmap](ROADMAP.md) · [Changelog](CHANGELOG.md)

## Try it in five minutes

1. Use an isolated Minecraft Java 26.4.1 profile with Fabric Loader 0.20.1 and Fabric API 0.170.1+26.4.1. Build the mod below or use a matching compiled JAR. Put Fabric API and the regular mod JAR in the profile's mods folder.
2. Create a private Creative world. Start on flat terrain. Do not open the world to LAN.
3. Right click the **RTS Tablet** while aiming into the sky. The item currently uses the vanilla paper model. The server gives you one on join if you have room.
4. Choose **Camera preview** and press **T**. Double click an infantry marker. All four infantry should show white outlines and green bars.
5. Click the red **X**. The amber outline marks the target while all four infantry stay selected. Right click it to preview an attack. Press Escape to return to the tablet.
6. Reopen Camera preview and press **M** on open dry ground. Drag around all six models. Press **F** to assemble around the squad center. Right click open ground to travel. Hold **Shift** to see routes. Press **H** to halt.

If the tablet is missing, free an inventory slot and rejoin. With commands enabled, use `/give @s commandcraft_rts:rts_tablet`.

## Controls

| Input | Result |
| --- | --- |
| WASD or screen edges | Pan immediately at up to 14 blocks per second |
| Middle button and drag | Grab the landscape |
| Wheel | Zoom between 16 and 56 blocks |
| Home | Recenter and restore the default distance of 28 blocks |
| F8 | Toggle diagnostics. Practice uses a compact panel |
| M | Start or end the movement drill |
| F | Cycle Auto, Line, Column, Wedge and Box. Idle squads regroup immediately |
| H | Stop selected units |
| Hold Shift | Display planned routes during movement |
| T | Start or end selection practice |
| Left click or drag | Select a friendly marker or draw a rectangle |
| Shift + click or Shift + drag | Toggle one friendly or add an area |
| Double click a friendly | Select all visible markers of that type |
| Ctrl + 0 to 9 | Store a snapshot of the current squad |
| 0 to 9 or Shift + 0 to 9 | Recall a group or add it to the selection |
| Left click a target | Inspect it without clearing the squad |
| Right click | Move on dry ground in M or preview an action in T |
| Escape | Return to the tablet |

The camera has a fixed 45° heading, a 50° downward tilt and zero pan acceleration. The preview radius is 128 blocks. Move the pointer inside the window after using Home or dragging to rearm edge scrolling.

In M mode, select at least two idle units and press **F** or click the formation button. The squad walks into position without a ground click. During travel, changing the layout preserves the destination and applies to the next move. Press **H** then **F** to stop and regroup locally.

Tanks cruise at 10 blocks per second and infantry at 4.4. Tanks steer through shallow turns. Sharp reversals, obstacles and different travel distances can still give infantry a head start.

### Reading the markers in T mode

| Symbol | Role | Interaction |
| --- | --- | --- |
| I | Infantry | Select any of four infantry |
| T | Tank | Select either tank |
| X | Enemy | Attack preview |
| B | Construction site | Build preview |
| + | Damaged structure | Repair preview |
| $ | Deposit | Harvest preview |
| Empty ground | Terrain | Right click to preview movement or left click to deselect |

Selecting **T** with the mouse targets a tank. Pressing the **T key** exits practice and discards the groups.

### Economy exercise

Start with 500 credits and a tank costing 1,000. Advance five steps at 100 credits each. The sixth attempt should leave progress at 5/10. Deposit 500 and advance five more times. The completed counter becomes one. The tank exists only as a completed order in this exercise.

## Build from source

Install a JDK 25 and open the directory containing `settings.gradle` in IntelliJ IDEA. Select JDK 25 for the project SDK and Gradle JVM. Choose the Gradle Wrapper distribution. The first sync downloads dependencies.

Run in the IntelliJ PowerShell terminal.

```powershell
# Check that Gradle uses Java 25.
.\gradlew.bat --version

# Compile the mod and run the test suite.
.\gradlew.bat clean build

# Start the isolated development client.
.\gradlew.bat runClient
```

On Linux or macOS, use `./gradlew clean build` and `./gradlew runClient`. The development client loads the project automatically. Leave its mods folder free of additional CommandCraft copies.

The installable build is `build/libs/commandcraft_rts-0.1.0-alpha.9.jar`. The sources JAR is for reading Java code. [Development setup](docs/development.md) covers the wrapper, dependency versions, reports and troubleshooting.

## Known limits

* Camera preview requires private Creative single player. The dedicated battlefield button is a placeholder.
* The renderer hides nearby leaves temporarily. Some vertical log stacks appear as low stumps. Their actual collision stays intact. Terrain estimates can misread roofs, and mesh changes may lag behind the camera.
* Map coverage depends on loaded chunks. Projected markers can appear over terrain that would obscure physical units.
* Closing the tablet clears the production exercise. Leaving practice clears selection and groups. No match is saved.

See [contributing](CONTRIBUTING.md) for reproducible bug reports and project conventions.

## License

CommandCraft is open source under the [MIT License](LICENSE).

Anyone can use, modify and share the original code, including in modpacks,
commercial projects and private projects. Keep the copyright and permission
notices in all copies or substantial portions of the software. You can include
the full LICENSE file to do this.

Minecraft and third party components remain subject to their own terms.

## Optional credit

If you use CommandCraft in a modpack or build on its code, a link back
helps players find the original project. Feel free to copy this line into
your README or project description.

> [CommandCraft](https://github.com/Zer0x9O/CommandCraft) by [Zer0x9O](https://github.com/Zer0x9O)

This public credit is optional. Please keep the copyright and permission
notices as required by the [MIT License](LICENSE).
