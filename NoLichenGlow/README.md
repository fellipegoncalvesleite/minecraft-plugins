# NoLichenGlow

NoLichenGlow is a Paper plugin for Minecraft 1.21.10 that removes glow lichen's
client-side glowing look and its normal level-7 block light for everyone on the
server.

Minecraft clients get glow lichen's block light from their block registry, so a
server cannot make real `GLOW_LICHEN` stop emitting light. This plugin uses the
placeholder route instead:

1. Real configured blocks, default `GLOW_LICHEN`, are replaced with a non-emitting placeholder.
2. The original multiface orientation is stored in the chunk `PersistentDataContainer`.
3. A server-pushed resource pack renders the placeholder as non-emissive glow lichen.

There are no per-player toggles because vanilla clients cannot render real glow
lichen as non-self-lit for only one player.

## Placeholder Choice

The default placeholder is `SCULK_VEIN` because it emits no light, supports the
same six-face `MultipleFacing` style as glow lichen, and can be overridden with a
vanilla resource pack. The tradeoff is global: with the bundled pack, all
`SCULK_VEIN` renders as the NoLichenGlow placeholder texture.

You can change `placeholder-block` in `config.yml`, but it should be:

- non-emitting
- a real block
- visually overridable by a resource pack
- preferably a `MultipleFacing` block if you want face orientation preserved

## Build

```bash
./gradlew build zipResourcePack
```

The plugin jar is written to `build/libs/`.

The resource pack zip is written to:

```text
build/resource-pack/NoLichenGlow-pack-1.0.0.zip
```

## Install

1. Copy the plugin jar from `build/libs/` into your Paper server's `plugins/` folder.
2. Start the server once so `plugins/NoLichenGlow/config.yml` is created.
3. Host the resource pack zip somewhere that serves a direct HTTPS file download.
4. Compute the SHA-1 of the exact zip:

```bash
sha1sum build/resource-pack/NoLichenGlow-pack-1.0.0.zip
```

5. Put the URL and hash into `plugins/NoLichenGlow/config.yml`:

```yaml
resource-pack:
  url: "https://example.com/NoLichenGlow-pack-1.0.0.zip"
  sha1: "40-character-lowercase-sha1-here"
  required: true
  prompt: "NoLichenGlow needs this pack to render glow lichen correctly."
```

6. Restart the server.

Players are sent the pack on join using Paper/Adventure's modern resource-pack
request API. If `required` is true, clients that decline the pack cannot stay on
the server.

## Configuration

```yaml
blocks:
  - GLOW_LICHEN
placeholder-block: SCULK_VEIN
resource-pack:
  url: ""
  sha1: ""
  required: true
  prompt: "NoLichenGlow needs this pack to render glow lichen correctly."
```

Add more block materials to `blocks` later if you want the same placeholder
strategy applied to other emitting multiface blocks.

## Resource Pack

The `/pack` folder contains a single override: `minecraft:blockstates/sculk_vein.json`.
It points every face at the client's own vanilla `minecraft:block/glow_lichen`
model (reusing vanilla's exact rotations and `uvlock`), so the placeholder renders
identically to real glow lichen.

The pack ships no models, no textures, no `_e` emissive textures, and no `.mcmeta`
texture files; it reuses the vanilla glow-lichen model and diffuse texture already
present in the client. The vanilla model has no emissive layer, so on a
zero-light block it renders dark in darkness. The no-light behavior comes from the
world containing `SCULK_VEIN` (light level 0) instead of real `GLOW_LICHEN`.
