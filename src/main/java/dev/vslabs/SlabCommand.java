package dev.vslabs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SlabCommand implements CommandExecutor, TabCompleter {

    private static final int MAX_AMOUNT = 2304; // 36 stacks of 64

    private final Plugin plugin;
    private final SlabItems items;
    private final SlabMenu menu;

    public SlabCommand(Plugin plugin, SlabItems items, SlabMenu menu) {
        this.plugin = plugin;
        this.items = items;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Only players can open the menu.", NamedTextColor.RED));
                return true;
            }
            if (!menu.canUse(player)) {
                player.sendMessage(Component.text(
                        "You can't use the vertical slab menu right now (it may be creative-only).",
                        NamedTextColor.RED));
                return true;
            }
            menu.open(player, 0);
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            return give(sender, label, args);
        }

        sender.sendMessage(Component.text("Usage: /" + label + " [menu | give <player> <slab> [amount]]",
                NamedTextColor.RED));
        return true;
    }

    private boolean give(CommandSender sender, String label, String[] args) {
        if (!sender.hasPermission("verticalslabs.give")) {
            sender.sendMessage(Component.text("You don't have permission to do that.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /" + label + " give <player> <slab> [amount]",
                    NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }
        Material slab = items.parse(args[2]);
        if (slab == null) {
            sender.sendMessage(Component.text("Unknown slab: " + args[2]
                    + " (try oak_slab, stone_slab, cut_copper_slab ...)", NamedTextColor.RED));
            return true;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid amount: " + args[3], NamedTextColor.RED));
                return true;
            }
            if (amount < 1 || amount > MAX_AMOUNT) {
                sender.sendMessage(Component.text("Amount must be between 1 and " + MAX_AMOUNT + ".",
                        NamedTextColor.RED));
                return true;
            }
        }

        int remaining = amount;
        while (remaining > 0) {
            ItemStack stack = items.create(slab, Math.min(remaining, slab.getMaxStackSize()));
            remaining -= stack.getAmount();
            for (ItemStack leftover : target.getInventory().addItem(stack).values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), leftover);
            }
        }

        Component name = Component.text("Vertical ").append(Component.translatable(slab.translationKey()));
        sender.sendMessage(Component.text("Gave " + amount + " x ", NamedTextColor.GREEN)
                .append(name)
                .append(Component.text(" to " + target.getName() + ".", NamedTextColor.GREEN)));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("menu");
            if (sender.hasPermission("verticalslabs.give")) {
                options.add("give");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                options.add(player.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            options.addAll(items.ids());
        } else if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            options.addAll(List.of("1", "16", "64"));
        }

        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(typed));
        return options;
    }
}
