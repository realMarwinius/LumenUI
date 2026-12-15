# LumenUI

In-game menus that open as a real GUI screen (Minecraft dialogs), with a mouse cursor and the world blurred behind them. No client mod needed.

**Status: v0.2, rough.** Needs Paper 1.21.8+ (Java 21).

## Which menu a player gets

| Player | Menu |
|---|---|
| Java, 1.21.6 or newer | Dialog screen (plain vanilla look for now) |
| Java, older than 1.21.6 (via ViaVersion) | Chest menu with the same screens |
| Bedrock (Geyser/Floodgate) | Dialog, shown by Geyser as a Bedrock form (`bedrock.mode`) |

Set `menu-type: FLOATING` to use the floating display-entity menu instead.

## Resource pack

The plugin offers players the LumenUI pack when they join. With it, menus get icons, a LUMEN banner, coloured bars and styled buttons, in the colours of their panel style. Without it (declined, failed, Bedrock) they keep the plain look.

- The pack is built from `src/main/pack` and uploaded by GitHub Actions on every push to `main`:
  `https://github.com/realMarwinius/LumenUI/releases/download/pack/LumenUI-pack.zip`
- **The repo must be public**, otherwise players (and the plugin) can't download it.
- Change the art with `python3 tools/pack_art.py` (needs Pillow).
- The pack restyles every button in the game (pause menu too) while players are on the server.

## Screens

- Main panel with tabs: **Home, Quests, Leaderboard, Settings**
- **Shop** (from the Home tile): categories, item cards, confirm pop-up
- **Quests** with progress bars and a Claim button, based on Bukkit statistics (`quests.yml`)
- **Leaderboard** with a top-3 podium (player heads) and ranked rows, from one statistic (`config.yml`)
- **Settings**: panel style only (Dark, Glass, Vanilla), saved per player
- Money: Vault if installed, otherwise LumenUI's own coins

## Commands

| Command | What it does |
|---|---|
| `/lumenui` (`/menu`, `/lui`) | Open the main menu |
| `/lumenui open <home\|shop\|quests\|leaderboard\|settings>` | Open one screen |
| `/lumenui chest [screen]` | Open the chest version (what old clients see) |
| `/lumenui close` | Close the floating menu |
| `/lumenui reload` | Reload configs (`lumenui.admin`) |

## Build

```
./gradlew build
```

The jar is in `build/libs/`, or download it from the latest run in the Actions tab.

## How the floating menu works (menu-type: FLOATING)

1. The panel is placed about 3 blocks in front of the player, upright and facing them.
2. Backgrounds are text displays with an empty text and a coloured background, scaled to size. Text and item icons are text and item displays on top, each layer slightly closer to the player.
3. Every tick the player's look direction is intersected with the panel plane. That point is the cursor, and the button under it is highlighted.
4. A swing (left-click) or right-click presses the hovered button.

Only the Bukkit/Paper API is used (no NMS or packets), so the same jar should keep working on newer server versions.

## Floating menu tuning

If something looks off in game, most of it can be tuned in `config.yml` under `advanced` without rebuilding:

- Backgrounds the wrong size or shifted: `bg-unit-x`, `bg-unit-y`
- Item icons too big or small: `item-unit`
- Text too big or small: `text-unit`
- Layers flickering into each other: raise `layer-gap`
- Panel too big or too close: `panel.scale`, `panel.distance`
