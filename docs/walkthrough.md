# Reading the source

All Java paths below start under `io/github/zer0x9o/commandcraft` in the indicated source set. Follow the tablet first, then trace one frame and one click.

## From join to preview

```mermaid
flowchart TD
    Join[Player joins] --> Check{Tablet already present?}
    Check -->|Yes| Use[Use tablet in air]
    Check -->|No| Slot{Space available?}
    Slot -->|Yes| Grant[Give one tablet]
    Slot -->|No| Retry[Retry on a later join]
    Grant --> Use
    Use --> Tablet[Economy exercise]
    Tablet --> Gate{Private Creative world?}
    Gate -->|No| Explain[Show requirement]
    Gate -->|Yes| Camera[Camera preview]
    Camera -->|T| Practice[Selection practice]
    Practice -->|T| Camera
    Camera -->|M| Movement[Movement drill]
    Movement -->|M| Camera
    Camera -->|Escape| Tablet
```

### Common code in src/main/java

| File | Responsibility |
| --- | --- |
| CommandCraft.java | Registers the item and checks inventory on join. A full inventory stays untouched. |
| simulation/ProductionQueue.java | Holds ordered purchases. The caller supplies credits and receives the remaining balance. |
| CameraRig.java | Converts pan, drag and scroll input into offsets and distance. Has no dependency on the renderer. |
| VisibilityMath.java | Computes camera clearance and distance to the foliage mask's center line. |
| PracticeField.java | Projects ten symbols, tests pointer hits and stores friendly selection, groups and inspection focus. |

### Client code in src/client/java

| File | Responsibility |
| --- | --- |
| TabletClient.java | Passes unrelated interactions through and opens the tablet when the client handles item use. |
| TabletScreen.java | Owns the disposable economy exercise and checks access to the camera. |
| CommanderScreen.java | Handles keyboard and mouse events, advances the preview and restores the parent screen. |
| CameraKeys.java | Tracks physical key presses and releases. Opposing keys cancel. Keyboard directions take priority over edge input. |
| GroundHeight.java | Samples loaded terrain, smooths elevation and immediately raises the camera when necessary. |
| LeafWindow.java | Publishes an immutable sight corridor and requests mesh updates when it moves or closes. |
| PracticeOverlay.java | Distinguishes clicks from drags, draws symbols and cursor badges, and displays order feedback. |

### Five client hooks in the mixin directory

| File | Minecraft hook | Purpose |
| --- | --- | --- |
| CommanderCameraMixin.java | Camera.alignWithEntity | Set the preview viewpoint after ordinary alignment and before frustum preparation |
| PreviewHudMixin.java | Hud.extractRenderState | Skip the standard HUD during the preview |
| PreviewPlayerMixin.java | LevelExtractor.isEntityVisible | Exclude the local player while keeping other entities visible |
| PreviewToastMixin.java | ToastManager.extractRenderState | Suppress toast drawing without deleting the queue |
| PreviewLeavesMixin.java | SectionCompiler.compile | Filter mesh input for leaves and vertical log stacks while preserving the actual blocks |

When changing the Minecraft version, check every target signature and the block lookup redirected by the section compiler. A Java compile cannot prove that these hooks apply at launch.

## One payment

The first order owns the progress counter. For a purchase of 100 credits in three steps, cumulative cost rounds down to 33, 66 and 100. Subtract the previous cumulative cost to get payments of 33, 33 and 34. With only 33 credits left at step three, the balance and progress both stay unchanged. See [design](design.md) for the general formula.

## One camera frame

At 60 frames per second, a held direction advances about 0.233 blocks per frame. A diagonal uses two components of equal magnitude, each divided by the square root of two. The resulting total speed stays at 14 blocks per second. A 50 ms time cap limits jumps after stalls. Zoom and downward terrain adjustment ease independently.

The F8 position is the camera eye. Pan offsets refer to the ground pivot. They differ because the camera moves backward along the viewing direction. Home restores the pivot and zoom without moving the player.

## One target click

Bits 0 through 3 represent infantry. Bits 4 and 5 represent tanks. Four selected infantry have mask 15. Adding both tanks produces 63. Each control group stores a copy of the mask. The target index is separate, so inspecting marker 6 changes the amber outline while the squad mask stays 63.

A right click identifies its own target, even if another symbol was previously inspected. Order labels can appear with no selection. With no squad, the notification asks the player to select I or T. No server message is sent.

## Resources

| Resource | Function |
| --- | --- |
| src/main/resources/fabric.mod.json | Mod identifier, entry points, minimum dependencies, version substitution and client configuration |
| src/main/resources/assets/commandcraft_rts/items/rts_tablet.json | References the vanilla paper model |
| src/main/resources/assets/commandcraft_rts/lang/en_us.json | Names the tablet in English |
| src/client/resources/commandcraft.client.mixins.json | Lists the five client hooks and requires their targets to match |

Resource files use strict JSON. Their explanations live here so comments cannot break the loader.

## How a move reaches the screen

1. CommanderScreen creates MovementDrill on M. The drill owns the six actors, the selection and the terrain cache. TabletClient submits the models only while that exercise is active.
2. FieldView projects each model into the same GUI coordinates used by PracticeField. A right click traces a ray back into the terrain. OutdoorMap reads loaded columns on demand, rejecting water and trunks.
3. Maneuvers assigns separate formation slots and searches for paths. Each actor follows its own route. H clears the selected routes. Both F and the panel use MovementDrill.formation to request Maneuvers.regroup. A stationary selection gets local routes immediately.
4. MovementDrill advances the actors in steps of one sixtieth of a second and draws the panel. VoxelUnits submits geometry relative to the camera. No Minecraft entities are spawned.
