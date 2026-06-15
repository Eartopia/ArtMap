package me.Fupery.ArtMap.Painting;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BrushSizeTest {

    @Test
    public void clampBrushSizeKeepsSupportedRange() {
        assertEquals(Brush.MIN_BRUSH_SIZE, Brush.clampBrushSize(0));
        assertEquals(Brush.MIN_BRUSH_SIZE, Brush.clampBrushSize(Brush.MIN_BRUSH_SIZE));
        assertEquals(3, Brush.clampBrushSize(3));
        assertEquals(Brush.MAX_BRUSH_SIZE, Brush.clampBrushSize(99));
    }
}
