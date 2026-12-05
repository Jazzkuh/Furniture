package com.jazzkuh.furniture.modules.configuration;

import com.jazzkuh.furniture.FurniturePlugin;
import com.jazzkuh.furniture.utils.configuration.ConfigurateConfig;
import lombok.Getter;

@Getter
public class DefaultConfiguration extends ConfigurateConfig {
    private final String version;

    private final String mongoConnectionString;

    public DefaultConfiguration() {
        super(FurniturePlugin.getInstance().getDataPath(), "config.yml");

        this.version = this.rootNode.node("_version").getString("1");

        this.mongoConnectionString = this.rootNode.node("mongodb", "url").getString("mongodb://user:password@localhost:27017/furniture_data?authSource=admin");
    }
}
