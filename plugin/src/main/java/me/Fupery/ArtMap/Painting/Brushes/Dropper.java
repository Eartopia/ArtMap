package me.Fupery.ArtMap.Painting.Brushes;

import java.util.Collections;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.Painting.Brush;
import me.Fupery.ArtMap.Painting.CachedPixel;
import me.Fupery.ArtMap.Painting.CanvasRenderer;

public class Dropper extends Brush {
    private CachedPixel lastStrokePixel;
    private Byte dye = null;

    public Dropper(CanvasRenderer renderer, Player player) {
        super(renderer, player);
    }

    @Override
    public List<CachedPixel> paint(BrushAction action, ItemStack brush, long strokeTime) {
        if (action == BrushAction.LEFT_CLICK) {
            clean();
            byte[] pixel = getCurrentPixel();
            if (pixel != null) {
                dye = getPixelAt(pixel[0], pixel[1]).getColour();
                Lang.ITEM_SPONGE_MESSAGE.send(player);
            }
        } else {
            if (dye == null) {
                return Collections.emptyList();
            }
            if (strokeTime > 250) {
                clean();
            }
            byte[] pixel = getCurrentPixel();

            if (pixel != null) {

                if (lastStrokePixel != null) {

                    if (lastStrokePixel.getDye() != dye) {
                        clean();
                    } else {
                        flowBrush(lastStrokePixel.getX(), lastStrokePixel.getY(), pixel[0], pixel[1], dye);
                        lastStrokePixel = new CachedPixel(pixel[0], pixel[1], dye);
                        return Collections.emptyList();
                    }
                }
                applyFootprint(pixel[0], pixel[1], dye, null);
                lastStrokePixel = new CachedPixel(pixel[0], pixel[1], dye);
            }
        }
        return Collections.emptyList();
    }

    public Byte getColour() { 
        return this.dye;
    }
 
    @Override
    public boolean checkMaterial(ItemStack brush) {
        return brush.getType() == Material.SPONGE;
    }

    @Override
    public void clean() {
        lastStrokePixel = null;
    }

    private void flowBrush(int x, int y, int x2, int y2, Byte dye) {

        int w = x2 - x;
        int h = y2 - y;

        int dx1 = 0, dy1 = 0, dx2 = 0, dy2 = 0;

        if (w != 0) {
            dx1 = (w > 0) ? 1 : -1;
            dx2 = (w > 0) ? 1 : -1;
        }

        if (h != 0) {
            dy1 = (h > 0) ? 1 : -1;
        }

        int longest = Math.abs(w);
        int shortest = Math.abs(h);

        if (!(longest > shortest)) {
            longest = Math.abs(h);
            shortest = Math.abs(w);

            if (h < 0) {
                dy2 = -1;

            } else if (h > 0) {
                dy2 = 1;
            }
            dx2 = 0;
        }
        int numerator = longest >> 1;

        boolean[][] visited = new boolean[getAxisLength()][getAxisLength()];

        for (int i = 0; i <= longest; i++) {
            applyFootprint(x, y, dye, visited);
            numerator += shortest;

            if (!(numerator < longest)) {
                numerator -= longest;
                x += dx1;
                y += dy1;

            } else {
                x += dx2;
                y += dy2;
            }
        }
    }

    private void applyFootprint(int centerX, int centerY, byte dye, boolean[][] visited) {
        int minOffset = -((getBrushSize() - 1) / 2);
        int maxOffset = getBrushSize() / 2;
        int axisLength = getAxisLength();

        for (int xOffset = minOffset; xOffset <= maxOffset; xOffset++) {
            for (int yOffset = minOffset; yOffset <= maxOffset; yOffset++) {
                int x = centerX + xOffset;
                int y = centerY + yOffset;
                if (x < 0 || y < 0 || x >= axisLength || y >= axisLength) {
                    continue;
                }
                if (visited != null) {
                    if (visited[x][y]) {
                        continue;
                    }
                    visited[x][y] = true;
                }
                getPixelAt(x, y).setColour(dye);
            }
        }
    }
}
