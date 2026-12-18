# Piles

Piles stack like snow, one to eight layers, as poop accumulates. The first two layers render as chunky piles rather than flat sheets, and a third packs them down into a sheet no taller. That is all a loose heap takes: a fourth deposit slides to one of the eight tiles around it instead, so a busy spot spreads into a wide field rather than growing a tower. Only once every tile it could roll to is at three does the patch climb, a layer at a time on whichever pile is lowest, so it thickens as a mat. Natural accumulation stops at the full 8 layers, and where the pile is held in, by walls on all four sides (a latrine pit, a fenced corner, a hole you dug) or a poop block underneath, the ninth deposit packs it into a poop block: nine poop to a block, the same nine it crafts from. Shovel is the right tool; mining drops one poop item per layer.

**Nothing you can trip over.** A pile has no collision at any depth, so a herd cannot wall itself into a corner of its own pen, and a path through a field stays a path.

**Bigger animals leave more, and sooner.** How much and how often comes from the space the animal takes up: width squared by height, vanilla's own reckoning, and the same test farmland already uses to decide who is heavy enough to trample it. A rabbit is 0.08 and waits twice as long as usual; a cow is 1.1 and sets the pace; a horse is 3.1 and comes round a little sooner; a camel is 6.9 and leaves two layers when it goes. A modded moose sorts itself the same way.

## Flies

A loose pile of one to three layers draws a few near-black specks zig-zagging over it in short darting legs, close up and during daylight hours only. Put any block on top, or stack it past three layers, and they stop. Guano attracts none, so a roost stays quiet.

## Reading a pile

With [block-tip](https://github.com/fatlard1993/block-tip) installed, a pile of one to three layers names what left it and how cold the trail has gone: `Cow, fresh, north`, then `warm`, then `soft`, then just `Old`. A hundred seconds a band, so a pile that still talks is a quarter of a day old at most. The kind only, never the individual. The heading is the way it was facing as it went and only the first two bands carry it: cold sign keeps its maker, not its direction. A pile two different animals have been at reads Old at any age. A stack taller than a loose heap says nothing at all: it is a heap somebody built, not a trail somebody left, so the piles that talk are exactly the wild ones out in the street and a latrine keeps its users anonymous. None of it is written to disk: a restart forgets every trail.
