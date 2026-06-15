# ArtKit Tool Panel

## Goal

Add a compact tool selector panel to the ArtKit experience so painters can choose common tools without manually dragging utility items around. The first release must cover fill selection and brush thickness controls while keeping the existing dye page workflow familiar.

## Current Behavior

- When `FORCE_ART_KIT` is enabled and the player has `artmap.artkit`, mounting an easel replaces the player's storage inventory with ArtKit pages.
- Dye items fill the main ArtKit area. Utility tools are placed in fixed inventory slots.
- Painting behavior is determined by the item in the player's main hand.
- Fill uses the bucket in the main hand and reads a dye or sampled sponge color from the offhand.
- ArtKit pagination uses hidden item markers and is handled in `InventoryInteractListener`.

## User Experience

- The panel is part of ArtKit and appears only while the player is painting with ArtKit active.
- The default ArtKit layout stays close to the existing workflow: 18 dyes per page, existing tools, and a small open-panel button.
- The player opens the tool panel by clicking the open-panel button. The player closes it by clicking the same position after the panel is open.
- The open panel reserves the right edge and bottom row for compact controls. It intentionally reduces dye capacity to 16 per page only while open.
- Clicking a tool button selects that tool by placing the matching tool item into the player's currently selected hotbar slot.
- Clicking the brush-size control changes the current session's brush size. Left click increases size; right click decreases size.
- Fill selection puts the bucket in the main hand. While fill is selected, right-clicking a dye in ArtKit places that dye in the offhand as the fill color. Existing drag-to-hotbar/offhand workflows remain available.
- The selected brush size and open/closed panel state are per painting session and reset when a new session starts.
- Existing dye, page, save, and easel workflows remain available when the panel is closed.

## Panel Layout

Closed ArtKit storage slot layout:

- `9-26`: dye page items, 18 dyes per page.
- `27`: previous dye page when available.
- `28`: open tool panel.
- `29`: tint tool.
- `30`: shade tool.
- `31`: rotate tool.
- `32`: fill tool.
- `33`: eyedropper tool.
- `34`: save brush when enabled.
- `35`: next dye page when available.

Open ArtKit storage slot layout:

- `9-16` and `18-25`: dye page items, 16 dyes per page.
- `17`: selected tool/status display.
- `26`: brush size control. Left click increases size; right click decreases size.
- `27`: previous dye page when available.
- `28`: close tool panel.
- `29`: tint tool.
- `30`: shade tool.
- `31`: rotate tool.
- `32`: fill tool.
- `33`: eyedropper tool.
- `34`: save brush when enabled.
- `35`: next dye page when available.

The implementation must compute dye page size from panel state. Closing the panel restores 18 dyes per page; opening it uses 16 dyes per page and clamps the current page if the page count changes.

## Inventory Event Contract

- Panel marker items always cancel the click event before modifying the inventory.
- Panel actions are based on the clicked storage slot and marker key, not on mutable display names.
- Tool selection writes the selected tool to `player.getInventory().getHeldItemSlot()`.
- If the cursor already holds an item, panel clicks are cancelled without taking action to avoid item loss.
- Shift-click, number-key swap, drop, creative clone, and swap-offhand clicks on panel controls are cancelled without taking action.
- Drag events touching panel control slots are cancelled while the panel is open. The closed-state open-panel button is also protected.
- Normal dye item movement remains available, except right-clicking a dye while fill is selected sets the offhand fill color.
- The fill-color shortcut only runs with an empty cursor. It clones the clicked dye to the offhand and cancels the click event. If the cursor is not empty, the shortcut is a cancelled no-op.

## Brush Thickness

- Thickness applies to dye, tint, shade, and eyedropper painting strokes.
- Fill and rotate remain single-action tools and ignore brush size.
- Brush size is clamped to `1..5`.
- The implementation paints a bounded square footprint around each stroke pixel.
- The worst single event is a 128-pixel interpolated line at size 5, or about `128 * 25 = 3200` bounded pixel attempts before clipping/dedupe.
- The implementation must clip to canvas bounds and avoid repeated `List#contains` scans for thick strokes. Use a local visited grid or equivalent bounded dedupe for each stroke.
- Existing brush cooldown remains in force; synthetic tests should cover size clamps and thick line bounds.

## ShreddedPaper Safety

- ArtKit clicks are Bukkit inventory/player operations and must stay on the player's entity owner thread.
- No panel action should schedule synchronous chunk, world, block, or entity lookup.
- The only async work remains the existing fill-bucket worker, which operates on canvas pixel buffers and does not call Bukkit world APIs.
- Live deployment must use PlugMan reload, checksum proof, log proof, and PID continuity.

## Internationalization

- All panel labels and action feedback must be added to `Lang`, `lang.yml`, and all six `messages/<locale>.yml` catalogs.
- MiniMessage catalogs must keep Eartopia branding and subtle gradient style.
- Panel feedback should use the shared UI font's status/notice glyph where appropriate.
- User-controlled placeholders must be rendered through escaped EartopiaI18n placeholders.
- Legacy `lang.yml` fallback must include the same new keys to avoid reload warnings.

## Validation Plan

- Document review before implementation.
- `git diff --check`
- Targeted tests for brush-size bounds, panel marker handling, and catalog parity.
- `mvn -pl plugin -am clean package`
- ShreddedPaper runtime guard inventory.
- `scan-sync-world-access.sh . --fail-on-critical`
- One sub-agent implementation review covering owner-thread safety, i18n, TPS cost, and reload safety.
- Live PlugMan reload with log, checksum, `plugman info`, and PID proof.
