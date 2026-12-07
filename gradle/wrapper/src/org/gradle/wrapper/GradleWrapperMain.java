package org.gradle.wrapper;

import java.io.InputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.StandardOpenOption;
import java.util.Properties;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipEntry;

/**
 * Portable Gradle bootstrap generated for these educational projects.
 * Downloads a pinned, SHA-256 verified official Gradle ZIP on first run.
 * It is NOT the upstream Gradle Wrapper JAR; see BOOTSTRAP_README.md.
 */
public final class GradleWrapperMain {
    private static final String EXPECTED_URL =
        "https://services.gradle.org/distributions/gradle-8.13-bin.zip";
    private static final String SHA256 =
        "20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78";

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(System.getProperty("user.dir"));
        Path propsPath = root.resolve("gradle/wrapper/gradle-wrapper.properties");
        if (!Files.isRegularFile(propsPath)) {
            throw new IOException("Run gradlew from its project root: " + propsPath);
        }
        Properties props = new Properties();
        try (InputStream input = Files.newInputStream(propsPath)) {
            props.load(input);
        }
        String url = props.getProperty("distributionUrl", "");
        if (!EXPECTED_URL.equals(url)) {
            throw new SecurityException("Unexpected Gradle distribution URL: " + url);
        }
        if (args.length == 1 && args[0].equals("--wrapper-info")) {
            System.out.println("Portable Gradle bootstrap for 8.13 (not upstream wrapper JAR)");
            System.out.println("Verified ZIP SHA-256: " + SHA256);
            return;
        }
        Path cache = Paths.get(System.getProperty("user.home"),
            ".gradle", "portable-wrapper", "gradle-8.13");
        Files.createDirectories(cache);
        Path executable = cache.resolve("gradle-8.13/bin/" +
            (System.getProperty("os.name").toLowerCase().contains("win") ? "gradle.bat" : "gradle"));
        Path lockPath = cache.resolve(".download.lock");
        try (FileChannel fc = FileChannel.open(lockPath,
               StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock lock = fc.lock()) {
            if (!Files.isRegularFile(executable)) {
                Path zip = Files.createTempFile(cache, "gradle-", ".zip");
                try {
                    System.out.println("Downloading official Gradle 8.13 and checking SHA-256…");
                    URLConnection connection = new URL(url).openConnection();
                    connection.setConnectTimeout(60000);
                    connection.setReadTimeout(120000);
                    try (InputStream input = connection.getInputStream()) {
                        Files.copy(input, zip, StandardCopyOption.REPLACE_EXISTING);
                    }
                    String actual = hexSha256(zip);
                    if (!SHA256.equals(actual)) {
                        throw new SecurityException("Gradle ZIP SHA-256 mismatch: " + actual);
                    }
                    unzipSafely(zip, cache);
                    executable.toFile().setExecutable(true, false);
                } finally {
                    Files.deleteIfExists(zip);
                }
            }
        }
        if (!Files.isRegularFile(executable)) {
            throw new IOException("Gradle executable missing after extraction: " + executable);
        }
        List<String> command = new ArrayList<>();
        command.add(executable.toAbsolutePath().toString());
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command)
            .directory(root.toFile()).inheritIO().start();
        System.exit(process.waitFor());
    }

    private static String hexSha256(Path zip) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(zip)) {
            byte[] buffer = new byte[65536];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : digest.digest()) sb.append(String.format("%02x", b & 255));
        return sb.toString();
    }

    private static void unzipSafely(Path zip, Path cache) throws IOException {
        try (ZipInputStream zin = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry entry;
            while ((entry = zin.getNextEntry()) != null) {
                Path target = cache.resolve(entry.getName()).normalize();
                if (!target.startsWith(cache)) throw new IOException("Unsafe ZIP entry");
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zin, target, StandardCopyOption.REPLACE_EXISTING);
                }
                zin.closeEntry();
            }
        }
    }
}
