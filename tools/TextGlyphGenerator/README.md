# TextGlyphAtlasGenerator

Generates a glyph atlas PNG + per-glyph .blockymodel and model assets for Hytale text rendering.

## Build
```
javac tools\TextGlyphGenerator\TextGlyphAtlasGenerator.java
```

## Run (example)
```
java -cp tools\TextGlyphGenerator TextGlyphAtlasGenerator \
  --out src\main\resources \
  --font-name "Arial" \
  --size 64 \
  --atlas-size 1024 \
  --padding 2 \
  --double-sided true \
  --id LobbySans
```

## Output
- Textures + blockymodels:
- `Common/Items/FloatingText/<fontId>/atlas_0.png`
- `Common/Items/FloatingText/<fontId>/UXXXX.blockymodel`
- Model assets:
- `Server/Models/FloatingText/<fontId>/<fontId>_UXXXX.json`
- Particle textures:
- `Common/Particles/Textures/FloatingText/<fontId>/atlas_0.png`
- Particle spawners:
- `Server/Particles/Spawner/FloatingText_<fontId>_UXXXX.particlespawner`
- Particle systems:
- `Server/Particles/FloatingText_<fontId>_UXXXX.particlesystem`
- Glyph map:
- `Common/Items/FloatingText/<fontId>_glyph_map.txt`

## Notes
- Uses a single atlas page when possible. If needed, multiple `atlas_N.png` pages are created.
- Default glyph set includes A–Z, a–z, 0–9 and common punctuation.
- For custom fonts, use `--font-file <path to .ttf/.otf>` instead of `--font-name`.
- `--double-sided` controls whether the quad is rendered from both sides (default: true).
- Particle spawner ids are named `FloatingText_<fontId>_UXXXX` and are used by `/spawnparticletext`.
