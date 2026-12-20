package dev.vslabs;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * A placed vertical slab is made of three parts, all in one block cell:
 * <ul>
 *   <li>a BARRIER block (gives solid collision and lets players build against it),</li>
 *   <li>a BlockDisplay showing a half-thickness slab model (the visible part),</li>
 *   <li>an Interaction entity used as a marker that stores which slab it is.</li>
 * </ul>
 * Everything is persisted in the world by the entities themselves, no extra data files.
 */
public final class SlabManager {

    private final SlabItems items;
    private final NamespacedKey markerKey;
    private final NamespacedKey materialKey;
    private final NamespacedKey displayKey;

    public SlabManager(Plugin plugin, SlabItems items) {
        this.items = items;
        this.markerKey = new NamespacedKey(plugin, "cell");
        this.materialKey = new NamespacedKey(plugin, "cell_material");
        this.displayKey = new NamespacedKey(plugin, "cell_display");
    }

    /** Builds a vertical slab in the block. {@code half} is the side of the block the slab fills. */
    public void spawn(Block block, Material slab, BlockFace half) {
        World world = block.getWorld();
        block.setType(Material.BARRIER, false);

        BlockData data = slab.createBlockData();
        if (data instanceof Slab slabData) {
            // A double slab model is a full cube; we squash it to half thickness below.
            slabData.setType(Slab.Type.DOUBLE);
        }

        Location corner = block.getLocation();
        BlockDisplay display = world.spawn(corner, BlockDisplay.class, d -> {
            d.setBlock(data);
            d.setTransformation(transformFor(half));
            d.setPersistent(true);
        });

        Location center = corner.clone().add(0.5, 0.0, 0.5);
        world.spawn(center, Interaction.class, marker -> {
            // Slightly smaller than the block so players always target the barrier block itself.
            marker.setInteractionWidth(0.9f);
            marker.setInteractionHeight(0.9f);
            marker.setResponsive(false);
            marker.setPersistent(true);
            PersistentDataContainer pdc = marker.getPersistentDataContainer();
            pdc.set(markerKey, PersistentDataType.BYTE, (byte) 1);
            pdc.set(materialKey, PersistentDataType.STRING, slab.getKey().toString());
            pdc.set(displayKey, PersistentDataType.STRING, display.getUniqueId().toString());
        });

        playSound(block, data, true);
    }

    /** Finds the marker entity of the vertical slab in this block, or null if it is not one. */
    public @Nullable Interaction find(Block block) {
        if (block.getType() != Material.BARRIER) {
            return null;
        }
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        for (Entity entity : block.getWorld().getNearbyEntities(center, 0.4, 0.4, 0.4)) {
            if (entity instanceof Interaction marker
                    && marker.getPersistentDataContainer().has(markerKey, PersistentDataType.BYTE)) {
                return marker;
            }
        }
        return null;
    }

    /** Removes a vertical slab, optionally dropping its item. */
    public void remove(Interaction marker, boolean dropItem) {
        PersistentDataContainer pdc = marker.getPersistentDataContainer();
        String materialId = pdc.get(materialKey, PersistentDataType.STRING);
        String displayId = pdc.get(displayKey, PersistentDataType.STRING);

        Block block = marker.getLocation().getBlock();
        World world = block.getWorld();
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        Material slab = materialId == null ? null : Material.matchMaterial(materialId);

        if (displayId != null) {
            try {
                Entity display = Bukkit.getEntity(UUID.fromString(displayId));
                if (display != null) {
                    display.remove();
                }
            } catch (IllegalArgumentException ignored) {
                // corrupted id, nothing to remove
            }
        }
        marker.remove();
        if (block.getType() == Material.BARRIER) {
            block.setType(Material.AIR);
        }

        if (slab != null) {
            BlockData data = slab.createBlockData();
            world.spawnParticle(Particle.BLOCK, center, 30, 0.25, 0.25, 0.25, 0.0, data);
            playSound(block, data, false);
            if (dropItem) {
                world.dropItemNaturally(center, items.create(slab, 1));
            }
        }
    }

    private static void playSound(Block block, BlockData data, boolean place) {
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        var group = data.getSoundGroup();
        block.getWorld().playSound(center,
                place ? group.getPlaceSound() : group.getBreakSound(),
                SoundCategory.BLOCKS, 1.0f, 0.8f);
    }

    private static Transformation transformFor(BlockFace half) {
        float scaleX = 1.0f;
        float scaleZ = 1.0f;
        float moveX = 0.0f;
        float moveZ = 0.0f;
        switch (half) {
            case NORTH -> scaleZ = 0.5f;
            case SOUTH -> {
                scaleZ = 0.5f;
                moveZ = 0.5f;
            }
            case WEST -> scaleX = 0.5f;
            case EAST -> {
                scaleX = 0.5f;
                moveX = 0.5f;
            }
            default -> throw new IllegalArgumentException("Not a horizontal face: " + half);
        }
        return new Transformation(
                new Vector3f(moveX, 0.0f, moveZ),
                new AxisAngle4f(),
                new Vector3f(scaleX, 1.0f, scaleZ),
                new AxisAngle4f());
    }
}
