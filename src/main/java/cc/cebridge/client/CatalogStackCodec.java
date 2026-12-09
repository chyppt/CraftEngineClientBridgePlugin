package cc.cebridge.client;

import net.momirealms.craftengine.bukkit.util.ItemStackUtils;
import org.bukkit.inventory.ItemStack;
import java.io.*;
import java.util.zip.*;

/** CraftEngine saves an unnamed compound. Minecraft's catalog readers expect a named root. */
public final class CatalogStackCodec {
    private CatalogStackCodec() {}

    public static byte[] encode(ItemStack item) {
        byte[] encoded = ItemStackUtils.toBytes(item);
        try (var input = new GZIPInputStream(new ByteArrayInputStream(encoded))) {
            var bytes = new ByteArrayOutputStream(encoded.length + 8);
            try (var output = new GZIPOutputStream(bytes)) {
                int type = input.read();
                if (type != 10) throw new IOException("Expected NBT compound");
                output.write(type);
                output.write(0);
                output.write(0);
                input.transferTo(output);
            }
            return bytes.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not encode catalog item", failure);
        }
    }
}
