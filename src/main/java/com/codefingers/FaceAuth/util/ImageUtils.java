package com.codefingers.FaceAuth.util.image;

import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

/**
 * Utility for image processing operations
 */
public final class ImageUtils {

    private static final int THUMBNAIL_WIDTH = 200;
    private static final int THUMBNAIL_HEIGHT = 200;

    private ImageUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Converts MultipartFile to Base64
     */
    public static String toBase64(MultipartFile file) throws IOException {
        return Base64.getEncoder().encodeToString(file.getBytes());
    }

    /**
     * Converts Base64 to byte array
     */
    public static byte[] fromBase64(String base64) {
        return Base64.getDecoder().decode(base64);
    }

    /**
     * Gets image dimensions without loading entire image
     */
    public static Dimension getImageDimensions(MultipartFile file) throws IOException {
        BufferedImage image = ImageIO.read(file.getInputStream());
        if (image == null) {
            throw new IOException("Cannot read image file");
        }
        return new Dimension(image.getWidth(), image.getHeight());
    }

    /**
     * Checks if image has minimum resolution
     */
    public static boolean hasMinimumResolution(MultipartFile file, int minWidth, int minHeight) {
        try {
            Dimension dim = getImageDimensions(file);
            return dim.width >= minWidth && dim.height >= minHeight;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Creates thumbnail from image
     */
    public static byte[] createThumbnail(MultipartFile file) throws IOException {
        BufferedImage original = ImageIO.read(file.getInputStream());
        if (original == null) {
            throw new IOException("Cannot read image file");
        }

        // Calculate scaling
        double scaleX = (double) THUMBNAIL_WIDTH / original.getWidth();
        double scaleY = (double) THUMBNAIL_HEIGHT / original.getHeight();
        double scale = Math.min(scaleX, scaleY);

        int newWidth = (int) (original.getWidth() * scale);
        int newHeight = (int) (original.getHeight() * scale);

        // Create thumbnail
        BufferedImage thumbnail = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = thumbnail.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
        g2d.dispose();

        // Convert to byte array
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(thumbnail, "jpg", baos);
        return baos.toByteArray();
    }

    /**
     * Estimates image file size after compression
     */
    public static long estimateCompressedSize(MultipartFile file, float quality) throws IOException {
        // Rough estimation: JPEG at 0.8 quality = ~15% of uncompressed
        BufferedImage image = ImageIO.read(file.getInputStream());
        long uncompressed = (long) image.getWidth() * image.getHeight() * 3; // RGB
        return (long) (uncompressed * quality * 0.15);
    }

    /**
     * Calculates average brightness of image (0-255)
     */
    public static double calculateBrightness(BufferedImage image) {
        long sum = 0;
        int pixelCount = 0;

        // Sample every 10th pixel for performance
        for (int x = 0; x < image.getWidth(); x += 10) {
            for (int y = 0; y < image.getHeight(); y += 10) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Calculate luminance
                sum += (int) (0.299 * r + 0.587 * g + 0.114 * b);
                pixelCount++;
            }
        }

        return (double) sum / pixelCount;
    }
}
