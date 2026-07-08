package com.codefingers.FaceAuth.util;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Utility for file operations
 */
public final class FileUtils {

    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir");

    private FileUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Generates unique filename
     */
    public static String generateUniqueFileName(String originalFilename) {
        String extension = getFileExtension(originalFilename);
        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        return System.currentTimeMillis() + "_" + uniqueId + extension;
    }

    /**
     * Gets file extension with dot
     */
    public static String getFileExtension(String filename) {
        if (filename == null) return "";
        int lastDotIndex = filename.lastIndexOf('.');
        return lastDotIndex > 0 ? filename.substring(lastDotIndex) : "";
    }

    /**
     * Saves MultipartFile to temp directory
     */
    public static Path saveToTemp(MultipartFile file) throws IOException {
        String filename = generateUniqueFileName(file.getOriginalFilename());
        Path tempPath = Paths.get(TEMP_DIR, filename);
        Files.write(tempPath, file.getBytes());
        return tempPath;
    }

    /**
     * Deletes temporary file
     */
    public static boolean deleteTempFile(Path path) {
        try {
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Gets human-readable file size
     */
    public static String getReadableFileSize(long size) {
        if (size <= 0) return "0 B";

        String[] units = {"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));

        return String.format("%.1f %s",
                size / Math.pow(1024, digitGroups),
                units[digitGroups]);
    }
}
