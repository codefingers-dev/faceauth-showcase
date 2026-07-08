package com.codefingers.FaceAuth.util;

import lombok.extern.slf4j.Slf4j;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Downscales/recompresses images so they stay within AWS Rekognition's
 * 5 MB byte-upload limit. Rekognition rejects images larger than 5,242,880
 * bytes before it even analyses the face, so oversized uploads must be
 * shrunk first rather than rejected.
 *
 * Strategy: if the image is already small enough, return it unchanged.
 * Otherwise progressively reduce JPEG quality, then dimensions, until the
 * encoded size fits under the limit.
 */
@Slf4j
public final class ImageResizer {

    private static final long MAX_BYTES = 5 * 1024 * 1024; // 5 MB (AWS limit)
    private static final long TARGET_BYTES = 4_500_000;    // aim a bit below the limit

    private ImageResizer() {
    }

    /**
     * Returns image bytes guaranteed to be <= 5 MB (best effort).
     * If the input is already small enough it is returned unchanged.
     */
    public static byte[] ensureUnderLimit(byte[] original) throws IOException {
        if (original.length <= TARGET_BYTES) {
            return original;
        }

        log.info("Image is {} bytes, downscaling to fit under {} bytes",
                original.length, MAX_BYTES);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(original));
        if (image == null) {
            // Not a decodable image; let the downstream validation handle it
            return original;
        }

        float quality = 0.9f;
        double scale = 1.0;

        // Try up to a handful of increasingly aggressive passes
        for (int attempt = 0; attempt < 8; attempt++) {
            BufferedImage scaled = (scale < 1.0) ? scaleImage(image, scale) : image;
            byte[] encoded = encodeJpeg(scaled, quality);

            log.info("Downscale attempt {}: scale={}, quality={}, size={} bytes",
                    attempt, scale, quality, encoded.length);

            if (encoded.length <= MAX_BYTES) {
                return encoded;
            }

            // First lower quality, then start shrinking dimensions
            if (quality > 0.5f) {
                quality -= 0.15f;
            } else {
                scale *= 0.8;
            }
        }

        // Last resort: hard shrink at low quality
        byte[] fallback = encodeJpeg(scaleImage(image, 0.4), 0.5f);
        log.warn("Fell back to aggressive downscale: {} bytes", fallback.length);
        return fallback;
    }

    private static BufferedImage scaleImage(BufferedImage src, double scale) {
        int w = Math.max(1, (int) (src.getWidth() * scale));
        int h = Math.max(1, (int) (src.getHeight() * scale));
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
        // Ensure no alpha channel (JPEG can't store it)
        BufferedImage rgb = image;
        if (image.getType() != BufferedImage.TYPE_INT_RGB) {
            rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.drawImage(image, 0, 0, null);
            g.dispose();
        }

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IOException("No JPEG writer available");
        }
        ImageWriter writer = writers.next();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }
}