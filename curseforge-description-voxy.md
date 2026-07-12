# Make it Compatible: Voxy

**Short summary (for the CurseForge "Summary" field):**
> The Voxy half of Make it Compatible — drop-in compatibility patches for Voxy. Clouds that follow Voxy's LOD distance and sit behind LOD terrain, a smoother LOD transition edge, Sable vehicles that stay visible over LOD terrain, and LittleTiles builds that render in the LOD instead of leaving holes. Each patch turns on only when the mods it bridges are installed.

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

## ⚙️ Options, done right

Every option lives in **Sodium's video settings** — fully compatible with **Reese's Sodium Options** — grouped into
pages ("Clouds × Voxy", "Sable", "Voxy LOD" — which also hosts the LittleTiles options) with the mod's icon,
tooltips, and live apply. Options for mods you don't have installed are greyed out with a note saying what they need.

## 📦 Requirements

- Minecraft **1.21.1** · **NeoForge 21.1.x** (NeoForge only)
- *Voxy × Simple Clouds*: **Voxy** + **Simple Clouds** (optionally **Iris** for the behind-LOD shader path).
- *Voxy LOD transition*: **Voxy**.
- *Sable render distance*: **Sable**.
- *Voxy × LittleTiles LODs*: **Voxy** + **LittleTiles**.
- **Sodium** optional but recommended (it hosts the options screen).

The mod itself only requires NeoForge + Minecraft — every bridged mod is optional.

## 🧩 Companion mods

The **Sable**-only compatibility patches (LittleTiles × Sable, Sable × Iris) live in **Make it Compatible: Sable**.
The Simple Clouds *improvements* live in **Better Simple Clouds**.

## 🙏 Credits

An **independent, unofficial** compatibility hub — not affiliated with or endorsed by any of the mods it patches.
All credit for the bridged mods goes to their authors: **Voxy** (Cortex/CaffeineMC), **Simple Clouds**
(nonamecrackers2), **Sable** (RyanHCode) and **LittleTiles** (CreativeMD).
