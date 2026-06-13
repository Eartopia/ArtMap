package me.Fupery.ArtMap.Menu.HelpMenu;

import me.Fupery.ArtMap.api.Config.Lang;
import me.Fupery.ArtMap.ArtMap;
import me.Fupery.ArtMap.Menu.API.BasicMenu;
import me.Fupery.ArtMap.Menu.Button.Button;
import me.Fupery.ArtMap.Menu.Button.StaticButton;
import me.Fupery.ArtMap.Recipe.ArtMaterial;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

public class RecipePreview extends BasicMenu {

    private final ArtMaterial recipe;

    public RecipePreview(ArtMaterial recipe, Player viewer) {
        super(Lang.MenuTitle.RECIPE_HEADER.format(viewer, recipe.name().toLowerCase()),
                InventoryType.DISPENSER);
        this.recipe = recipe;
    }

    @Override
    public void onMenuOpenEvent(Player viewer) {
        viewer.updateInventory();
    }

    @Override
    public Future<Button[]> getButtons() {
        ItemStack[] preview = recipe.getPreview();
        Button[] buttons = new Button[preview.length];

        for (int i = 0; i < preview.length; i++) {
            buttons[i] = preview[i] != null ? new StaticButton(preview[i]) : null;
        }
        return CompletableFuture.completedFuture(buttons);
    }
}
