package dev.vslabs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Knows every slab in the game and builds / recognises the "vertical slab" items.
 * A vertical slab item is a normal slab item tagged with persistent data, a glint,
 * and a "Vertical ..." name.
 */
public final class SlabItems {

    private final NamespacedKey slabKey;
    private final List<Material> slabs;
    private final Set<Material> slabSet;

    public SlabItems(Plugin plugin) {
        this.slabKey = new NamespacedKey(plugin, "vertical_slab");

        // Tag.SLABS contains every slab in the game, including modded-in future ones.
        List<Material> list = new ArrayList<>();
        for (Material material : Tag.SLABS.getValues()) {
            if (material.isBlock() && material.isItem()) {
                list.add(material);
            }
        }
        list.sort(Comparator.comparing(m -> m.getKey().getKey()));
        this.slabs = List.copyOf(list);
        this.slabSet = new HashSet<>(list);
    }

    /** All supported slab materials, sorted by id. */
    public List<Material> slabs() {
        return slabs;
    }

    /** Slab ids without namespace, e.g. "oak_slab". */
    public List<String> ids() {
        List<String> ids = new ArrayList<>(slabs.size());
        for (Material material : slabs) {
            ids.add(material.getKey().getKey());
        }
        return ids;
    }

    /** Accepts "oak_slab", "minecraft:oak_slab" or "vertical_oak_slab". */
    public @Nullable Material parse(String input) {
        String id = input.toLowerCase(Locale.ROOT).trim();
        if (id.startsWith("minecraft:")) {
            id = id.substring("minecraft:".length());
        }
        if (id.startsWith("vertical_")) {
            id = id.substring("vertical_".length());
        }
        Material material = Material.matchMaterial("minecraft:" + id);
        return material != null && slabSet.contains(material) ? material : null;
    }

    public ItemStack create(Material slab, int amount) {
        ItemStack stack = new ItemStack(slab, amount);
        ItemMeta meta = stack.getItemMeta();
        meta.itemName(Component.text("Vertical ").append(Component.translatable(slab.translationKey())));
        meta.lore(List.of(
                Component.text("Place it to build a vertical slab.", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(slabKey, PersistentDataType.STRING, slab.getKey().toString());
        stack.setItemMeta(meta);
        return stack;
    }

    /** Returns the slab material if the stack is a vertical slab item, otherwise null. */
    public @Nullable Material read(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return null;
        }
        String value = stack.getItemMeta().getPersistentDataContainer().get(slabKey, PersistentDataType.STRING);
        if (value == null) {
            return null;
        }
        Material material = Material.matchMaterial(value);
        return material != null && slabSet.contains(material) ? material : null;
    }
}
