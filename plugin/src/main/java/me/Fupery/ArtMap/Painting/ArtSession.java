package me.Fupery.ArtMap.Painting;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.EartopiaRecordCoverItem;
import me.Fupery.ArtMap.api.Colour.ArtDye;
import me.Fupery.ArtMap.api.Colour.DyeType;
import me.Fupery.ArtMap.api.Colour.Palette;
import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.Easel.Easel;
import me.Fupery.ArtMap.Event.PlayerMountEaselEvent;
import me.Fupery.ArtMap.IO.Database.Map;
import me.Fupery.ArtMap.Painting.Brushes.Dropper;
import me.Fupery.ArtMap.Painting.Brushes.Dye;
import me.Fupery.ArtMap.Painting.Brushes.Fill;
import me.Fupery.ArtMap.Painting.Brushes.Flip;
import me.Fupery.ArtMap.Recipe.ArtItem;
import me.Fupery.ArtMap.Recipe.ArtMaterial;
import me.Fupery.ArtMap.Utils.ItemUtils;
import me.Fupery.ArtMap.api.Painting.IArtSession;

public class ArtSession implements IArtSession {
    public static final String ARTKIT_BACK_KEY = "artkit_back";
    public static final String ARTKIT_NEXT_KEY = "artkit_next";
    public static final String LEGACY_ARTKIT_BACK_KEY = "Artkit:Back";
    public static final String LEGACY_ARTKIT_NEXT_KEY = "Artkit:Next";
    public static final String ARTKIT_PANEL_OPEN_KEY = "artkit_panel_open";
    public static final String ARTKIT_PANEL_CLOSE_KEY = "artkit_panel_close";
    public static final String ARTKIT_PANEL_STATUS_KEY = "artkit_panel_status";
    public static final String ARTKIT_BRUSH_SIZE_KEY = "artkit_brush_size";
    public static final String ARTKIT_TOOL_TINT_KEY = "artkit_tool_tint";
    public static final String ARTKIT_TOOL_SHADE_KEY = "artkit_tool_shade";
    public static final String ARTKIT_TOOL_ROTATE_KEY = "artkit_tool_rotate";
    public static final String ARTKIT_TOOL_FILL_KEY = "artkit_tool_fill";
    public static final String ARTKIT_TOOL_DROPPER_KEY = "artkit_tool_dropper";
    public static final String ARTKIT_TOOL_SAVE_KEY = "artkit_tool_save";
    private static final int CLOSED_DYES_PER_PAGE = 18;
    private static final int OPEN_DYES_PER_PAGE = 16;
    private static final int[] CLOSED_DYE_SLOTS = {
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26
    };
    private static final int[] OPEN_DYE_SLOTS = {
            9, 10, 11, 12, 13, 14, 15, 16,
            18, 19, 20, 21, 22, 23, 24, 25
    };
    private static final String[] ARTKIT_CONTROL_KEYS = {
            ARTKIT_BACK_KEY, LEGACY_ARTKIT_BACK_KEY, ARTKIT_NEXT_KEY, LEGACY_ARTKIT_NEXT_KEY,
            ARTKIT_PANEL_OPEN_KEY, ARTKIT_PANEL_CLOSE_KEY, ARTKIT_PANEL_STATUS_KEY, ARTKIT_BRUSH_SIZE_KEY,
            ARTKIT_TOOL_TINT_KEY, ARTKIT_TOOL_SHADE_KEY, ARTKIT_TOOL_ROTATE_KEY, ARTKIT_TOOL_FILL_KEY,
            ARTKIT_TOOL_DROPPER_KEY, ARTKIT_TOOL_SAVE_KEY
    };

    private final CanvasRenderer canvas;
    private final Brush DYE;
    private final Brush FILL;
    private final Brush FLIP;
    private final Brush DROPPER;
    private final Easel easel;
    private final Map map;
    private final boolean recordCoverSession;
    private final ItemStack recordCoverItem;
    private Brush currentBrush;
    private long lastStroke;
    private ItemStack[] inventory;
    private static final HashMap<UUID, ItemStack[]> artkitHotbars = new HashMap<>();

    private boolean active = false;
    private boolean dirty = true;
    private int artkitPage = 0;
    private boolean toolPanelOpen = false;
    private int brushSize = Brush.MIN_BRUSH_SIZE;
    private ArtKitTool selectedTool = null;

    ArtSession(Player player, Easel easel, Map map, int yawOffset) {
        this(player, easel, map, yawOffset, null);
    }

    ArtSession(Player player, Easel easel, Map map, int yawOffset, ItemStack recordCoverItem) {
        this.easel = easel;
        this.recordCoverSession = recordCoverItem != null;
        this.recordCoverItem = recordCoverItem == null ? null : EartopiaRecordCoverItem.prepareForPainting(recordCoverItem);
        canvas = new CanvasRenderer(map, yawOffset, recordCoverSession);
        currentBrush = null;
        lastStroke = System.currentTimeMillis();
        DYE = new Dye(canvas, player);
        DROPPER = new Dropper(canvas, player);
        FILL = new Fill(canvas, player, (Dropper) DROPPER);
        FLIP = new Flip(canvas, player);
        this.map = map;
        applyBrushSize();
    }

    public boolean start(Player player) throws SQLException, IOException {
        PlayerMountEaselEvent event = new PlayerMountEaselEvent(player, easel);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        boolean seated = easel.seatUser(player);
        if (!seated) {
            return false;
        }

        // Run tasks
        try {
            ArtMap.instance().getArtDatabase().restoreMap(map, true, false);
            ArtMap.instance().getScheduler().SYNC.runLater(() -> {
                if (player.getVehicle() != null)
                    Lang.ActionBar.PAINTING.send(player);
            }, 30);
            if (ArtMap.instance().getConfiguration().FORCE_ART_KIT && player.hasPermission("artmap.artkit")) {
                addKit(player);
            }
            map.setRenderer(canvas);
            persistMap(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Lang.GENERIC_ERROR.send(player);
            ArtMap.instance().getLogger().log(Level.SEVERE, "Error restoring painting on easel.", e);
            event.setCancelled(true);
            return false;
        }
        return true;
    }

    void paint(ItemStack brush, Brush.BrushAction action) {
        dirty = true;
        if (currentBrush == null || !currentBrush.checkMaterial(brush)) {
            if (currentBrush != null)
                currentBrush.clean();
            currentBrush = getBrushType(brush);
        }
        if (currentBrush == null || canvas.isOffCanvas())
            return;

        long currentTime = System.currentTimeMillis();
        long strokeTime = currentTime - lastStroke;
        if (strokeTime > currentBrush.getCooldown()) {
            currentBrush.paint(action, brush, strokeTime);
        }
        lastStroke = System.currentTimeMillis();
    }

    private Brush getBrushType(ItemStack item) {
        for (Brush brush : new Brush[] { DYE, FILL, FLIP, DROPPER }) {
            if (brush.checkMaterial(item)) {
                return brush;
            }
        }
        return null;
    }

    public void updatePosition(float yaw, float pitch) {
        canvas.setYaw(yaw);
        canvas.setPitch(pitch);
    }

	private void addKit(Player player) {
        PlayerInventory pInv = player.getInventory();
        this.inventory = pInv.getContents();
        this.artkitPage = 0;
        this.toolPanelOpen = false;
        this.brushSize = Brush.MIN_BRUSH_SIZE;
        this.selectedTool = null;
        applyBrushSize();
        pInv.setStorageContents(this.getArtKit(player, 0));
        // restore hotbar
        if (artkitHotbars.containsKey(player.getUniqueId())) {
            ItemStack[] hotbar = artkitHotbars.get(player.getUniqueId());
            for (int i = 0; i < 9; i++) {
                player.getInventory().setItem(i, hotbar[i]);
            }
            player.getInventory().setItemInOffHand(hotbar[9]);
        }
		else {
            player.getInventory().setItemInOffHand(null);
		}
    }

    public void nextKitPage(Player player) {
        if (this.artkitPage < this.numPages()-1) {
            this.artkitPage++;
            this.updateKitPage(player);
        }
    }

    public void prevKitPage(Player player) {
        if (this.artkitPage > 0) {
            this.artkitPage--;
            this.updateKitPage(player);
        }
    }

    /*
     * Set the contents of the inventory without replacing the hotkey bar.
     */
    private void updateKitPage(Player player) {
        ItemStack[] kit = this.getArtKit(player, this.artkitPage);
        ItemStack[] current = player.getInventory().getStorageContents();
        System.arraycopy(current, 0, kit, 0, 9);
        player.getInventory().setStorageContents(kit);
    }

    public boolean removeKit(Player player) {
        if (inventory == null) {
            return false;
        }
        // save hotbar + offhand
        ItemStack[] hotbar = new ItemStack[10];
        for (int i = 0; i < 9; i++) {
            hotbar[i] = player.getInventory().getItem(i);
        }
        hotbar[9] = player.getInventory().getItemInOffHand();
        artkitHotbars.put(player.getUniqueId(), hotbar);
        // clear item on cursor
        player.getOpenInventory().setCursor(null);
        
        player.getInventory().setContents(inventory);
        inventory = null;
        return true;
    }

    /**
     * Clear a players hotbar save. For instance on logout.
     * 
     * @param player The player to remove.
     */
    public static void clearHotbar(Player player) {
        artkitHotbars.remove(player.getUniqueId());
    }

    /**
     * @return True if the artsession has the artkit in use.
     */
    public boolean isInArtKit() {
        return this.inventory != null;
    }

    public boolean isToolPanelOpen() {
        return toolPanelOpen;
    }

    public boolean isPanelControlSlot(int slot) {
        if (!toolPanelOpen) {
            return slot == 28;
        }
        switch (slot) {
            case 17:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
                return true;
            default:
                return false;
        }
    }

    public Easel getEasel() {
        return easel;
    }

    public boolean isRecordCoverSession() {
        return recordCoverSession;
    }

    public void end(Player player) throws SQLException, IOException {
        try {
            //player.leaveVehicle();
            if (recordCoverSession) {
                ItemStack finished = finishRecordCoverOnEasel(player);
                finishRecordCoverForPlayer(player, finished);
            } else {
				player.teleport(player.getLocation().add(0, 0.25, 0 ));
                removeKit(player);
                easel.removeUser();
                canvas.stop();
                persistMap(true);
            }
            active = false;
        } catch (Exception e) {
            Lang.GENERIC_ERROR.send(player);
            ArtMap.instance().getLogger().log(Level.SEVERE, "Error saving painting on easel.", e);
        }
        // todo map renderer getting killed after save
    }

    public void finishSavedArtworkOnEasel() {
        easel.removeUser();
        canvas.stop();
        dirty = false;
        active = false;
    }

    public void finishSavedArtworkForPlayer(Player player) {
        player.teleport(player.getLocation().add(0, 0.25, 0));
        removeKit(player);
    }

    public ItemStack finishRecordCoverOnEasel(Player player) throws SQLException, IOException, NoSuchFieldException,
            IllegalAccessException {
        byte[] mapData = canvas.getMap();
        ItemStack finished = recordCoverItem == null ? null : EartopiaRecordCoverItem.withCover(
                recordCoverItem,
                mapData,
                Lang.RECORD_COVER_PICTURE_INCLUDED_LORE.component(player)
        );
        try {
            ArtMap.instance().getArtDatabase().deleteInProgressArt(this.map);
        } catch (Exception ignored) {
            // The temporary map is best-effort cleanup only; the record item holds the durable cover.
        }
        easel.removeUser();
        easel.setItem(new ItemStack(Material.AIR));
        canvas.stop();
        dirty = false;
        active = false;
        return finished;
    }

    public void finishRecordCoverForPlayer(Player player, ItemStack finished) {
        player.teleport(player.getLocation().add(0, 0.25, 0));
        removeKit(player);
        if (finished != null) {
            ItemUtils.giveItem(player, finished);
            Lang.RECORD_COVER_SAVED.send(player);
        }
    }

    public void persistMap(boolean resetRenderer) throws SQLException, IOException, NoSuchFieldException,
            IllegalAccessException {
        if (!dirty) return; //no caching required
        byte[] mapData = canvas.getMap();
        map.setMap(mapData, resetRenderer);
        ArtMap.instance().getArtDatabase().saveInProgressArt(this.map, mapData);
        dirty = false;
    }

    public boolean isActive() {
        return active;
    }

    void setActive(boolean active) {
        this.active = active;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    void sendMap(Player player) {
        if (dirty) map.update(player);
    }

    /**
     * Clear the current map on the easel.
     * 
     * @throws NoSuchFieldException
     * @throws IllegalAccessException
     * @throws IOException
     * @throws SQLException
     */
    public void clearMap() throws NoSuchFieldException, IllegalAccessException, SQLException, IOException {
        canvas.clear();
        this.persistMap(true);
       //map.clear();
    }

    /**
     * Check if the last brush stroke is within the specified amount of time.
     * 
     * @param time The count of the time measurement.
     * @param unit The unit of the time measurement. ex: TimeInit.SECONDS
     * @return True if the last brush stroke is within the specified time.
     */
    public boolean lastPaintActionWithin(int time, TimeUnit unit) {
        return System.currentTimeMillis() < unit.toMillis(time) + lastStroke;
    }

    /* Artkit */

    private int numPages() {
        int numDyes = ArtMap.instance().getDyePalette().getDyes(DyeType.DYE).length;
        return Math.max(1, (int) Math.ceil(numDyes / (double) dyesPerPage()));
    }

	// 27 inv slots + 9 hotbar slots = 36 slots
	private ItemStack[] getArtKit(Player player, int page) {
        this.artkitPage = Math.max(0, Math.min(page, numPages() - 1));
        Palette palette = ArtMap.instance().getDyePalette();
        ArtDye[] dyes = palette.getDyes(DyeType.DYE);
        int[] dyeSlots = toolPanelOpen ? OPEN_DYE_SLOTS : CLOSED_DYE_SLOTS;
        ItemStack[] itemStack = new ItemStack[36];
        for (int i = 0; i < itemStack.length; i++) {
            itemStack[i] = new ItemStack(Material.AIR);
        }

        for (int j = 0; j < dyeSlots.length; j++) {
            int dyeIndex = (this.artkitPage * dyesPerPage()) + j;
            if (dyeIndex >= dyes.length) {
                break;
            }
            itemStack[dyeSlots[j]] = ItemUtils.addKey(dyes[dyeIndex].toItem(), ArtItem.KIT_KEY);
        }

        if (this.artkitPage != 0) {
            itemStack[27] = makeButton(Material.MAGENTA_GLAZED_TERRACOTTA, Lang.ARTKIT_PREV.get(player), ARTKIT_BACK_KEY);
        }
        if (this.artkitPage < numPages() - 1) {
            itemStack[35] = makeButton(Material.MAGENTA_GLAZED_TERRACOTTA, Lang.ARTKIT_NEXT.get(player), ARTKIT_NEXT_KEY);
        }

        itemStack[28] = makeButton(Material.LIME_GLAZED_TERRACOTTA,
                (toolPanelOpen ? Lang.ARTKIT_PANEL_CLOSE : Lang.ARTKIT_PANEL_OPEN).get(player),
                toolPanelOpen ? ARTKIT_PANEL_CLOSE_KEY : ARTKIT_PANEL_OPEN_KEY);
        itemStack[29] = makeToolSlot(player, ArtKitTool.TINT);
        itemStack[30] = makeToolSlot(player, ArtKitTool.SHADE);
        itemStack[31] = makeToolSlot(player, ArtKitTool.ROTATE);
        itemStack[32] = makeToolSlot(player, ArtKitTool.FILL);
        itemStack[33] = makeToolSlot(player, ArtKitTool.DROPPER);
        if (!ArtMap.instance().getConfiguration().DISABLE_PAINTBRUSH) {
            itemStack[34] = makeToolSlot(player, ArtKitTool.SAVE);
        }
        if (toolPanelOpen) {
            itemStack[17] = makeButton(Material.NAME_TAG, selectedToolStatus(player), ARTKIT_PANEL_STATUS_KEY);
            itemStack[26] = makeButton(Material.REDSTONE, Lang.ARTKIT_BRUSH_SIZE.format(player, brushSize),
                    ARTKIT_BRUSH_SIZE_KEY);
        }

        return itemStack;
	    }

    public boolean handleArtKitClick(Player player, ItemStack itemStack, int slot, ClickType click, ItemStack cursor) {
        if (!isInArtKit()) {
            return false;
        }
        if (itemStack == null || itemStack.getType() == Material.AIR) {
            return false;
        }

        if (isArtKitControl(itemStack)) {
            if (!isExpectedArtKitControlSlot(itemStack, slot)) {
                return true;
            }
            if (!isSimpleClick(click) || !isEmpty(cursor)) {
                return true;
            }
            if (hasAnyArtKitKey(itemStack, ARTKIT_NEXT_KEY, LEGACY_ARTKIT_NEXT_KEY)) {
                nextKitPage(player);
                return true;
            }
            if (hasAnyArtKitKey(itemStack, ARTKIT_BACK_KEY, LEGACY_ARTKIT_BACK_KEY)) {
                prevKitPage(player);
                return true;
            }
            if (ItemUtils.hasKey(itemStack, ARTKIT_PANEL_OPEN_KEY)) {
                setToolPanelOpen(player, true);
                Lang.ARTKIT_PANEL_OPENED.send(player);
                return true;
            }
            if (ItemUtils.hasKey(itemStack, ARTKIT_PANEL_CLOSE_KEY)) {
                setToolPanelOpen(player, false);
                Lang.ARTKIT_PANEL_CLOSED.send(player);
                return true;
            }
            if (ItemUtils.hasKey(itemStack, ARTKIT_BRUSH_SIZE_KEY)) {
                if (click.isLeftClick()) {
                    setBrushSize(player, brushSize + 1);
                } else if (click.isRightClick()) {
                    setBrushSize(player, brushSize - 1);
                }
                return true;
            }

            ArtKitTool clickedTool = ArtKitTool.fromMarker(itemStack);
            if (clickedTool != null) {
                selectTool(player, clickedTool);
            }
            return true;
        }

        if (isFillDyeShortcut(itemStack, click)) {
            if (!isEmpty(cursor)) {
                return true;
            }
            ItemStack dye = itemStack.clone();
            dye.setAmount(1);
            player.getInventory().setItemInOffHand(dye);
            Lang.ARTKIT_FILL_COLOR_SELECTED.send(player);
            return true;
        }

        return false;
    }

    public static boolean isArtKitControl(ItemStack itemStack) {
        return hasAnyArtKitKey(itemStack, ARTKIT_CONTROL_KEYS);
    }

    private int dyesPerPage() {
        return toolPanelOpen ? OPEN_DYES_PER_PAGE : CLOSED_DYES_PER_PAGE;
    }

    private ItemStack makeToolSlot(Player player, ArtKitTool tool) {
        return toolPanelOpen ? makeToolButton(player, tool) : makeToolItem(player, tool);
    }

    private ItemStack makeToolButton(Player player, ArtKitTool tool) {
        return ItemUtils.addKey(makeToolItem(player, tool), tool.markerKey);
    }

    private ItemStack makeToolItem(Player player, ArtKitTool tool) {
        ItemStack item = tool.material.getItem();
        localizeItemName(player, item, tool.nameKey);
        return item;
    }

    private ItemStack makeButton(Material material, String displayName, String key) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            item.setItemMeta(meta);
        }
        return ItemUtils.addKey(item, key);
    }

    private void localizeItemName(Player player, ItemStack item, Lang name) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name.get(player));
        item.setItemMeta(meta);
    }

    private String selectedToolStatus(Player player) {
        if (selectedTool == null) {
            return Lang.ARTKIT_SELECTED_TOOL.format(player, Lang.ARTKIT_NO_TOOL.get(player));
        }
        return Lang.ARTKIT_SELECTED_TOOL.format(player, selectedTool.nameKey.get(player));
    }

    private void setToolPanelOpen(Player player, boolean open) {
        this.toolPanelOpen = open;
        this.artkitPage = Math.min(this.artkitPage, numPages() - 1);
        updateKitPage(player);
    }

    private void setBrushSize(Player player, int brushSize) {
        int clamped = Brush.clampBrushSize(brushSize);
        if (this.brushSize != clamped) {
            this.brushSize = clamped;
            applyBrushSize();
        }
        Lang.ARTKIT_BRUSH_SIZE_CHANGED.send(player, this.brushSize);
        updateKitPage(player);
    }

    private void applyBrushSize() {
        DYE.setBrushSize(brushSize);
        DROPPER.setBrushSize(brushSize);
    }

    private void selectTool(Player player, ArtKitTool tool) {
        this.selectedTool = tool;
        ItemStack toolItem = tool.material.getItem();
        localizeItemName(player, toolItem, tool.nameKey);
        player.getInventory().setItem(player.getInventory().getHeldItemSlot(), toolItem);
        Lang.ARTKIT_TOOL_SELECTED.send(player, tool.nameKey.get(player));
        updateKitPage(player);
    }

    private boolean isFillDyeShortcut(ItemStack itemStack, ClickType click) {
        return toolPanelOpen
                && selectedTool == ArtKitTool.FILL
                && click == ClickType.RIGHT
                && ItemUtils.hasKey(itemStack, ArtItem.KIT_KEY)
                && ArtMap.instance().getDyePalette().getDye(itemStack) != null;
    }

    private boolean isExpectedArtKitControlSlot(ItemStack itemStack, int slot) {
        if (hasAnyArtKitKey(itemStack, ARTKIT_BACK_KEY, LEGACY_ARTKIT_BACK_KEY)) {
            return slot == 27;
        }
        if (hasAnyArtKitKey(itemStack, ARTKIT_NEXT_KEY, LEGACY_ARTKIT_NEXT_KEY)) {
            return slot == 35;
        }
        if (ItemUtils.hasKey(itemStack, ARTKIT_PANEL_OPEN_KEY)) {
            return !toolPanelOpen && slot == 28;
        }
        if (ItemUtils.hasKey(itemStack, ARTKIT_PANEL_CLOSE_KEY)) {
            return toolPanelOpen && slot == 28;
        }
        if (ItemUtils.hasKey(itemStack, ARTKIT_PANEL_STATUS_KEY)) {
            return toolPanelOpen && slot == 17;
        }
        if (ItemUtils.hasKey(itemStack, ARTKIT_BRUSH_SIZE_KEY)) {
            return toolPanelOpen && slot == 26;
        }
        return toolPanelOpen && slot >= 29 && slot <= 34 && ArtKitTool.fromMarker(itemStack) != null;
    }

    private boolean isSimpleClick(ClickType click) {
        return click == ClickType.LEFT || click == ClickType.RIGHT;
    }

    private static boolean isEmpty(ItemStack itemStack) {
        return itemStack == null || itemStack.getType() == Material.AIR || itemStack.getAmount() <= 0;
    }

    private static boolean hasAnyArtKitKey(ItemStack itemStack, String... keys) {
        for (String key : keys) {
            if (ItemUtils.hasKey(itemStack, key)) {
                return true;
            }
        }
        return false;
    }

    private enum ArtKitTool {
        TINT(ArtMaterial.FEATHER, Lang.ARTKIT_TOOL_TINT, ARTKIT_TOOL_TINT_KEY),
        SHADE(ArtMaterial.COAL, Lang.ARTKIT_TOOL_SHADE, ARTKIT_TOOL_SHADE_KEY),
        ROTATE(ArtMaterial.COMPASS, Lang.ARTKIT_TOOL_ROTATE, ARTKIT_TOOL_ROTATE_KEY),
        FILL(ArtMaterial.PAINTBUCKET, Lang.ARTKIT_TOOL_FILL, ARTKIT_TOOL_FILL_KEY),
        DROPPER(ArtMaterial.SPONGE, Lang.ARTKIT_TOOL_DROPPER, ARTKIT_TOOL_DROPPER_KEY),
        SAVE(ArtMaterial.PAINT_BRUSH, Lang.ARTKIT_TOOL_SAVE, ARTKIT_TOOL_SAVE_KEY);

        private final ArtMaterial material;
        private final Lang nameKey;
        private final String markerKey;

        ArtKitTool(ArtMaterial material, Lang nameKey, String markerKey) {
            this.material = material;
            this.nameKey = nameKey;
            this.markerKey = markerKey;
        }

        private static ArtKitTool fromMarker(ItemStack itemStack) {
            for (ArtKitTool tool : values()) {
                if (ItemUtils.hasKey(itemStack, tool.markerKey)) {
                    return tool;
                }
            }
            return null;
        }
    }
	}
