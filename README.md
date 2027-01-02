# Poopsmith

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/poopsmith"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

Everything that eats, poops.

![A paddock that has been lived in: a mat of piles spreading across it, and the herd that left them](screenshots/paddock.jpg)

## What this mod does

Animals drop layers on their own daily schedule, players carry a digestive tract, villagers use the privy if the village built one, bats pay their way in guano, and the poop rots down into fertiliser. It is a nutrient cycle with a punchline, and the punchline is load-bearing: the reason to shovel the street is that the shovelling is worth something.

## The few things worth knowing

- **Piles stack like snow**, one to eight layers, and a busy spot spreads into a wide field rather than growing a tower. A pile has no collision at any depth. Shovel is the right tool.
- **Layers rot away**, a layer at a time, and a rotting layer feeds the ground below it. An animal standing in a crop when it goes leaves no pile: the crop gets a bonemeal's growth on the spot.
- **Poop with a keybind** (default `G`) or `/poop`, once the bar is at 20 or more, or involuntarily at 100. Sneak while pooping to aim it one block behind you. Sitting, it goes down through the seat.
- **Villagers use the latrine** if the village built one, and fall back to the street if not.
- **Bats drop guano.** Eating guano cures active diarrhea on the spot, and 1 guano + 1 charcoal + 1 sulfur makes 5 gunpowder.

## Learn more

- [Piles](docs/piles.md): how piles stack, spread and pack into poop blocks, the flies, and reading a trail with Block Tip.
- [Who goes, and where](docs/who-goes.md): every animal's schedule, water animals, and llamas' communal spot.
- [Shovelling it](docs/shovelling.md): the Pooper Scooper enchantment, rot, feeding crops, and muck that sows bare farmland.
- [The poop item](docs/poop-item.md): throwing it, the poop block, composting, and dropping one off a ledge.
- [The digestive tract](docs/digestive-tract.md): the bar, diarrhea, the poop key, aiming behind you, and bed accidents.
- [Village latrines](docs/villages.md): the privy hut, the compost pit rule, latrine quests, and the poopsmith.
- [The guano economy](docs/guano.md): guano, the bat box, gunpowder, and dung fuel.

## For server owners

### Pandorical

Poopsmith goes on the server only, beside [Fabric API](https://modrinth.com/mod/fabric-api), and **[Pandorical](https://github.com/fatlard1993/pandorical) is required there and on every player's client**: the piles, blocks and items are new to the game, and a client without Pandorical has no entry for them. Pandorical also draws the digestive bar and carries the poop key, so no Poopsmith jar is needed on a client.

### Demo

The mod ships a PvP Dimensions demo to try it in: survival with PvP off, a Pooper Scooper III shovel, raw beef and a field to grow in the starting kit.

### Development

Installing and the map of the source are in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
