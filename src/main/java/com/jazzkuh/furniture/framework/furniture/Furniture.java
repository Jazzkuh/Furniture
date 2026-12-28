package com.jazzkuh.furniture.framework.furniture;

import com.jazzkuh.furniture.utils.LocationUtils;
import com.jazzkuh.furniture.utils.PersistentData;
import lombok.Getter;
import lombok.SneakyThrows;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Getter
public class Furniture {
    private final ItemStack itemStack;
    private final String identifier;
    private final FurnitureSize furnitureSize;
    private final Boolean transparent;
    private final double scale;
    private final FurniturePlacement placement;

    @SneakyThrows
    public Furniture(ItemStack itemStack) {
        this.itemStack = itemStack;

        this.identifier = PersistentData.getString(itemStack, "furniture_identifier");
        this.furnitureSize = FurnitureSize.valueOf(PersistentData.getString(itemStack, "furniture_size"));
        this.transparent = PersistentData.getBoolean(itemStack, "furniture_transparent");

        Double scale = PersistentData.getDouble(itemStack, "furniture_scale");
        this.scale = scale != null ? scale : 0.5D;

        String placement = PersistentData.getString(itemStack, "furniture_placement");
        this.placement = placement != null ? FurniturePlacement.valueOf(placement) : FurniturePlacement.FLOOR;
    }

    public void placeBlock(Location location) {
        Location blockLocation = location.clone().getBlock().getRelative(BlockFace.UP).getLocation();
        if (blockLocation.getBlock().getType() != Material.AIR) return;

        ItemDisplay itemDisplay = location.getWorld().spawn(location.clone().add(0, 2.35D, 0), ItemDisplay.class);
        itemDisplay.setInvulnerable(true);
        itemDisplay.setGravity(false);
        itemDisplay.setItemStack(this.getItemStack());
        itemDisplay.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
        itemDisplay.setViewRange(0.595F);
        itemDisplay.setRotation(location.getYaw(), location.getPitch());
        itemDisplay.setTransformationMatrix(new Matrix4f().scale((float) scale));

        if (!transparent) {
            blockLocation.getBlock().setType(Material.BARRIER);
            if (furnitureSize == FurnitureSize.LARGE)
                blockLocation.getBlock().getRelative(BlockFace.UP).setType(Material.BARRIER);
        }

        PersistentDataContainer persistentDataContainer = itemDisplay.getPersistentDataContainer();
        persistentDataContainer.set(new NamespacedKey("furniture", "identifier"), PersistentDataType.STRING, this.getIdentifier());
        persistentDataContainer.set(new NamespacedKey("furniture", "blocklocation"), PersistentDataType.STRING, LocationUtils.toString(blockLocation));
        persistentDataContainer.set(new NamespacedKey("furniture", "size"), PersistentDataType.STRING, this.getFurnitureSize().name());
        persistentDataContainer.set(new NamespacedKey("furniture", "transparent"), PersistentDataType.STRING, transparent.toString());
        persistentDataContainer.set(new NamespacedKey("furniture", "scale"), PersistentDataType.DOUBLE, scale);
    }

    public void placeSurface(Block block, BlockFace blockFace, float yaw) {
        Location location = block.getLocation().add(0.5D, 0.5D, 0.5D).add(blockFace.getDirection().multiply(-0.49D));
        if (this.placement == FurniturePlacement.WALL) {
            location.setDirection(blockFace.getDirection());
        } else {
            location.setYaw(yaw);
            location.setPitch(90);
        }

        ItemDisplay itemDisplay = block.getWorld().spawn(location, ItemDisplay.class);
        itemDisplay.setInvulnerable(true);
        itemDisplay.setGravity(false);
        itemDisplay.setItemStack(this.getItemStack());
        itemDisplay.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        itemDisplay.setViewRange(0.595F);
        itemDisplay.setRotation(location.getYaw(), location.getPitch());
        itemDisplay.setTransformationMatrix(new Matrix4f().scale((float) this.scale));

        if (!this.transparent) {
            block.setType(Material.BARRIER);
            if (this.furnitureSize == FurnitureSize.LARGE) {
                block.getRelative(this.placement == FurniturePlacement.WALL ? BlockFace.UP : BlockFace.DOWN).setType(Material.BARRIER);
            }
        }

        PersistentDataContainer persistentDataContainer = itemDisplay.getPersistentDataContainer();
        persistentDataContainer.set(new NamespacedKey("furniture", "identifier"), PersistentDataType.STRING, this.getIdentifier());
        persistentDataContainer.set(new NamespacedKey("furniture", "blocklocation"), PersistentDataType.STRING, LocationUtils.toString(block.getLocation()));
        persistentDataContainer.set(new NamespacedKey("furniture", "size"), PersistentDataType.STRING, this.getFurnitureSize().name());
        persistentDataContainer.set(new NamespacedKey("furniture", "transparent"), PersistentDataType.STRING, this.transparent.toString());
        persistentDataContainer.set(new NamespacedKey("furniture", "scale"), PersistentDataType.DOUBLE, this.scale);
        persistentDataContainer.set(new NamespacedKey("furniture", "placement"), PersistentDataType.STRING, this.placement.name());
        persistentDataContainer.set(new NamespacedKey("furniture", "face"), PersistentDataType.STRING, blockFace.name());
    }
}
