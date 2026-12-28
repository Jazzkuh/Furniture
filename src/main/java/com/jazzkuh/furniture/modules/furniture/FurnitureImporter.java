package com.jazzkuh.furniture.modules.furniture;

import com.jazzkuh.furniture.FurniturePlugin;
import com.jazzkuh.furniture.framework.furniture.FurniturePlacement;
import com.jazzkuh.furniture.framework.furniture.FurnitureSize;
import com.jazzkuh.furniture.modules.data.DataModule;
import com.jazzkuh.furniture.modules.furniture.models.FurnitureModel;
import com.jazzkuh.furniture.utils.ChatUtils;
import com.jazzkuh.furniture.utils.ItemBuilder;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
public final class FurnitureImporter {
    private final FurnitureModule furnitureModule;
    private final DataModule dataModule;

    public void importAll(CommandSender sender) {
        File folder = new File(FurniturePlugin.getInstance().getDataFolder(), "import");
        folder.mkdirs();

        File[] files = folder.listFiles((_, name) -> name.endsWith(".yml") || name.endsWith(".yaml"));
        if (files == null || files.length == 0) {
            sender.sendMessage(ChatUtils.prefix("Furniture", "<error>There are no yaml files in the import folder of the plugin."));
            return;
        }

        Set<String> identifiers = new HashSet<>();
        for (File file : files) {
            this.importFile(sender, file, identifiers);
        }
    }

    private void importFile(CommandSender sender, File file, Set<String> identifiers) {
        List<FurnitureModel> furnitureModels = new ArrayList<>();
        List<String> problems = new ArrayList<>();

        try {
            ConfigurationNode rootNode = YamlConfigurationLoader.builder().path(file.toPath()).build().load();
            boolean overwrite = rootNode.node("overwrite").getBoolean(false);

            for (Map.Entry<Object, ? extends ConfigurationNode> entry : rootNode.node("furniture").childrenMap().entrySet()) {
                String identifier = entry.getKey().toString();
                ConfigurationNode node = entry.getValue().mergeFrom(rootNode.node("defaults"));

                if (identifier.contains(" ")) {
                    problems.add(identifier + ": an identifier can't contain spaces");
                    continue;
                }

                if (!overwrite && furnitureModule.getFurnitureModels().containsKey(identifier)) {
                    problems.add(identifier + ": already exists, add 'overwrite: true' to the file to replace it");
                    continue;
                }

                if (identifiers.contains(identifier)) {
                    problems.add(identifier + ": is also in another file");
                    continue;
                }

                String model = node.node("model").getString();
                int customModelData = node.node("custom_model_data").getInt(0);
                if (model == null && customModelData == 0) {
                    problems.add(identifier + ": has no model or custom_model_data");
                    continue;
                }

                if (model != null && !Key.parseable(model)) {
                    problems.add(identifier + ": invalid model " + model);
                    continue;
                }

                Material material = Material.matchMaterial(node.node("material").getString("STICK"));
                if (material == null || !material.isItem() || material.isAir()) {
                    problems.add(identifier + ": invalid material " + node.node("material").getString());
                    continue;
                }

                double scale = node.node("scale").getDouble(0.5);
                if (scale <= 0) {
                    problems.add(identifier + ": scale has to be higher than 0");
                    continue;
                }

                String hexColor = node.node("color").getString();
                TextColor color = hexColor == null ? null : TextColor.fromHexString(hexColor);
                if (hexColor != null && color == null) {
                    problems.add(identifier + ": invalid color " + hexColor);
                    continue;
                }

                FurniturePlacement placement;
                FurnitureSize furnitureSize;
                try {
                    placement = FurniturePlacement.valueOf(node.node("placement").getString("FLOOR").toUpperCase(Locale.ROOT));
                    furnitureSize = FurnitureSize.valueOf(node.node("size").getString("SMALL").toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    problems.add(identifier + ": placement is floor, wall or ceiling and size is small or large");
                    continue;
                }

                ItemBuilder itemBuilder = new ItemBuilder(material)
                        .setName("<primary>" + node.node("name").getString(identifier))
                        .addLoreLine("<gray>Click to place furniture.")
                        .setNBT("furniture_identifier", identifier)
                        .setNBT("furniture_transparent", node.node("transparent").getBoolean(true))
                        .setNBT("furniture_scale", scale)
                        .setNBT("furniture_size", furnitureSize.name())
                        .setNBT("furniture_placement", placement.name());

                if (customModelData != 0) itemBuilder.setCustomModelData(customModelData);
                if (model != null) itemBuilder.itemModel(model);
                if (color != null) itemBuilder.setColor(Color.fromRGB(color.value()));

                FurnitureModel furnitureModel = new FurnitureModel(identifier);
                furnitureModel.setItemStack(itemBuilder.toItemStack());
                furnitureModels.add(furnitureModel);
            }
        } catch (ConfigurateException exception) {
            problems.add("the file isn't valid yaml: " + exception.getMessage());
        }

        if (problems.isEmpty() && furnitureModels.isEmpty()) {
            problems.add("the file has no furniture");
        }

        if (!problems.isEmpty()) {
            sender.sendMessage(ChatUtils.prefix("Furniture", "<error>Imported nothing from <white>%1<error>, the file is kept:", file.getName()));
            for (String problem : problems) {
                sender.sendMessage(ChatUtils.format("<dark_gray>- <gray>" + problem));
            }
            return;
        }

        furnitureModels.forEach(furnitureModel -> identifiers.add(furnitureModel.getKey()));
        CompletableFuture.allOf(furnitureModels.stream().map(dataModule.getMongoScope()::saveAsync).toArray(CompletableFuture[]::new)).whenComplete((_, throwable) -> Bukkit.getScheduler().runTask(FurniturePlugin.getInstance(), () -> {
            if (throwable != null) {
                sender.sendMessage(ChatUtils.prefix("Furniture", "<error>There was an error saving the furniture from <white>%1<error>, the file is kept.", file.getName()));
                throwable.printStackTrace();
                return;
            }

            for (FurnitureModel furnitureModel : furnitureModels) {
                furnitureModule.getFurnitureModels().put(furnitureModel.getKey(), furnitureModel);
            }

            try {
                Files.delete(file.toPath());
                sender.sendMessage(ChatUtils.prefix("Furniture", "<gray>Imported <primary>%1 <gray>furniture from <white>%2<gray>.", furnitureModels.size(), file.getName()));
            } catch (IOException exception) {
                sender.sendMessage(ChatUtils.prefix("Furniture", "<warning>Imported <white>%1 <warning>furniture, but <white>%2 <warning>couldn't be deleted.", furnitureModels.size(), file.getName()));
            }
        }));
    }
}
