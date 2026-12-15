# LumenUI

Floating, clickable menus in the world, built from display entities. No resource pack, no client mod.

**Status: v0.1, rough first version.** Not tested on a server yet.

## What's in v0.1

- Main panel with tabs: **Home, Quests, Leaderboard, Settings**
- **Shop** (from the Home tile): categories, item cards, confirm pop-up
- **Quests** with progress bars and a Claim button, based on Bukkit statistics (`quests.yml`)
- **Leaderboard** with a top-3 podium (player heads) and ranked rows, from one statistic (`config.yml`)
- **Settings**: panel style only (Dark, Glass, Vanilla), saved per player
- Look-to-aim cursor, hover effect, left-click (or right-click) to press
- Works like Wrapped while open: the player can't walk, only look around; the world behind the menu is dimmed; taking damage or sneaking closes it
- Menus are only visible to the player who opened them
- Money: Vault if installed, otherwise LumenUI's own coins
- **Bedrock**: players joining through Geyser/Floodgate get the same screens as a normal chest menu

## Commands

| Command | What it does |
|---|---|
| `/lumenui` (`/menu`, `/lui`) | Open the main menu |
| `/lumenui open <home\|shop\|quests\|leaderboard\|settings>` | Open one screen |
| `/lumenui chest [screen]` | Open the chest version (what Bedrock players see) |
| `/lumenui close` | Close the menu (sneaking also closes it) |
| `/lumenui reload` | Reload configs (`lumenui.admin`) |

## Build

```
./gradlew build
```

The jar is in `build/libs/`. Needs Java 21 and a Paper 1.21+ server.

## How it works

1. The panel is placed about 3 blocks in front of the player, upright and facing them.
2. Backgrounds are text displays with an empty text and a coloured background, scaled to size. Text and item icons are text and item displays on top, each layer slightly closer to the player.
3. Every tick the player's look direction is intersected with the panel plane. That point is the cursor, and the button under it is highlighted.
4. A swing (left-click) or right-click presses the hovered button.

Only the Bukkit/Paper API is used (no NMS or packets), so the same jar should keep working on newer server versions.

## First test checklist

If something looks off in game, most of it can be tuned in `config.yml` under `advanced` without rebuilding:

- Backgrounds the wrong size or shifted: `bg-unit-x`, `bg-unit-y`
- Item icons too big or small: `item-unit`
- Text too big or small: `text-unit`
- Layers flickering into each other: raise `layer-gap`
- Panel too big or too close: `panel.scale`, `panel.distance`
