# Alpha.8 verification

The previous Windows build confirmed WASD and Home. This build compiled directly against the 26.4.1 game and Fabric libraries under Java 25. All 36 headless tests passed. They cover the economy, geometry, keyboard state, edge bands, dragging, reversals, movement timing, clearance, masking and practice selection. They cannot validate live mixin loading, terrain classification, rendering, or OS input.

## Gameplay checklist

1. Launch a private Creative test save. Check tablet issuance and the payment exercise in the README. Open the preview after advancing one step.
2. Confirm the hotbar, crosshair and player are hidden. Toggle F8. Check default distance 28 and wheel limits 16 and 56. Units should be zero and the simulation inactive.
3. Test WASD, diagonal movement and all four edges. Press a key against an active edge. The key should take priority. Press Alt + Tab and return to check focus recovery.
4. Drag with the middle button and release before returning the cursor to center. Verify F7 leaves movement unchanged. Check full speed on the first frame after Home.
5. Check Q, E and R cannot rotate the view. Hold W until F8 reads 14 blocks per second. Reverse to S and check immediate full speed. Release all keys and verify zero with the cursor centered. Press Home with the pointer centered and verify yaw 45 and distance 28.
6. On a normal outdoor map cross a slope, forest and village. Watch the ground pivot smooth elevation changes. Record any roof jumps and the material below the pivot. Flat worlds cannot test slopes.
7. Escape back to the tablet. Confirm the exercise retained its progress. Close the tablet and check the normal HUD, position, view and player model in third person.

For performance checks use the same world, resolution, view distance and camera path. Compare repeated samples of 60 seconds with diagnostics off and on after warmup. Record FPS and frame times separately. No performance figures are claimed.

## Alpha.8 acceptance checks

1. In a private Creative forest use 16, 28 and 56 blocks. Cross a ridge and inspect the closest view. Verify the near camera clears loaded terrain and leaves near the sight line disappear. Check for mesh delay or frame time spikes. Exit and wait for leaves to return.
2. With an active tutorial check that the preview hides its toast. Check ordinary HUD restoration on exit.
3. On open ground, press T. Double click I for four infantry. Hold Shift and drag over both tanks for six total. Save with Ctrl+1, clear and press 1. Verify all six return.
4. Hover all four targets and empty terrain. Verify the badge agrees with the right click preview. No units should move or change the world. Toggle T off and check normal camera controls.

## Target regression checks

Test at 16, 28 and 56 blocks with F8 open. Select infantry, left click each target and verify that the count stays unchanged, then right click the target and verify the order name. Repeat with a tank. Clear on empty ground and right click a target again. Confirm the prompt identifies the action and requests a friendly unit. These controls only preview orders.

## Automated coverage

| Test class | Tests | What to inspect if a test fails |
| --- | ---: | --- |
| ProductionQueueTest | 6 | Payment timing, available credits and completion |
| CameraRigTest | 4 | Camera geometry and zoom bounds |
| CameraControlsTest | 9 | Pan speed, edge input, clearance and visibility |
| CameraKeysTest | 4 | Key state and focus changes |
| PracticeFieldTest | 13 | Selection, target inspection and order previews |

Run the full suite with `./gradlew.bat test` in PowerShell. Use the [development guide](development.md) to isolate a failing class.
