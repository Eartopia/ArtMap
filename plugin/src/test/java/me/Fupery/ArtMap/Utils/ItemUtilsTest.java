package me.Fupery.ArtMap.Utils;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.Test;

import me.Fupery.ArtMap.Painting.ArtSession;

public class ItemUtilsTest {

    @Test
    public void addKeyStoresHiddenMarkerWithoutAddingLore() {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer container = mock(PersistentDataContainer.class);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(container);

        ItemStack keyed = ItemUtils.addKey(item, "artkit_next");

        assertSame(item, keyed);
        verify(container).set(eq(new NamespacedKey("artmap", "marker_artkit_next")),
                eq(PersistentDataType.BYTE), eq((byte) 1));
        verify(meta, never()).setLore(any());
        verify(item).setItemMeta(meta);
    }

    @Test
    public void hasKeyReadsHiddenMarker() {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer container = mock(PersistentDataContainer.class);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(container);
        when(container.has(eq(new NamespacedKey("artmap", "marker_artkit_next")),
                eq(PersistentDataType.BYTE))).thenReturn(true);

        assertTrue(ItemUtils.hasKey(item, "artkit_next"));
    }

    @Test
    public void hasKeyKeepsLegacyLoreCompatibility() {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer container = mock(PersistentDataContainer.class);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(container);
        when(container.has(eq(new NamespacedKey("artmap", "marker_artkit_next")),
                eq(PersistentDataType.BYTE))).thenReturn(false);
        when(meta.hasLore()).thenReturn(true);
        when(meta.getLore()).thenReturn(Collections.singletonList("artkit_next"));

        assertTrue(ItemUtils.hasKey(item, "artkit_next"));
    }

    @Test
    public void artKitControlReadsPanelMarkers() {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer container = mock(PersistentDataContainer.class);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(container);
        when(container.has(eq(new NamespacedKey("artmap", "marker_artkit_panel_open")),
                eq(PersistentDataType.BYTE))).thenReturn(true);

        assertTrue(ArtSession.isArtKitControl(item));
    }
}
