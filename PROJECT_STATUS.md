# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: 2026.12.3 is released for every loader and version; the independent code review and a playtest are still to do.
Spend: none

## Artwork
- [x] Food, drink, cheese, spice and tool sprites approved for building (w:4)
- [x] Block, tool and whisk concept art (w:2)
- [~] Block and cheese wheel models rebuilt from the concepts, seen in a test screenshot, unapproved in game (w:3)

## Foundation
- [x] Repository, pinned scaffold and Command Center entry (w:1)
- [x] Blocks, tools and foods registered with art (w:3)
- [x] Butcher block chopping and mixing: recipes, slicing, knife stroke (w:3)
- [x] Station menus, fuel, timed cooking and aging, cheese wheels, feast table, storage (w:5)
- [x] Food values, meal and drink buffs, grades, tipsiness and spoilage (w:5)
- [x] Plate, bowl and cup builder from any foods, with composed icon, name and buffs (w:3)
- [x] Easy recipes option, spice sources, trades and viewer hiding (w:3)

## First iteration
- [x] Feature code (w:5)
- [x] Station batch queue, and hopper and pipe import and export for every block with an inventory (w:2)
- [x] Headless self test passes locally (w:2)
- [x] Playthrough fixes: sliced food, recipes needing it, isometric block icons, food-only plates, counter tools including the mortar (w:3)
- [x] Casey has played it and approved it (w:1)
- [x] Play-test fixes of 2026-12-22 in code, checked in a hidden client: no z-fighting, wheel crack overlay, slicing only what recipes take, chopping with the player's own arm, knife and whisk held by the handle, mixing bowl recipes (w:3)
- [x] Second round of fixes, checked in a hidden client: spice rack and counter tool pictures no longer flicker, the knife is edge down when held, outlines and collision are one box per block (w:2)
- [ ] Casey has looked at those fixes in game (w:1)
- [x] Open stations show the items they hold (counter and its tools, butcher block, stove, oven, grill, smoker, still jar, aging rack, larder, feast table, spice rack), checked empty, part full and full in a hidden client; the barrel and ice box are shut (w:3)
- [ ] Casey has looked at the shown contents in game (w:1)
- [x] Smoker doors, eighteen storage places on the aging rack shown on all five shelves, harvest feast and butter kept off plates (w:2)
- [x] Cheese wheels look different with one, two and three quarters cut (w:1)
- [x] Sounds: our own clips, picked by Casey, for hand tools, cutting and working stations (w:2)

## Branding and listing
- [x] Banners, CurseForge description and listing kit (w:2)
- [x] Gallery pictures rendered with Diorama and captured in game, redone 2026-12-22 for stations that show their contents (w:2)
- [x] Gallery pictures uploaded to CurseForge and the first ones featured (w:1)
- [x] CurseForge project created and id recorded (w:1)
- [x] Wiki built (w:2)
- [x] Wiki live (w:1)

## Ports
- [x] NeoForge 26.1.2, 26.2, 26.3 and 26.4 pass the self test (w:4)
- [ ] The new NeoForge builds seen on a real client, item icons above all (w:2)
- [x] Forge and Fabric on 26.x: all 12 builds pass the self test (w:5)
- [x] Forge and Fabric builds on Barely Core 2026.12.30, the two Core workarounds removed (w:1)
- [x] 1.21.1 and 1.20.1 on NeoForge, Forge and Fabric (w:5)
- [~] Recipe viewers, Jade, SMWTI and scripting on 1.20.1 and 1.21.1: compiled, server side run; viewer pages not seen in game (w:3)
- [x] Ports released in 2026.12.3: GitHub (Latest), our Maven, CurseForge uploads (waiting for approval) (w:2)

## Testing and release
- [x] Shared CI installed and green (w:1)
- [~] Recipe viewer and SMWTI integrations: every station page, the Mixing Bowl pages and the Easy Recipes option seen in BEI and JEI in a hidden client; REI not seen in game; no EMI build for 26.3 (w:3)
- [x] ModJS global: every documented call, event and recipe hook passes with ModJS on a real server (`scripts/modjs_test.py`); datapack JSON for KubeJS (no 26.3 build) (w:3)
- [~] First release on CurseForge: uploaded, waiting for approval (w:1)
- [x] Jade lines and a KubeJS bridge, checked with and without Jade; KubeJS has no 26.3 build (w:2)
- [ ] Release 2026.12.2 with Jade and KubeJS, with its description and wiki updates (w:1)
