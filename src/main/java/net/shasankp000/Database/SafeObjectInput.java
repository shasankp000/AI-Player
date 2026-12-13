package net.shasankp000.Database;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;

/**
 * Factory for {@link ObjectInputStream}s that only accept an allow-list of classes.
 * Prevents gadget-chain deserialization attacks when loading persisted AI state files.
 */
public final class SafeObjectInput {

    private static final ObjectInputFilter FILTER = ObjectInputFilter.Config.createFilter(
            "maxdepth=64;maxrefs=10000000;maxarray=100000000;"
                    + "net.shasankp000.**;"
                    + "java.lang.*;java.util.**;java.math.*;java.time.*;"
                    + "!*");

    private SafeObjectInput() {
    }

    public static ObjectInputStream open(InputStream in) throws IOException {
        ObjectInputStream ois = new ObjectInputStream(in);
        ois.setObjectInputFilter(FILTER);
        return ois;
    }
}
