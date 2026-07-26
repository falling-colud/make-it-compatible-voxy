# Make it Compatible: Voxy

**Short summary (for the CurseForge "Summary" field):**
> The Voxy half of Make it Compatible — drop-in compatibility patches for Voxy. Clouds that follow Voxy's LOD distance and sit behind LOD terrain, fog that reaches the LOD horizon instead of walling it off, a smoother LOD transition edge, Sable vehicles that stay visible over LOD terrain, and LittleTiles builds that render in the LOD instead of leaving holes. Each patch turns on only when the mods it bridges are installed.

---

## Voxy, made to get along.

**Make it Compatible: Voxy** is a home for the small, fiddly compatibility patches that make
[Voxy](https://www.curseforge.com/minecraft/mc-mods/voxy) coexist with other mods. Install it next to whatever you
already run — each patch **activates only when the mods it bridges are present**, and stays dormant (and harmless)
otherwise. The launch log tells you exactly which patches went active. Every video option appears in **Sodium's
video settings** (Reese's Sodium Options compatible), under "Make it Compatible: Voxy".

## ☁️ Patch: Voxy × Simple Clouds

Makes [Simple Clouds](https://www.curseforge.com/minecraft/mc-mods/simple-clouds) reach as far as Voxy's LOD terrain
instead of stopping at its own much shorter render distance:

- **Match cloud distance to Voxy** — drive Simple Clouds' render distance from Voxy's, out to a configurable percent,
  with an optional hard block cap so you can trade far clouds for headroom.
- **Clouds behind LOD terrain** — distant LOD mountains occlude the clouds instead of clouds drawing over them,
  including a fallback path for rendering behind LOD under **Iris** shaderpacks.

## 🏔️ Patch: Voxy LOD transition

Removes the ring of missing chunks (void) at the render-distance edge, where a chunk switching from normal rendering
to Voxy's LOD briefly flashes empty. A single "edge overlap" slider aligns Voxy's LOD-cull edge with where vanilla
actually stops rendering.

## 🚗 Patch: Sable render distance (Sable × Voxy)

Sable sub-levels (vehicles and physics objects) normally pop out of existence at the vanilla render distance — right
where Voxy's LOD terrain keeps going. This patch lets them **render and stay loaded far past** it, so your vehicles
don't vanish against distant LOD terrain. Configurable render distance, keep-loaded toggle, and a global far-plane
escape hatch — all in Sodium's video settings.

## 🧱 Patch: Voxy × LittleTiles LODs

Voxy builds its LOD terrain from block states alone — and a [LittleTiles](https://www.curseforge.com/minecraft/mc-mods/littletiles)
block's whole appearance lives in its block entity, so LittleTiles builds normally show up as **holes** in the LOD.
This patch feeds Voxy a proper stand-in: each tile block appears as its **dominant tile material** (the block state
with the largest total tile volume), which is the best a block-sized LOD voxel can represent. A **minimum tile fill**
slider keeps tiny decorative tiles from becoming full opaque LOD voxels — blocks below the threshold stay air.
Applies as Voxy (re)ingests chunks; already-stored LODs update as you revisit them.

## 🌊 Patch: Voxy × Big Water

[Big Water](https://www.curseforge.com/minecraft/mc-mods/big-water) spreads one fluid texture across an **N×N block
area** instead of tiling it every block — but it does that inside **Sodium's chunk mesher**, and Voxy doesn't use it.
Voxy bakes its LOD models through vanilla's fluid renderer instead, a path Big Water never touches, so distant water
keeps one whole texture **per block**: detail *N times finer* than the water in front of it, with the change landing
exactly on the render-distance line where a seam shows most.

This patch applies the same rescale to Voxy's bake — Big Water's scale, and its pack's larger texture when one is
installed — so the ocean carries one look from your feet to the horizon. A LOD model is baked per *block state*, so
it gets one fixed slice of the texture rather than the N×N variation the near chunks have; the **scale** matches,
which is what survives at LOD distance. Applies as block states are baked, and does nothing while Big Water is idle.

## 🌫️ Patch: Voxy LOD fog

**Voxy's LOD terrain renders with no fog at all** — and that, not anything the fog mods do, is why fog appears to stop
dead at the vanilla render distance with distant terrain standing crisp and fully lit behind it. Voxy's blit shader
*has* a fog step; the pipeline just hands it an all-zero fog colour, so the step never runs.

This patch fills in those values from the game's live fog, so LOD terrain is fogged exactly like the terrain in front
of it and distance finally reads as distance. It works with **whatever fog you're running** — vanilla, Atmospherics,
Better Fog — because they all end up in the same place this reads from. A strength slider tunes how heavily the LOD
takes the fog, if you'd rather keep the far view a little clearer than strict realism allows.

*(Requires Voxy's own "environmental fog" option, which is on by default. Under an Iris shaderpack the patch stays out
of the way — the shaderpack fogs the LOD itself.)*

## 🌁 Patch: Voxy × fog mods (Better Fog, Atmospherics)

Fog mods decide where fog closes without knowing Voxy exists, so fog goes fully opaque at the vanilla render distance
— which, once the LOD *is* fogged, would bury Voxy's entire 8 km view in flat fog colour. Both supported fog mods get
their fog pushed out to Voxy's LOD horizon instead, so the falloff spans the whole view:

- **[Better Fog](https://www.curseforge.com/minecraft/mc-mods/better-fog)** builds its fog limits from the render
  distance, so it's simply handed Voxy's LOD distance instead. Per-biome settings are applied *relative* to that, so
  every biome's configured look follows automatically. Better Fog 1.x and 2.x are both supported.
- **[Atmospherics](https://modrinth.com/mod/atmospherics)** uses fixed block distances (150 by default) with no
  render-distance term, so its fog **end** is moved out to a configurable percent of Voxy's distance. Its fog *start*
  is left alone, so fog still builds from near the camera.

Fog is inevitably lighter than it would be without Voxy — a fog that closes at 150 blocks and a view that reaches 8192
can't both hold. **Fog Distance (% of Voxy)** is the dial for that trade-off, and turning the patch off restores the
fog mod's own distances exactly.

### Running both fog mods at once

Better Fog and Atmospherics both want to own the fog **colour**, and they overwrite each other — Better Fog writes it
twice per frame (once from the fog-colour event, once during its render tick), Atmospherics writes its own per-biome
colour afterwards — so the colour you actually see is one neither mod configured, and it flips depending on the code
path. When both are installed, **Atmospherics takes the colour** and Better Fog keeps what it's better at here: the
fog's distance, density and shape. One toggle (*Atmospherics Owns Fog Colour*) hands it back if you'd rather have
Better Fog's palette.

## ⚙️ Options, done right

Every option lives in **Sodium's video settings** — fully compatible with **Reese's Sodium Options** — grouped into
pages ("Clouds × Voxy", "Sable", "Voxy LOD" — which also hosts the LittleTiles options) with the mod's icon,
tooltips, and live apply. Options for mods you don't have installed are greyed out with a note saying what they need.

## 📦 Requirements

- Minecraft **1.21.1** · **NeoForge 21.1.x** (NeoForge only)
- *Voxy × Simple Clouds*: **Voxy** + **Simple Clouds** (optionally **Iris** for the behind-LOD shader path).
- *Voxy LOD transition*: **Voxy**.
- *Voxy LOD fog*: **Voxy**.
- *Sable render distance*: **Sable**.
- *Voxy × LittleTiles LODs*: **Voxy** + **LittleTiles**.
- *Voxy × Big Water*: **Voxy** + **Big Water**.
- *Voxy × Better Fog*: **Voxy** + **Better Fog** (1.x or 2.x).
- *Voxy × Atmospherics*: **Voxy** + **Atmospherics**.
- *Better Fog × Atmospherics*: **Better Fog** + **Atmospherics** (no Voxy needed).
- **Sodium** optional but recommended (it hosts the options screen).

The mod itself only requires NeoForge + Minecraft — every bridged mod is optional.

## 🧩 Companion mods

The **Sable**-only compatibility patches (LittleTiles × Sable, Sable × Iris) live in **Make it Compatible: Sable**.
The Simple Clouds *improvements* live in **Better Simple Clouds**.

## 🙏 Credits

An **independent, unofficial** compatibility hub — not affiliated with or endorsed by any of the mods it patches.
All credit for the bridged mods goes to their authors: **Voxy** (Cortex/CaffeineMC), **Simple Clouds**
(nonamecrackers2), **Sable** (RyanHCode), **LittleTiles** (CreativeMD), **Better Fog** (Cloud) and
**Atmospherics** (Beash).
