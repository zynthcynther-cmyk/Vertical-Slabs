# VerticalSlabs

A Paper plugin for **Minecraft 26.3** (Paper 26.3, Java 25) that adds a vertical version of every slab in the game.

## Building the jar on GitHub

1. Create a new GitHub repository and push this folder to it (the `main` or `master` branch).
2. Open the **Actions** tab. The **Build** workflow (`.github/workflows/build.yml`) runs on every push. You can also start it by hand with **Run workflow**.
3. When it finishes, open the run and download the **VerticalSlabs** artifact. It contains `VerticalSlabs-1.0.0.jar`.
4. Put the jar in your server's `plugins/` folder and restart.

If you push a tag like `v1.0.0`, the jar is also attached to a GitHub release.

To build locally you need JDK 25: `./gradlew build` (the jar ends up in `build/libs/`).

## Using it

| Command | What it does |
|---|---|
| `/vslab` or `/vslab menu` | Opens a paged menu with every vertical slab (creative mode only by default) |
| `/vslab give <player> <slab> [amount]` | Gives vertical slabs, e.g. `/vslab give Steve oak_slab 64` |

Aliases: `/verticalslab`, `/vslabs`.

Permissions: `verticalslabs.give` (op), `verticalslabs.menu` (everyone), `verticalslabs.menu.anygamemode` (op).
Set `menu-creative-only: false` in `plugins/VerticalSlabs/config.yml` to let survival players open the menu.

Vertical slab items are normal slab items with an enchantment glint and a "Vertical ..." name.

### Placing

- Click the **side** of a block: the slab sits against that block.
- Click the **top or bottom** of a block: the slab goes in the half of the block you clicked.
- Break it with a left click. Survival players get the item back, creative players don't.

## How it works (and its limits)

The plugin runs on a vanilla client with no resource pack, so a placed vertical slab is built from three parts in one block cell:
a barrier block (collision and something to build against), a half-width block display (what you see), and a small marker entity that remembers which slab it is.
The data lives on the entities, so nothing extra is saved and slabs survive restarts.

- **Creative inventory tabs can't be extended by a plugin.** The client owns those tabs, so the plugin gives you `/vslab menu` instead.
- Collision and the selection outline are a full block, not a half block.
- Slabs are not waterloggable and two vertical slabs can't share one block.
- Removing the barrier with other tools (WorldEdit, `/setblock`) leaves the display behind.
- This was written against the Paper 26.3 API without being able to compile it on my side, so the first GitHub build is the real test.
