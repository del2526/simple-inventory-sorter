# Simple Inventory Sorter

A lightweight NeoForge mod for Minecraft 1.21.1 that adds sort buttons to inventories and containers, in the style of Inventory Tweaks.

## Features

- Three small buttons at the top right of containers and your inventory
  - **Sort**: merges stacks and sorts items in creative tab order
  - **Sort into Columns**: gives each kind of item its own column
  - **Sort into Rows**: gives each kind of item its own row
- Works with chests, large chests, barrels, shulker boxes, ender chests, your own inventory, and chest-like storage from other mods
- Named and enchanted items come first among items of the same kind
- The hotbar, armor and offhand slots are never touched, and special slots (furnace fuel and output, horse saddle, etc.) are left alone
- Optional key bindings for all three actions (unbound by default); a key sorts the side under the mouse cursor
- In-game settings screen (Mods → Simple Inventory Sorter → Config)

## Server and client

- **Installed on both sides**: sorting is done by the server.
- **Client only** (the server does not have the mod): sorting works like Inventory Tweaks, by simulating inventory clicks. It is skipped while you are holding an item on the cursor or when a container holds a bundle.
- **Server only**: players without the mod can still join.

Singleplayer only needs the client installation.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.1 or newer

## Configuration

Use the settings screen or edit `config/simple_inventory_sorter-client.toml`.

- Show or hide each button
- Show buttons for your own inventory while a container is open
- Button position offsets (for all screens and per screen)
- Disabled screens (no buttons and no key bindings)
- Forced screens (buttons on storage that is not detected automatically)

Screens are identified by their menu type ID, for example `minecraft:generic_9x3` (chest, barrel, ender chest), `minecraft:generic_9x6` (large chest) or `minecraft:shulker_box`. The player inventory is `minecraft:inventory`.

## Building

Requires JDK 21.

```
./gradlew build
```

The mod jar is written to `build/libs/`.

## Credits

Inspired by [Inventory Tweaks](https://github.com/Inventory-Tweaks/inventory-tweaks).

## License

[MIT](LICENSE)
