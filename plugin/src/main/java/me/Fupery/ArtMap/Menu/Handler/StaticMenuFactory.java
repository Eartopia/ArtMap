package me.Fupery.ArtMap.Menu.Handler;

import org.bukkit.entity.Player;

import me.Fupery.ArtMap.Menu.Event.MenuFactory;
import me.Fupery.ArtMap.api.Config.Lang;

public class StaticMenuFactory implements MenuFactory {

    private MenuGenerator generator;

    public StaticMenuFactory(MenuGenerator generator) {
        this.generator = generator;
    }

    @Override
    public CacheableMenu get(Player viewer) {
        return Lang.withSender(viewer, generator::get);
    }

    interface MenuGenerator {
        CacheableMenu get();
    }
}
