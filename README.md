# FloatingText

Per-player stylized floating text for Hytale worlds.

## Commands
- `/spawnmodeltext <text> [font] [size]` (alias: `/spawntext`)
- `/spawnparticletext <text> [font] [size]`
- `/removemodeltext <id>` (alias: `/removetext`)
- `/removeparticletext <id>`

## Command Examples
- `/spawnmodeltext "Welcome to the lobby"`
- `/spawnmodeltext "Welcome" OxaniumBold`
- `/spawnmodeltext "Welcome" OxaniumBold 1.25`
- `/spawnparticletext "Welcome" OxaniumBold`
- `/spawnparticletext "Welcome" OxaniumBold 1.25`
- `/spawnmodeltext Welcome to the lobby`
- `/spawnparticletext Welcome to the lobby OxaniumBold 0.8`
- `/removemodeltext 7c2f5a5f-4e0a-4a64-9b77-6d7b80e0b0a1`
- `/removeparticletext 7c2f5a5f-4e0a-4a64-9b77-6d7b80e0b0a1`

## Font Parameter
`[font]` is the font id from your config, not a numeric index. By default this is `OxaniumBold`.
If you generate a new font, the id is whatever you passed to `--id` in the generator.
Example:
- Generator: `--font-name "Arial" --id Arial`
- Command: `/spawnmodeltext "Hello" Arial`

Make sure the font id exists in the `Fonts` list inside `model_spawns.json` or `particle_spawns.json` (with its `charWidth`, `charHeight`, and `modelPrefix`).

## Config Files
- `model_spawns.json` for model text
- `particle_spawns.json` for particle text

You can delete one config file to discard that mode without affecting the other.

## Particle Notes
- `particle_spawns.json` includes `RefreshSeconds` and `ViewDistance` to control how often particles re-spawn and who can see them.
- Particle glyphs are sent on a timer; new players will see them on the next refresh tick.
- If you add a new font, re-run the generator so `Server/Particles/Spawner/FloatingText_<fontId>_UXXXX.particlespawner` exists.

## Spacing
- `CharSpacing` controls horizontal character spacing. Default is `0.25`.
- If letters are too far apart, lower `CharSpacing` in `model_spawns.json` or `particle_spawns.json`.
- Particle text enforces a minimum `CharSpacing` of `0.75` to avoid overlaps.

## Assets
Generated glyph atlases and model assets live under:
- `src/main/resources/Common/Items/FloatingText/<fontId>/`
- `src/main/resources/Server/Models/FloatingText/<fontId>/`

## Generator
See `tools/TextGlyphGenerator/README.md`.
