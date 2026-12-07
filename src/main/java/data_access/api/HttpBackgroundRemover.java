package data_access.api;

import data_access.PngSignature;
import use_case.wardrobe.BackgroundRemover;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;

/** BackgroundRemover backed by POST /v1/remove-background (RMBG-1.4 on the server). */
public final class HttpBackgroundRemover implements BackgroundRemover {
    static final String PATH = "/v1/remove-background";
    static final String UNREADABLE = "The image could not be read. Please choose another image.";
    static final String UNSUPPORTED = "Choose a JPEG, PNG or WebP image.";

    private final WearHouseApiClient client;

    public HttpBackgroundRemover(WearHouseApiClient client) {
        this.client = client;
    }

    @Override public byte[] removeBackground(String sourceImagePath) {
        Path source;
        try {
            source = Path.of(sourceImagePath);
        } catch (InvalidPathException ex) {
            throw new IllegalArgumentException(UNREADABLE);
        }
        String contentType = contentType(source);
        byte[] photo;
        try {
            photo = Files.readAllBytes(source);
        } catch (IOException ex) {
            throw new IllegalArgumentException(UNREADABLE);
        }
        byte[] png = client.postImage(PATH, photo, contentType);
        if (!PngSignature.isPng(png)) {
            throw new IllegalStateException(WearHouseApiClient.INVALID_RESPONSE + " Expected a PNG.");
        }
        return png;
    }

    private static String contentType(Path source) {
        Path fileName = source.getFileName();
        String name = fileName == null ? "" : fileName.toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        throw new IllegalArgumentException(UNSUPPORTED);
    }
}
