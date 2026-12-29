# Infinity Item Editor Reborn

An in-game item, data component and NBT editor for **Minecraft 26.3, 26.4 and 26.4.1 (Fabric, NeoForge and Forge)**: a port of
[Ruukas97's Infinity Item Editor / Creative Editor](https://github.com/Ruukas97/Creative-Editor) (Forge 1.16.5),
rebuilt for the modern data component system.

Press **U** with an item in hand to open the editor, **V** for the head collection, **B** to show barriers and markers (all can be changed in Controls).

## Features

- **Main editor:** name with color and format codes, item ID, count, damage, unbreakable, glint and rarity, with live NBT and tooltip panes.
- **Abilities:** every data component of the game in plain words, grouped by category: make any item edible, a totem, a glider, a weapon, a tool, a shield, fuel, a music disc… with one switch.
- **Friendly forms for every component:** toggles, dropdowns, sliders and pickers for IDs, tags, loot tables and dimensions instead of raw text. The raw SNBT editor is still there behind its button.
- **Enchantments:** any enchantment at any level, on any item.
- **Attributes:** any attribute, amount, operation and slot. Filters show which attributes affect players and which only affect mobs.
- **Player Attributes:** edit your own base values and modifiers. Changes go through the server's `/attribute` command, so they work wherever you're allowed to run it.
- **Potions, stew and entity effects.**
- **Armor trims, dye, banners and shields (with a pattern editor), fireworks** (with a live 3D preview and sound).
- **Spawn eggs and entities:** a mob picker, name, flags, health, max health, scale, effects, equipment, variants and full entity data.
- **Armor stand editor:** pose and equipment.
- **Sign editor:** signs open big, with colors, gradients, rainbow and undo while you type. Colors are sent as `&` codes. Fonts and long gradients don't fit in those, so in creative mode the sign is broken and placed again with the exact text. "Get as item" gives you the sign to place elsewhere.
- **Fonts** for item names, lore and signs, and for chat messages, nicknames and tags (Chat Style, the `Aa` button in chat): fonts made of special letters, such as runes, that everyone sees. Also the game's own fonts and those of mods and resource packs. In chat, those show for players who have this mod and the font; others see normal letters.
- **Bind Command** (with [TFM Admin Panel](https://github.com/xAstroBoy/TFM-Admin-Panel) installed): make an item run commands, or prefill them in chat, when you hit or use it. Save it on the item to share it with others, or only on your computer.
- **TF Admin Toolkit tab** (also needs TFM Admin Panel): over 140 ready-made tools for TotalFreedom admins, in sections: bans, unbans, restraining, looking into players, grief and rollback, lag and mobs, getting around, chat and spying, and fun. Shulker boxes hold a whole section, or a set for one situation such as a raid or a grief patrol.
- **Books, lore, tooltip flags and styles, containers, block state, block entity data, can-place-on and can-break.**
- **Tools:**
  - a head collection (Minecraft Heads API v2)
  - an item spawner
  - a tag explorer
  - an NBT tree and windowed NBT editor
  - external NBT files
  - saved items
  - copy and paste SNBT or `/give` commands
- **Creative tabs:** nearby blocks, loaded block entities, saved items, hidden items, presets, and the old "Update Aquatic" and "Village & Pillage" tabs. Armor trims, banners and fireworks have tabs too, off by default (the editor's own screens do the same).
- **Custom Mobs tab:** over 500 ready-made mobs: fighters and bosses in full gear, super OP versions with several lives, bosses with up to 64 lives, unfair ones that normal weapons can't hurt, invisible mobs of which only a skull or a sword shows, casters, friendly ones that hunt hostile mobs, mounts that bounce, drift or climb walls, sulfur cubes to play football with, pets, angry food, plants and household items, monsters, flying dishes, memes wearing heads, TotalFreedom's staff, and people to decorate with. They're in sections with a colored bar over each, and all are spawn eggs. Mobs with riders have their own section: click a spawner block with the egg, as an egg used on the ground gives only the mount. Each mob's description shows under its name in the world, for players with this mod. The Void tab starts with 21 villager and trader shops that sell their own silly items.
- **Creative inventory** (Minecraft 26.3, off by default). Turn it on under **Creative inventory** in the mod settings, in Minecraft's look (resource packs apply) or the editor's:
  - every tab at once, without pages: Minecraft's where they always are, the editor's and other mods' at the sides
  - a taller item grid and a search field on every tab
  - **Edit** and **Save** buttons for the item on the cursor or in your hand, and **U** over any item to edit it; you come back to the same tab, search and row
  - **Undo** for deleted items (the button or **Ctrl+Z**): they go back to their slot, and nothing is overwritten
  - **Delete** over an inventory slot deletes its item, **Shift+Delete** every item of that kind
  - only want the buttons? **Original + buttons** keeps Minecraft's own menu and adds Edit, Save, Undo, Lock and the delete slot to it
- **Slot locks:** Alt+click an inventory, armor or offhand slot to lock it. A locked slot's item can't be moved, swapped, dropped or deleted from an inventory screen until you unlock it.
- **Ctrl+Q** over any item in the creative inventory throws a stack of it into the world, also on tabs with a search field.
- **Inventory while riding:** the mount's screen gets a tab for your own or the creative inventory, and those get one back to the mount. On an untamed mount the inventory key opens yours directly.
- **Extras:**
  - container contents previewed in tooltips
  - a barrier and marker visibility toggle (**B**)
  - the heads of players in spectator mode while you are in another game mode (off by default, needs op)
  - colour codes in signs, books and world names
  - rainbow "Spectrum" shields
  - nameplates and capes

## Install

1. Install a mod loader for your Minecraft version: [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer with [Fabric API](https://modrinth.com/mod/fabric-api), [NeoForge](https://neoforged.net/) or [Forge](https://files.minecraftforge.net/).
2. Put the jar for your Minecraft version and loader from the [releases](https://github.com/xAstroBoy/Infinity-Item-Editor-Reborn/releases) into your `mods` folder.

It needs Java 25 and runs client-side only.

### Head collection (optional)

The head collection downloads from [minecraft-heads.com](https://minecraft-heads.com). No key ships with the mod.

1. Get your own API key there.
2. Start the game once, so the config file gets created.
3. Put the key in `config/infinityitemeditor.json`:

```json
"headApiKey": "your key here"
```

Once a category is downloaded it's cached, so it keeps working offline.

## Building

```sh
# Fabric 26.3 / 26.4 / 26.4.1
./gradlew build
./gradlew build -Pminecraft_version=26.4 -Pminecraft_dep=~26.4 -Pfabric_api_version=0.169.4+26.4 -Pversion=2.2.6+26.4-fabric
./gradlew build -Pminecraft_version=26.4.1 -Pminecraft_dep=~26.4.1 -Pfabric_api_version=0.170.1+26.4.1 -Pversion=2.2.6+26.4.1-fabric

# NeoForge 26.3 / 26.4 / 26.4.1
./gradlew -p neoforge jar
./gradlew -p neoforge jar -Pmc_version=26.4 -Pneoforge_version=26.4.0.34-beta
./gradlew -p neoforge jar -Pmc_version=26.4.1 -Pneoforge_version=26.4.1.7-beta

# Forge 26.3 / 26.4 / 26.4.1
./gradlew -p forge jar
./gradlew -p forge jar -Pmc_version=26.4 -Pforge_version=26.4-67.0.8
./gradlew -p forge jar -Pmc_version=26.4.1 -Pforge_version=26.4.1-68.0.2
```

The jars end up in `build/libs/`, `neoforge/build/libs/` and `forge/build/libs/`.

## License

GPL-3.0, like the original. Original mod by [Ruukas](https://github.com/Ruukas97); Fabric 26.3 port by [xAstroBoy](https://github.com/xAstroBoy).
