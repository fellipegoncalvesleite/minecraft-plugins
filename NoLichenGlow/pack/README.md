# NoLichenGlow Pack

This pack contains a single file: an override of
`minecraft:blockstates/sculk_vein.json`. It points every enabled SCULK_VEIN face
at the client's own vanilla `minecraft:block/glow_lichen` model, reusing vanilla's
exact rotations and `uvlock`, so the placeholder renders identically to real glow
lichen.

The server plugin replaces real `GLOW_LICHEN` with `SCULK_VEIN`. Because
SCULK_VEIN emits no light, nearby blocks receive no level-7 glow. The pack only
redirects the client's visual model for that placeholder.

The pack ships no models, no textures, no `_e` emissive textures, and no texture
`.mcmeta` files. It reuses the vanilla glow-lichen model and diffuse texture
already in the client. The vanilla model has no emissive layer, so on a
zero-light block it renders dark in darkness.
