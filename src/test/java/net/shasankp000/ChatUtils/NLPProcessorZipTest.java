package net.shasankp000.ChatUtils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NLPProcessorZipTest {

    private static Path zipOf(Path dir, String entryName, String content) throws IOException {
        Path zip = dir.resolve("test.zip");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bytes)) {
            zos.putNextEntry(new ZipEntry(entryName));
            zos.write(content.getBytes());
            zos.closeEntry();
        }
        Files.write(zip, bytes.toByteArray());
        return zip;
    }

    @Test
    void extractsNormalEntries(@TempDir Path tmp) throws IOException {
        Path zip = zipOf(tmp, "sub/file.txt", "hello");
        Path out = tmp.resolve("out");
        NLPProcessor.extractZipSafely(zip, out);
        assertEquals("hello", Files.readString(out.resolve("sub/file.txt")));
    }

    @Test
    void rejectsZipSlipEntries(@TempDir Path tmp) throws IOException {
        Path zip = zipOf(tmp, "../evil.txt", "pwned");
        Path out = tmp.resolve("out");
        assertThrows(IOException.class, () -> NLPProcessor.extractZipSafely(zip, out));
        assertFalse(Files.exists(tmp.resolve("evil.txt")));
    }
}
