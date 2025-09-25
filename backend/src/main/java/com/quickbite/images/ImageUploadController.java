package com.quickbite.images;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Set;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

@RestController
@RequestMapping("/images")
public class ImageUploadController {

    @Value("${app.images.upload-dir:uploads/images}")
    private String uploadDir;
    @Value("${app.images.max-width:2000}")
    private int maxWidth;
    @Value("${app.images.max-height:2000}")
    private int maxHeight;

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE_BYTES = 2 * 1024 * 1024; // 2 MB

    public record UploadResponse(String url, String filename, long size) {}

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public UploadResponse upload(@RequestPart("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("No file provided");
        if (file.getSize() > MAX_SIZE_BYTES) throw new IllegalArgumentException("File too large (max 2MB)");
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Unsupported file type");
        }

        // Dimension validation
        try {
            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) throw new IllegalArgumentException("Invalid image file");
            int w = image.getWidth();
            int h = image.getHeight();
            if (w > maxWidth || h > maxHeight) {
                throw new IllegalArgumentException("Image dimensions exceed maximum " + maxWidth + "x" + maxHeight);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read image for validation", e);
        }

        String ext = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };

        String cleanBase = StringUtils.cleanPath(file.getOriginalFilename());
        if (cleanBase == null || cleanBase.isBlank()) cleanBase = "image";
        String base = cleanBase.replaceAll("[^a-zA-Z0-9-_]", "_");
        String filename = base + "_" + Instant.now().toEpochMilli() + ext;

        Path dir = Paths.get(uploadDir);
        Files.createDirectories(dir);
        Path target = dir.resolve(filename);
        file.transferTo(target.toFile());

        String url = "/" + uploadDir.replace('\\','/').replaceAll("^/+", "") + "/" + filename;
        return new UploadResponse(url, filename, file.getSize());
    }
}