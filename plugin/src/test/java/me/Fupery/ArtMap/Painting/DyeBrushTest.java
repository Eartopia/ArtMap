package me.Fupery.ArtMap.Painting;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Painting.Brushes.Dye;
import me.Fupery.ArtMap.api.Colour.ArtDye;
import me.Fupery.ArtMap.api.Colour.BasicDye;
import me.Fupery.ArtMap.api.Colour.Palette;
import me.Fupery.ArtMap.api.Painting.Pixel;

public class DyeBrushTest {

    @Test
    public void repeatedThickStrokesDoNotGrowReturnedPixelBuffer() {
        ArtDye blue = new BasicDye("Blue", "BLUE", 25, ChatColor.BLUE, Material.BLUE_DYE);
        ItemStack brushItem = mock(ItemStack.class);
        when(brushItem.getType()).thenReturn(Material.BLUE_DYE);

        Palette palette = mock(Palette.class);
        when(palette.getDye(brushItem)).thenReturn(blue);
        ArtMap artMap = mock(ArtMap.class);
        when(artMap.getDyePalette()).thenReturn(palette);
        ArtMap.setInstance(artMap);

        CanvasRenderer renderer = mock(CanvasRenderer.class);
        when(renderer.getAxisLength()).thenReturn(128);
        when(renderer.getPixel(anyInt(), anyInt())).thenReturn((byte) 0);
        when(renderer.getCurrentPixel()).thenReturn(new byte[] {0, 0}, new byte[] {127, 127});
        when(renderer.getPixelAt(anyInt(), anyInt())).thenAnswer(invocation -> new Pixel(renderer,
                invocation.getArgument(0), invocation.getArgument(1), (byte) 0));

        Dye brush = new Dye(renderer, mock(Player.class));
        brush.setBrushSize(Brush.MAX_BRUSH_SIZE);

        assertTrue(brush.paint(Brush.BrushAction.LEFT_CLICK, brushItem, 0).isEmpty());
        for (int i = 0; i < 50; i++) {
            List<CachedPixel> returnedPixels = brush.paint(Brush.BrushAction.RIGHT_CLICK, brushItem, 10);
            assertTrue(returnedPixels.isEmpty());
        }
    }
}
