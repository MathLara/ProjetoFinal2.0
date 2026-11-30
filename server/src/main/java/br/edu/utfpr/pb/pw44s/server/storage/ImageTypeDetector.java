package br.edu.utfpr.pb.pw44s.server.storage;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class ImageTypeDetector {

    public record DetectedImage(String contentType, String extension) {
    }

    private ImageTypeDetector() {
    }

    public static Optional<DetectedImage> detect(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            return Optional.empty();
        }
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return Optional.of(new DetectedImage("image/jpeg", "jpg"));
        }
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return Optional.of(new DetectedImage("image/png", "png"));
        }
        String start = new String(bytes, 0, 6, StandardCharsets.ISO_8859_1);
        if (start.equals("GIF87a") || start.equals("GIF89a")) {
            return Optional.of(new DetectedImage("image/gif", "gif"));
        }
        if (new String(bytes, 0, 4, StandardCharsets.ISO_8859_1).equals("RIFF")
                && new String(bytes, 8, 4, StandardCharsets.ISO_8859_1).equals("WEBP")) {
            return Optional.of(new DetectedImage("image/webp", "webp"));
        }
        return Optional.empty();
    }
}
