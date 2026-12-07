package data_access;

import use_case.wardrobe.BackgroundRemover;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * TEMPORARY stand-in used when the Wear House API is not configured: it only converts
 * the photo to PNG and does NOT remove the background.
 */
public final class PassThroughBackgroundRemover implements BackgroundRemover {
    private static final String UNREADABLE = "The image could not be read. Please choose another image.";

    @Override public byte[] removeBackground(String sourceImagePath) {
        BufferedImage image;
        try {
            Path source = Path.of(sourceImagePath);
            image = Files.isRegularFile(source) ? ImageIO.read(source.toFile()) : null;
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException(UNREADABLE);
        }
        if (image == null) {
            throw new IllegalArgumentException(UNREADABLE);
        }
        try {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(image, "png", png);
            return png.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
