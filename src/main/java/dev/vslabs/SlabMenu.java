package dev.vslabs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** A paged, creative-style inventory listing every vertical slab. */
public final class SlabMenu implements Listener {

    private static final int PAGE_SIZE = 45;
    private static final int PREVIOUS_SLOT = 45;
    private static final int INFO_SLOT = 49;
    private static final int NEXT_SLOT = 53;

    private final Plugin plugin;
    private final SlabItems items;

    public SlabMenu(Plugin plugin, SlabItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public boolean canUse(Player player) {
        if (!player.hasPermission("verticalslabs.menu")) {
            return false;
        }
        boolean creativeOnly = plugin.getConfig().getBoolean("menu-creative-only", true);
        return !creativeOnly
                || player.getGameMode() == GameMode.CREATIVE
                || player.hasPermission("verticalslabs.menu.anygamemode");
    }

    public void open(Player player, int requestedPage) {
        List<Material> slabs = items.slabs();
        int pages = Math.max(1, (slabs.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));

        Holder holder = new Holder(page);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                Component.text("Vertical Slabs " + (page + 1) + "/" + pages));
        holder.inventory = inventory;

        for (int i = 0; i < PAGE_SIZE; i++) {
            int index = page * PAGE_SIZE + i;
            if (index >= slabs.size()) {
                break;
            }
            inventory.setItem(i, items.create(slabs.get(index), 1));
        }

        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int slot = PAGE_SIZE; slot < 54; slot++) {
            inventory.setItem(slot, filler);
        }
        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, button(Material.ARROW, "Previous page", null));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT_SLOT, button(Material.ARROW, "Next page", null));
        }
        inventory.setItem(INFO_SLOT, button(Material.BOOK, "Vertical Slabs",
                "Click: take 1  |  Shift or right click: take a stack"));

        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getInventory()) {
            return; // clicked their own inventory
        }

        int slot = event.getSlot();
        if (slot == PREVIOUS_SLOT && holder.page > 0) {
            Bukkit.getScheduler().runTask(plugin, () -> open(player, holder.page - 1));
            return;
        }
        if (slot == NEXT_SLOT) {
            Bukkit.getScheduler().runTask(plugin, () -> open(player, holder.page + 1));
            return;
        }
        if (slot < 0 || slot >= PAGE_SIZE) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        Material slab = items.read(clicked);
        if (slab == null) {
            return;
        }
        boolean stack = event.isShiftClick() || event.getClick() == ClickType.RIGHT;
        ItemStack give = items.create(slab, stack ? clicked.getMaxStackSize() : 1);
        for (ItemStack leftover : player.getInventory().addItem(give).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
        // Creative clients can show a phantom item, so resync the inventory.
        Bukkit.getScheduler().runTask(plugin, player::updateInventory);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }

    private static ItemStack button(Material material, String name, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false));
        if (lore != null) {
            meta.lore(List.of(Component.text(lore, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private static final class Holder implements InventoryHolder {
        private final int page;
        private Inventory inventory;

        private Holder(int page) {
            this.page = page;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
