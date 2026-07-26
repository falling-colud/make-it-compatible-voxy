# Make it Compatible: Voxy

**Voxy, made to get along.** *(NeoForge 1.21.1)*

A set of small, drop-in patches so Voxy works cleanly next to other mods. Clouds render at Voxy's
LOD distance and sit correctly behind LOD terrain, the LOD transition edge is smoothed out, Sable
vehicles stay visible when you're standing over LOD terrain, LittleTiles builds show up in the
LOD instead of leaving holes, Big Water's fluid texture scale carries into the LOD, and per-biome fog
from Better Fog or Atmospherics reaches the LOD horizon instead of walling it off. Every patch
activates only when the mods it bridges are installed — otherwise it stays dormant and harmless.

## Fog mods and Voxy

Voxy ships its LOD **unfogged**. Its blit shader (`post/blit_texture_depth_cutout.frag`) does contain
a fog step, but `NormalRenderPipeline.finish` hands it an all-zero fog colour — the bytecode is
`iconst_4` followed by four `fconst_0`, and the same for location 5 — so `fogColour.a > 0` never
fires. That is why fog from *any* mod appears to stop dead at the vanilla render distance: it isn't
the fog mod's doing, the LOD simply never reads fog.

Two things are therefore needed, and this mod does both:

1. **Voxy LOD fog** — fills in those two uniforms from the live `RenderSystem` fog state, so the LOD
   is fogged by whatever fog the game is using. Fixes vanilla, Atmospherics and Better Fog at once.
   Needs Voxy's own `use_environmental_fog` on (it is by default) — the uniforms only exist then.
2. **Distance patches** — without them a fog that closes at 150 blocks would render *all* of the LOD
   as flat fog colour, which defeats the point of Voxy. These map the fog curve onto Voxy's LOD
   distance so it spans the whole view:

| Mod | What it does wrong | The patch |
|-----|-------------------|-----------|
| [Better Fog](https://modrinth.com/mod/better-fog) | seeds fog from `renderDistance * 16` | feeds it Voxy's LOD distance instead (1.x and 2.x) |
| [Atmospherics](https://modrinth.com/mod/atmospherics) | absolute per-biome distances (150 blocks by default), no render-distance term | moves the fog end out to a percent of Voxy's distance |

Run **both** fog mods and they fight over the colour: Better Fog writes it from the `ComputeFogColor` event *and*
again during its render-stage tick, Atmospherics writes its own at the tail of `FogRenderer.setupColor`, and whichever
lands last wins — so you get a colour neither mod configured. A third patch settles it: **Atmospherics owns the fog
colour**, Better Fog keeps the distance, density and shape. Toggle it with *Atmospherics Owns Fog Colour*.

Fog is inevitably thinner as a result — a fog that closes at 150 blocks and a view that reaches 8192
cannot both hold. **Fog Distance (% of Voxy)** in Sodium's video settings is the dial for that
trade-off, and turning the patch off restores the fog mod's own distances exactly.

The two work together: **Voxy LOD fog** decides *whether* distant terrain is fogged, the distance
options decide *where* the fog closes. With both on, LOD terrain fades into the fog gradually across
the whole LOD view instead of either standing crisp behind a wall or being buried in flat fog colour.

**Keep the fog percent below 100.** Fog must reach full opacity *inside* the LOD, so the outermost
band is solid fog colour and the point where Voxy's geometry simply stops is hidden. At exactly 100%
the fog closes on the very last block of LOD, which leaves the edge of the world faintly visible as a
silhouette — the default is 75%, leaving a ~2000-block fully-fogged margin at Voxy's default distance.

If the world edge still reads as a *coloured band* rather than a silhouette, check that the fog colour
and sky colour match in your fog mod. Fully fogged terrain is exactly the fog colour, so it only
disappears if the sky behind it is that colour too — Atmospherics configures the two separately, so
they can drift apart.

### What fog can't fix: the vanilla → LOD seam

The seam sits at the vanilla render distance — a few hundred blocks out — where a fog spanning several
kilometres is only a few percent opaque, so it cannot hide anything there. It isn't a fog problem:
Voxy's LOD is lit with a flat lightmap and no ambient occlusion or face shading, so it meets
Sodium's terrain at a brightness step. Two levers:

- **Voxy LOD Edge Overlap** (already in this mod) aligns the geometry so there's no void ring or
  overlapping border — the usual cause of a hard line. ~8 blocks suits most render distances.
- Raising the vanilla render distance pushes the seam further out, where fog is thick enough to blur
  it. Shortening the fog enough to cover a seam at ~300 blocks would bury most of the LOD.

> Under an Iris shaderpack the LOD-fog patch stays out of the way: `IrisVoxyRenderPipeline` blits
> depth only and the shaderpack applies its own fog to the LOD.

## Big Water and Voxy

[Big Water](https://modrinth.com/mod/big-water) spreads one fluid texture across an *N×N* block area
instead of tiling it every block, and it does that in exactly one place: a redirect on Sodium's
`DefaultFluidRenderer.writeQuad`, which rescales each quad's UVs to the slice belonging to that
block's world position. (On NeoForge 1.21.1 its vanilla `LiquidBlockRenderer` mixins are commented
out and the jar registers only `bigwater.extra.mixins.json`, so Sodium's mesher is the only path it
touches.)

Voxy doesn't use Sodium's mesher. It bakes one 16×16 image per block face per **block state** up
front, in `ModelTextureBakery`, by calling vanilla's `BlockRenderDispatcher.renderLiquid` at
`BlockPos.ZERO` — a path Big Water never sees. So LOD water keeps vanilla's one-texture-per-block
mapping and carries *N* times finer detail than the water in front of it, and the ocean visibly
changes texture right at the handoff, where a seam is most obvious.

**Voxy × Big Water** wraps the vertex consumer Voxy hands the fluid renderer, for that one call, and
applies the same rescale — plus the pack's larger sprite when one is installed. Because a LOD model
is baked per block state, it gets one fixed slice (the one Big Water draws at world 0,0) rather than
the *N×N* variation the near chunks have: the scale matches, the per-block variation can't. LOD is
drawn from mips of those bakes, so past the handoff what survives is the texture's density and
average colour — and both then agree. Toggle it with *Match Fluid Texture Scale in LOD*.

It applies as block states are first baked, so already-baked LOD keeps the old scale until Voxy's
model cache is rebuilt, and it does nothing at all while Big Water is idle (no pack active, scale 1).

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
