package br.edu.utfpr.pb.pw44s.server.storage;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class DocumentTypeDetector {

    public record DetectedDocument(String contentType, String extension) {
        public boolean isPdf() {
            return "application/pdf".equals(contentType);
        }
    }

    private DocumentTypeDetector() {
    }

    public static Optional<DetectedDocument> detect(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            return Optional.empty();
        }
        if (new String(bytes, 0, 5, StandardCharsets.ISO_8859_1).equals("%PDF-")) {
            return Optional.of(new DetectedDocument("application/pdf", "pdf"));
        }
        return ImageTypeDetector.detect(bytes)
                .filter(image -> image.contentType().equals("image/jpeg") || image.contentType().equals("image/png"))
                .map(image -> new DetectedDocument(image.contentType(), image.extension()));
    }
}
