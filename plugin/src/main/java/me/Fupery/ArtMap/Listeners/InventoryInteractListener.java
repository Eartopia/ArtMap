package me.Fupery.ArtMap.Listeners;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Painting.ArtSession;
import me.Fupery.ArtMap.Recipe.ArtItem;
import me.Fupery.ArtMap.Utils.ItemUtils;

class InventoryInteractListener implements RegisteredListener {

    @EventHandler
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        checkPreviewing(event.getPlayer(), event);
    }


    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        checkPreviewing(player, event);
        if (checkArtKitInteraction(player, event)) {
            return;
        }
        
        //prevent Artkit items from going into inventories they shouldn't like
        //ender chest and crafting table but allow it in creative mode
        if( event.getWhoClicked().getGameMode() != GameMode.CREATIVE &&
            event.getInventory().getType() != InventoryType.PLAYER && 
            event.getInventory().getType() != InventoryType.CRAFTING &&
            event.getInventory().getType() != InventoryType.CREATIVE) {
            if(isKitDrop((Player) event.getWhoClicked(), event.getCurrentItem())) {
                event.setCancelled(true);
            }
        }
        // lock armor slots while at the easel
		else if (ArtMap.instance().getConfiguration().FORCE_ART_KIT && 
            event.getWhoClicked().hasPermission("artmap.artkit") &&
			ArtMap.instance().getArtistHandler().getCurrentSession((Player) event.getWhoClicked()) != null &&
			ArtMap.instance().getArtistHandler().getCurrentSession((Player) event.getWhoClicked()).isInArtKit() &&
			event.getSlotType() == InventoryType.SlotType.ARMOR){
			event.setCancelled(true);
		}
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        ArtSession session = ArtMap.instance().getArtistHandler().getCurrentSession(player);
        if (session == null || !session.isInArtKit()) {
            return;
        }
        for (int slot : event.getInventorySlots()) {
            if (session.isPanelControlSlot(slot)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        //end preview if they were dropping items in preview
        if (ArtMap.instance().getPreviewManager().endPreview(event.getPlayer())) {
            event.setCancelled(true);
        }

        //no throwing artkit items
		if (ArtMap.instance().getArtistHandler().getCurrentSession(event.getPlayer()) != null) {
			if (ArtMap.instance().getArtistHandler().getCurrentSession(event.getPlayer()).isInArtKit()) {
                event.setCancelled(true);
			}
		}

        //no throwing artkit items really I mean it
        if (isKitDrop(event.getPlayer(), event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerPickup(EntityPickupItemEvent e) {
        if(e.getEntity() instanceof Player) {
            Player player = (Player) e.getEntity();
            if (ArtMap.instance().getArtistHandler().getCurrentSession(player) != null) {
                if (ArtMap.instance().getArtistHandler().getCurrentSession(player).isInArtKit()) {
                    e.setCancelled(true);
                }
            }
        }
    }

    private void checkPreviewing(Player player, Cancellable event) {
        if (ArtMap.instance().getPreviewManager().endPreview(player)) {
            event.setCancelled(true);
        }
    }

    private boolean checkArtKitInteraction(Player player, InventoryClickEvent event) {
        if (!ArtMap.instance().getArtistHandler().containsPlayer(player)) {
            return false;
        }
        ArtSession session = ArtMap.instance().getArtistHandler().getCurrentSession(player);
        if (session == null || !session.isInArtKit()) {
            return false;
        }
        if (session.handleArtKitClick(player, event.getCurrentItem(), event.getSlot(), event.getClick(), event.getCursor())) {
            event.setCancelled(true);
            return true;
        }
        return false;
    }

    private boolean isKitDrop(Player player, ItemStack itemStack) {
        if (ArtMap.instance().getArtistHandler().containsPlayer(player)) {
			if (ItemUtils.hasKey(itemStack, ArtItem.KIT_KEY)
					|| ArtSession.isArtKitControl(itemStack)) {
				return true;
			}
        }
        return false;
    }

    @Override
    public void unregister() {
        PlayerItemHeldEvent.getHandlerList().unregister(this);
        InventoryClickEvent.getHandlerList().unregister(this);
        InventoryDragEvent.getHandlerList().unregister(this);
        PlayerDropItemEvent.getHandlerList().unregister(this);
    }
}
