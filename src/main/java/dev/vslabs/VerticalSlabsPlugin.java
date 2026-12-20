package dev.vslabs;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class VerticalSlabsPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        SlabItems items = new SlabItems(this);
        SlabManager manager = new SlabManager(this, items);
        SlabMenu menu = new SlabMenu(this, items);

        getServer().getPluginManager().registerEvents(new SlabListener(items, manager), this);
        getServer().getPluginManager().registerEvents(menu, this);

        PluginCommand command = getCommand("verticalslab");
        if (command != null) {
            SlabCommand handler = new SlabCommand(this, items, menu);
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        getLogger().info("Registered " + items.slabs().size() + " vertical slabs.");
    }
}
