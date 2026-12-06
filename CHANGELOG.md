# Changelog

## 1.1.2

- **The tooltip of AE2's "+" button in JEI no longer overlaps another tooltip.** On a recipe page, AE2's "+" button for encoding a pattern drew its *Encode pattern* hint itself, at the mouse, while JEI drew the button's tooltip at the same spot. The hint now goes into JEI's own tooltip, so there is one box and JEI keeps it on screen. Client side only, and only with AE2 and JEI installed.

## 1.1.1

- **Recipes that carry data over now work with AE2 crafting patterns.** Some crafting recipes copy data from an input onto the result, such as the upgrades installed in a machine. The result is then the pattern's output plus extra NBT, and the plan said *Missing* for an upgraded machine that was sitting in storage.
  - The pattern accepts the stored item when the recipe makes the pattern's output, or that output with extra NBT. This also applies with *Allow Substitutions* on.
  - The Molecular Assembler hands out what the recipe really makes, so the upgrades are kept instead of wiped.
  - A crafting job counts a result that carries at least the NBT of the item it is waiting for, so the job finishes. This covers results from PackagedAuto crafters too.

## 1.1.0

- First public release.
