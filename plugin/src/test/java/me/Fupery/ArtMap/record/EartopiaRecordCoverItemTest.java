package me.Fupery.ArtMap.record;

import me.Fupery.ArtMap.EartopiaRecordCoverItem;
import org.bukkit.map.MapPalette;
import org.junit.Assert;
import org.junit.Test;

public class EartopiaRecordCoverItemTest {

    @Test
    public void recordTemplateUsesTransparentBackgroundAndWhiteCenterLabel() {
        byte[] template = EartopiaRecordCoverItem.template(MapPalette.WHITE);

        Assert.assertEquals(EartopiaRecordCoverItem.MAP_PIXELS, template.length);
        Assert.assertEquals(MapPalette.TRANSPARENT, template[0]);
        Assert.assertEquals(MapPalette.WHITE, template[64 + 64 * EartopiaRecordCoverItem.MAP_SIZE]);
        Assert.assertNotEquals(MapPalette.TRANSPARENT, template[64 + 12 * EartopiaRecordCoverItem.MAP_SIZE]);
    }

    @Test
    public void paintingMaskOnlyAllowsTheRecordCenterLabel() {
        Assert.assertTrue(EartopiaRecordCoverItem.isPaintableMapPixel(64, 64));
        Assert.assertTrue(EartopiaRecordCoverItem.isPaintableMapPixel(64, 35));
        Assert.assertFalse(EartopiaRecordCoverItem.isPaintableMapPixel(64, 20));
        Assert.assertFalse(EartopiaRecordCoverItem.isPaintableMapPixel(0, 0));

        Assert.assertTrue(EartopiaRecordCoverItem.isPaintableBufferPixel(32, 32, 2));
        Assert.assertFalse(EartopiaRecordCoverItem.isPaintableBufferPixel(0, 0, 2));
    }
}
