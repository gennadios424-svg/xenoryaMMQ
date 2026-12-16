# Veyrith — End creature source asset

Veyrith is a curious, magical creature that inhabits the End. This is a fantasy-game creature, not a horror character.

## Files
- `the_unknown.obj` — original editable low-poly mesh (filename retained for compatibility).
- `the_unknown.mtl` — updated violet/lilac material palette.
- `build_vey rith_rig.py` — Blender automation script that builds a humanoid armature, binds the imported mesh, creates four looping animation actions, and saves `Veyrith_Rigged.blend`.

## Build the rig and animations
1. Install Blender 4.x.
2. Put the OBJ, MTL, and Python script in the same folder.
3. Open Blender → Scripting → Open, select `build_vey rith_rig.py`, then click **Run Script**.
4. The script creates and saves `Veyrith_Rigged.blend` in that folder.

The generated actions are:
- `Veyrith_Idle` — gentle breathing and head movement.
- `Veyrith_Walk` — relaxed alternating steps.
- `Veyrith_Run` — faster movement cycle.
- `Veyrith_Arcane_Idle` — raises its arms as if sensing End energy.

## Visual direction
- Main body: deep violet.
- Secondary areas: dark purple.
- Eyes and magical accents: pale lilac.
- Setting: End islands and End caves; curious and territorial, not evil.

## Integration status
The OBJ is still the editable source mesh. The Blender script is the rig/animation generator; it must be run in Blender to produce the native `.blend` file. This does not yet make Veyrith a rendered Minestom entity. The next game-integration step is exporting the rigged mesh/animation data into a client-supported Minecraft model/resource-pack format and connecting it to the Minestom entity.
