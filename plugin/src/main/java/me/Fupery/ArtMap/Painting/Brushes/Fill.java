package me.Fupery.ArtMap.Painting.Brushes;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Painting.Brush;
import me.Fupery.ArtMap.Painting.CachedPixel;
import me.Fupery.ArtMap.Painting.CanvasRenderer;
import me.Fupery.ArtMap.api.Colour.ArtDye;

public class Fill extends Brush {
    private final ArrayList<CachedPixel> lastFill;
    private int axisLength;
    private Dropper dropper;

    public Fill(CanvasRenderer renderer, Player player, Dropper dropper) {
        super(renderer, player);
        lastFill = new ArrayList<>();
        this.axisLength = getAxisLength();
        this.dropper = dropper;
        cooldownMilli = 350;
    }

    @Override
    public List<CachedPixel> paint(BrushAction action, ItemStack bucket, long strokeTime) {

        if (action == BrushAction.LEFT_CLICK) {
            ArtDye colour =ArtMap.instance().getDyePalette().getDye(this.player.getInventory().getItemInOffHand());

            //handle fill with sponge in offhand
            if(colour == null) {
                ItemStack offhand = this.player.getInventory().getItemInOffHand();
                if(dropper.checkMaterial(offhand) && dropper.getColour() != null) {
                    clean();
                    fillPixel(dropper.getColour());
                    return this.lastFill;
                }
            }
            
            if (colour != null) {
                clean();
                fillPixel(colour);
            }

        } else if (lastFill.size() > 0) {
            List<CachedPixel> undo;
            synchronized (lastFill) {
                undo = new ArrayList<>(lastFill);
            }
            for (CachedPixel cachedPixel : undo) {
                addPixel(cachedPixel.x, cachedPixel.y, cachedPixel.dye);
            }
        }
        return this.lastFill;
    }

    @Override
    public boolean checkMaterial(ItemStack bucket) {
        return bucket.getType() == Material.BUCKET;
    }

    @Override
    public void clean() {
        lastFill.clear();
    }

    private void fillPixel(ArtDye colour) {
        final byte[] pixel = getCurrentPixel();

        if (pixel != null) {

            final boolean[][] coloured = new boolean[axisLength][axisLength];
            final byte clickedColour = getPixelBuffer()[pixel[0]][pixel[1]];
            final byte setColour = colour.getDyeColour(clickedColour);

            ArtMap.instance().getScheduler().ASYNC.run(() -> fillBucket(coloured, pixel[0], pixel[1], clickedColour, setColour));
        }
    }

    private void fillPixel(byte colour) {
        final byte[] pixel = getCurrentPixel();

        if (pixel != null) {

            final boolean[][] coloured = new boolean[axisLength][axisLength];
            final byte clickedColour = getPixelBuffer()[pixel[0]][pixel[1]];
            final byte setColour = colour;

            ArtMap.instance().getScheduler().ASYNC.run(() -> fillBucket(coloured, pixel[0], pixel[1], clickedColour, setColour));
        }
    }

    private void fillBucket(boolean[][] coloured, int x, int y, byte sourceColour, byte newColour) {
        if (sourceColour == newColour) {
            return;
        }
        byte[][] pixels = getPixelBuffer();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        ArrayList<CachedPixel> filled = new ArrayList<>(axisLength * axisLength);
        queue.add(new int[] {x, y});
        while (!queue.isEmpty()) {
            int[] current = queue.removeFirst();
            int px = current[0];
            int py = current[1];
            if (px < 0 || py < 0 || px >= axisLength || py >= axisLength || coloured[px][py]) {
                continue;
            }
            if (pixels[px][py] != sourceColour) {
                continue;
            }
            coloured[px][py] = true;
            addPixel(px, py, newColour);
            filled.add(new CachedPixel(px, py, sourceColour));
            queue.add(new int[] {px - 1, py});
            queue.add(new int[] {px + 1, py});
            queue.add(new int[] {px, py - 1});
            queue.add(new int[] {px, py + 1});
        }
        synchronized (lastFill) {
            lastFill.clear();
            lastFill.addAll(filled);
        }
    }
}
