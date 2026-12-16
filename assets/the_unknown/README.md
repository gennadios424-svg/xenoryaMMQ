# Veyrith — End creature

Veyrith is a curious, magical creature that inhabits the End. The project is a fantasy game encounter, not a horror mod.

## Included in the one runnable JAR
The build bundles the Minestom server code together with:
- The editable purple/lilac OBJ model and its material file.
- The Blender rig-generation script.
- The generated `Veyrith_Rigged.blend` file with four animation actions.

## Rig and animations
The automated build runs Blender and creates:
- `Veyrith_Idle` — gentle breathing and head movement.
- `Veyrith_Walk` — relaxed alternating steps.
- `Veyrith_Run` — faster movement cycle.
- `Veyrith_Arcane_Idle` — raises its arms as if sensing End energy.

To regenerate locally, install Blender 4.x and run:
```sh
blender --background --python assets/the_unknown/build_veyrith_rig.py
```

## Important game-rendering status
The single JAR contains the source model and generated rig/animation data. Minestom does not render arbitrary Blender meshes directly. A Minecraft client resource-pack model and its entity-display integration are still required before the custom purple mesh and its animations appear in-game; until that integration is completed, the Java prototype still uses a vanilla placeholder entity.

## Setting
Veyrith belongs in the End, especially the outer islands and cave-like End stone formations. It is curious and territorial, not evil.
