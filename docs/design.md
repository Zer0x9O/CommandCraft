# Architecture and decisions

## Current implementation

CommandCraft registers one item and listens for joins. The server checks inventory before adding an item. TabletClient handles use in air. TabletScreen owns a throwaway production exercise, so no client button can modify real match finances. GUI resizing retains progress because initialization only rebuilds widgets.

ProductionQueue imports only Java collections. Each category will eventually have one line sharing the faction treasury. Each step charges the difference between cumulative costs rounded down before and after the step. For price P, duration D and funded steps t, payment equals floor(P × (t + 1) / D) minus floor(P × t / D). Multiplication uses long to avoid overflow. Failed payments leave progress unchanged. With a duration longer than the price some installments are zero. The payment calculation allocates no objects during each step.

## Planned match boundary

The integrated server will own orders, credits, unit state and victory checks. Clients will submit commands and display snapshots. Keep Fabric imports outside simulation. Begin with one generic faction, equal starts, arcade combat and damage limited to military targets. Reuse global production queues with diminishing bonuses for additional factories. Paid building orders will await valid placement before a dozer assembles them.

Matches in the current world need terrain surveys and protected player builds. Dedicated temporary dimensions need equivalent income, travel times and construction space. Both need saved match state before allowing pause, resume or teardown. Restore player position and abilities on exit. Do not enable real match transitions before recovery tests pass.

## Maintenance

Prioritize performance, then gameplay, then visual polish. Document classes, methods, formulas, side effects, edge cases and performance decisions. Keep comments, tests, manual checks, roadmap and changelog current with every change. Record measured results separately from targets.

## Camera preview

The client mixin adjusts camera position after vanilla alignment and before frustum creation. The HUD mixin skips Hud extraction while the preview is active. The entity mixin excludes the local player during visibility checks. No game mode, inventory, coordinates or persistent visibility settings are changed. Reverify all five targets on a Minecraft update.

CommanderScreen samples the scaled pointer every render frame. InputConstants supplies the physical key identifiers. Middle drag takes priority over WASD, which takes priority over edge panning. Focus loss clears held keys. The 50 ms frame cap prevents jumps. Keyboard and edge movement are fixed at 0 ms acceleration. Normalize diagonal input to keep a constant speed of 14 blocks per second. A fixed yaw of 45 degrees uses a constant diagonal basis. Drag sensitivity approximates a vertical field of view of 70 degrees. Zoom uses exponential smoothing.

The test radius is 128 blocks around the player. Replace that clamp with map boundaries after match creation exists. Loaded chunks still depend on the normal client view distance. GroundHeight reads five loaded columns within three blocks, scanning down at most 48 blocks from the surface for natural materials. Median filtering rejects isolated outliers. Target height is sampled at most ten times per second while crossing columns. The pivot eases toward it each frame. A tall building can exhaust the scan and a roof made of natural materials can be misclassified. No reliable block ownership history exists yet.

F8 samples general data four times per second. The pan bar uses displacement per frame after boundary clamping divided by the simulation step. Labels are cached in tenths of a block per second. The heap display uses JVM memory, not system RAM. Coordinates come from the actual camera. Exercises use a compact panel. The normal view reports no active match.

## Visibility and selection

GroundHeight.protect checks the camera's horizontal footprint at the requested zoom against loaded surface columns. Solid collision or liquid raises the pivot immediately. Extra lift decays when clear. An intervening cliff can still obscure the target. The distance readout measures pivot to eye, so ground clearance can exceed it.

LeafWindow publishes an immutable, quantized sight corridor to mesh workers. In this corridor the section compiler hides leaves and upper vertical logs, and substitutes a low slab for the base of a vertical log stack on soil. This heuristic can affect built structures. Only the mesh changes. Previous and new volumes mark loaded sections dirty if their palettes can contain leaves or logs. Screen removal clears the mask before requesting a rebuild. The mask is approximate. Rendering may lag while sections rebuild. This hook assumes Minecraft 26.4.1's standard section compiler. Toast suppression leaves the queue intact.

PracticeField projects fixed markers on a horizontal plane using camera pitch, FOV and pan. A bit mask records the six friendly selections. Each of ten control groups stores its own snapshot. Markers are overlays, so terrain depth does not hide them. PracticeOverlay owns pointer hit tests and routes both the badge and order notification through the same action resolver. The exercise does not submit orders to a server.

Target focus is a separate index and never enters a control group. The cursor resolves the target's action even with zero friendly units. Right click identifies the current pointer target independently. The square hit area measures 13 pixels per side, includes one pixel of tolerance and uses the nearest marker on overlap. Diagnostics draw before markers.

## Movement budget

The integrated server stays paused. The client handles one temporary squad. OutdoorMap allocates 329 by 329 integer entries on entry, about 423 KiB before object overhead. Each height lookup scans at most 48 blocks on first use. Missing chunks are blocked and can be retried. Leaving the exercise discards the cache.

Each route search uses A* with a budget of 4096 queue removals. The terrain check permits a step of one block. Tanks require a clear square three blocks wide. Formation slots are reserved separately to reduce crowding. A bounded search may fail even if a longer path exists. Searches run on the client thread, so measure frame times when issuing orders before increasing the unit count.

## Local formations

F and the panel button use one handler. A group of two or more idle units takes its center from the mean of the selected positions. The layout faces camera forward. The planner subtracts the mean slot offsets before rounding to block coordinates so even a wedge stays near the squad. The center can be impassable because only the assigned slots require routes.

Units share a pivot while regrouping. Repeated changes reuse it for the same squad, preventing drift from rounding or partial movement. Halt clears it. A travel order keeps its original goal if the player cycles formations. Only an explicit command triggers a search. Idle units do no extra planning per frame.

The movement rates are 10 blocks per second for tanks and 4.4 for infantry. Terrain clearance, turn time and waiting for other units still affect arrival order.

## Tank traffic

The tank turns at up to five radians per second. It can travel toward the next cell while the hull catches up within 60 degrees. A sharper turn still requires pivoting. Infantry steer immediately. The local avoidance timer advances during turns so a tank cannot keep extending a wait by alternating between turning and steering.

At order time the planner marks cells around stationary units outside the selection. A tank pays six extra search cost units per marked cell. This favors a detour without making a narrow route impassable. During travel infantry yield to moving tanks. Tanks still steer around moving infantry with a smaller correction. The tank avoidance window is 0.55 seconds per waypoint. Terrain and footprint checks continue after that window. Unit separation remains approximate, so models can overlap briefly in tight spaces.
