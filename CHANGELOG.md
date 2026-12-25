# Changelog

## 1.2.3

- **Fixed server lag while a big PackagedAuto craft runs.** AE2 asks each pattern input about every stored variant of its item on every dispatch, and the mod ran the full NBT and recipe check each time, even while the craft was only waiting for a machine. Each answer is now remembered for 100 ticks, so a `/reload` is still picked up.

## 1.2.2

- **New option: `ae2OwnPatterns`** in `config/packagedexactinputs.properties`, created on first start. Set it to `false` and restart to leave AE2's own processing, crafting and smithing patterns exact; the weak-NBT rule then only applies to PackagedAuto patterns. The default, `true`, keeps the current behaviour.

## 1.2.1

- **Fixed a crash when a Pattern Provider pushed a processing pattern with gaps or repeated inputs** ("Expected at least 1 of ae2:energy_cell when pushing pattern"). The plan took a stored item with extra NBT, such as a charged Energy Cell, but the push looked for the pattern's exact item and crashed the grid. The push now hands over the item the plan took, in the pattern's slot order.

## 1.2.0

- **The Encoder's NBT button is gone.** Crafters now always get your real items with their NBT, which was the button's default (green). Recipes that had been switched to red get the real items as well.

## 1.1.1

- **Recipes that carry data over now work with AE2 crafting patterns.** Some crafting recipes copy data from an input onto the result, such as the upgrades installed in a machine. The result is then the pattern's output plus extra NBT, and the plan said *Missing* for an upgraded machine that was sitting in storage.
  - The pattern accepts the stored item when the recipe makes the pattern's output, or that output with extra NBT. This also applies with *Allow Substitutions* on.
  - The Molecular Assembler hands out what the recipe really makes, so the upgrades are kept instead of wiped.
  - A crafting job counts a result that carries at least the NBT of the item it is waiting for, so the job finishes. This covers results from PackagedAuto crafters too.

## 1.1.0

- First public release.
