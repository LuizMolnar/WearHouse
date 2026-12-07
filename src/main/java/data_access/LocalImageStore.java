package data_access;

import use_case.wardrobe.ImageStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.UUID;

/** Saves clothing pictures as PNG files in a local folder. */
public final class LocalImageStore implements ImageStore {
    private final Path directory;

    public LocalImageStore(Path directory) {
        this.directory = directory;
    }

    @Override public String storePng(byte[] png) {
        if (!PngSignature.isPng(png)) {
            throw new IllegalArgumentException("The processed image is not a valid PNG. Please retry.");
        }
        try {
            Files.createDirectories(directory);
            Path destination = directory.resolve(UUID.randomUUID() + ".png");
            Files.write(destination, png);
            return destination.toAbsolutePath().toString();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Only deletes PNGs directly inside this store's folder, never the user's own files. */
    @Override public void delete(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return;
        }
        Path file;
        try {
            file = Path.of(storedPath).toAbsolutePath().normalize();
        } catch (InvalidPathException ex) {
            return;
        }
        Path parent = file.getParent();
        if (parent != null && parent.equals(folder()) && isPng(file)) {
            tryDelete(file);
        }
    }

    private Path folder() {
        return directory.toAbsolutePath().normalize();
    }

    private static boolean isPng(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(".png");
    }

    /** Best effort: a file that cannot be deleted now (e.g. locked) is simply left behind. */
    private static boolean tryDelete(Path file) {
        try {
            return Files.deleteIfExists(file);
        } catch (IOException ex) {
            return false;
        }
    }
}
