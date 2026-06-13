package me.Fupery.ArtMap.colour;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import me.Fupery.ArtMap.Compatibility.impl.Palette_1_18;
import me.Fupery.ArtMap.api.Colour.ArtDye;

public class PaletteDyeAliasTest {

    private final Palette_1_18 palette = new Palette_1_18();

    @Test
    public void modernAndLegacyBlueDyesPaintBlue() {
        assertDye("BLUE", Material.BLUE_DYE);
        assertDye("BLUE", Material.LAPIS_LAZULI);
    }

    @Test
    public void modernAndLegacyWhiteDyesPaintWhite() {
        assertDye("WHITE", Material.WHITE_DYE);
        assertDye("WHITE", Material.BONE_MEAL);
    }

    @Test
    public void modernAndLegacyBlackDyesPaintBlack() {
        assertDye("BLACK", Material.BLACK_DYE);
        assertDye("BLACK", Material.INK_SAC);
    }

    @Test
    public void modernAndLegacyBrownDyesPaintBrown() {
        assertDye("BROWN", Material.BROWN_DYE);
        assertDye("BROWN", Material.COCOA_BEANS);
    }

    private void assertDye(String expected, Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);

        ArtDye dye = palette.getDye(item);
        assertNotNull(material + " should be recognized as an ArtMap dye", dye);
        assertEquals(expected, dye.englishName());
    }
}
