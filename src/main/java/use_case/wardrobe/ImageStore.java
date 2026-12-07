package use_case.wardrobe;

/** Port for keeping the app's own copy of each clothing picture. */
public interface ImageStore {
    /**
     * Saves a PNG (already background-free) into app storage.
     * @return the stored file's path
     * @throws IllegalArgumentException if the bytes are not a PNG
     */
    String storePng(byte[] png);

    /**
     * Deletes a picture that {@link #storePng(byte[])} saved. Best effort: paths it did not
     * create, or that are already gone, are left alone, and it never throws.
     */
    void delete(String storedPath);
}
