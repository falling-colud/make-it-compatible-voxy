# Make it Compatible: Voxy

**Voxy, made to get along.** *(NeoForge 1.21.1)*

A set of small, drop-in patches so Voxy works cleanly next to other mods. Clouds render at Voxy's
LOD distance and sit correctly behind LOD terrain, the LOD transition edge is smoothed out, Sable
vehicles stay visible when you're standing over LOD terrain, and LittleTiles builds show up in the
LOD instead of leaving holes. Every patch activates only when the mods it bridges are installed —
otherwise it stays dormant and harmless.

## Building

Requires JDK 21 (Gradle auto-provisions the toolchain).

```bash
./gradlew voxyJar     # builds the jar -> build/libs/make-it-compatible-voxy-<version>.jar
./gradlew runClient    # launches a dev client (put bridged mods in run/mods/)
```

The mods this bridges are compile-only and **not** bundled — they're provided at runtime by your modpack.
To build, drop the matching jars into `libs/` (see [libs/README.md](libs/README.md)); they are gitignored
and never redistributed here.

## Compatibility model

Every patch **self-gates**: it activates only when the mods it bridges are installed, and stays dormant
(and harmless) otherwise. Safe to keep loaded with any subset of the target mods.

## License

[MIT](LICENSE) © leon.raineri
