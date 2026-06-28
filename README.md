# Minecraft Plugins

Server-side Minecraft plugins, one folder per plugin.

- [`NoLichenGlow`](NoLichenGlow) — Paper plugin for Minecraft 1.21.10 that
  removes glow lichen's glowing look and its level-7 block light for everyone
  on the server, using a placeholder block plus a server-pushed resource pack.

## Building

Each plugin is an independent Gradle project:

```bash
cd <plugin>
./gradlew build
```
