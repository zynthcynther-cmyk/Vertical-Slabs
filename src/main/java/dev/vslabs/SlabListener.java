package dev.vslabs;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

public final class SlabListener implements Listener {

    private final SlabItems items;
    private final SlabManager manager;

    public SlabListener(SlabItems items, SlabManager manager) {
        this.items = items;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        EquipmentSlot hand = event.getHand();
        ItemStack item = event.getItem();
        Material slab = items.read(item);
        if (hand == null || slab == null) {
            return;
        }

        // Never let vanilla place the real (horizontal) slab from this item.
        event.setUseItemInHand(Event.Result.DENY);
        if (event.useInteractedBlock() == Event.Result.DENY) {
            return; // another plugin (protection, etc.) denied the click
        }

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        BlockFace face = event.getBlockFace();
        if (clicked == null) {
            return;
        }
        if (player.getGameMode() == GameMode.ADVENTURE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        // Let chests, doors, etc. handle the click unless the player is sneaking.
        if (clicked.getType().isInteractable() && !player.isSneaking()) {
            return;
        }

        Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
        if (!target.isReplaceable()) {
            return;
        }
        World world = target.getWorld();
        if (target.getY() < world.getMinHeight() || target.getY() >= world.getMaxHeight()
                || !world.getWorldBorder().isInside(target.getLocation())) {
            return;
        }
        if (blockedByEntity(target)) {
            return;
        }

        BlockFace half = chooseHalf(event, player, face);

        // Place a temporary barrier so other plugins see a real block placement.
        BlockState replaced = target.getState();
        target.setType(Material.BARRIER, false);
        BlockPlaceEvent placeEvent = new BlockPlaceEvent(target, replaced, clicked, item, player, true, hand);
        Bukkit.getPluginManager().callEvent(placeEvent);
        if (placeEvent.isCancelled() || !placeEvent.canBuild()) {
            replaced.update(true, false);
            return;
        }

        manager.spawn(target, slab, half);

        if (hand == EquipmentSlot.OFF_HAND) {
            player.swingOffHand();
        } else {
            player.swingMainHand();
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            ItemStack inHand = player.getInventory().getItem(hand);
            inHand.setAmount(inHand.getAmount() - 1);
            player.getInventory().setItem(hand, inHand.getAmount() <= 0 ? null : inHand);
        }
    }

    /** Survival players get an instant break, because a barrier block is normally unbreakable. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        if (manager.find(event.getBlock()) != null) {
            event.setInstaBreak(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Interaction marker = manager.find(event.getBlock());
        if (marker == null) {
            return;
        }
        // We remove the slab ourselves so the barrier never turns into a normal drop.
        event.setCancelled(true);
        boolean drop = event.getPlayer().getGameMode() != GameMode.CREATIVE && event.isDropItems();
        manager.remove(marker, drop);
    }

    private static boolean blockedByEntity(Block target) {
        BoundingBox box = BoundingBox.of(target);
        for (Entity entity : target.getWorld().getNearbyEntities(box)) {
            if (entity instanceof LivingEntity living
                    && !(living instanceof Player player && player.getGameMode() == GameMode.SPECTATOR)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Side faces: the slab hugs the block that was clicked.
     * Top / bottom faces: the slab fills the half of the block that was clicked.
     */
    private static BlockFace chooseHalf(PlayerInteractEvent event, Player player, BlockFace face) {
        if (face != BlockFace.UP && face != BlockFace.DOWN) {
            return face.getOppositeFace();
        }
        Vector position = event.getClickedPosition();
        if (position != null) {
            double dx = position.getX() - 0.5;
            double dz = position.getZ() - 0.5;
            if (Math.abs(dx) > 0.1 || Math.abs(dz) > 0.1) {
                if (Math.abs(dx) > Math.abs(dz)) {
                    return dx > 0 ? BlockFace.EAST : BlockFace.WEST;
                }
                return dz > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
            }
        }
        BlockFace facing = player.getFacing();
        return switch (facing) {
            case NORTH, SOUTH, EAST, WEST -> facing;
            default -> BlockFace.NORTH;
        };
    }
}
