package com.jazzkuh.furniture.utils.serialization;

import lombok.experimental.UtilityClass;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

@UtilityClass
public class ItemstackSerialization {
    private static final int LINE_LENGTH = 76;
    private static final byte[] LINE_SEPARATOR = "\n".getBytes(StandardCharsets.US_ASCII);

    public static String serialize(ItemStack[] items) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            DataOutputStream output = new DataOutputStream(outputStream);
            output.writeInt(items.length);

            for (ItemStack item : items) {
                if (item == null) {
                    output.writeInt(0);
                    continue;
                }

                byte[] bytes = item.serializeAsBytes();
                output.writeInt(bytes.length);
                output.write(bytes);
            }

            Base64.Encoder encoder = Base64.getMimeEncoder(LINE_LENGTH, LINE_SEPARATOR);
            return encoder.encodeToString(outputStream.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("Error while writing itemstack", e);
        }
    }

    public static String serialize(ItemStack item) {
        return serialize(new ItemStack[] { item });
    }

    public static ItemStack[] deserialize(String encodedItems) {
        byte[] bytes = Base64.getMimeDecoder().decode(encodedItems);

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes)) {
            DataInputStream input = new DataInputStream(inputStream);
            int count = input.readInt();
            ItemStack[] items = new ItemStack[count];

            for (int i = 0; i < count; i++) {
                int length = input.readInt();
                if (length == 0) continue;

                byte[] itemBytes = new byte[length];
                input.readFully(itemBytes);
                items[i] = ItemStack.deserializeBytes(itemBytes);
            }

            return items;
        } catch (IOException e) {
            throw new RuntimeException("Error while reading itemstack", e);
        }
    }

    @Nullable
    public static ItemStack deserializeItemStack(String base64) {
        return Arrays.stream(deserialize(base64)).findFirst().orElse(null);
    }
}
