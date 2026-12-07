package vn.iotstar.controllers.api;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.apache.commons.io.FilenameUtils;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.iotstar.services.IStorageService;

@RestController
@RequestMapping(path = "/api/files")
@Tag(name = "File API", description = "Phục vụ tệp hình ảnh đã tải lên từ thư mục storage")
public class FileAPIController {

    private final IStorageService storageService;

    public FileAPIController(IStorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping("/{filename:.+}")
    @Operation(summary = "Xem hình ảnh theo tên tệp")
    public ResponseEntity<Resource> serveFile(@PathVariable("filename") String filename) {
        Resource file = storageService.loadAsResource(filename);
        String contentType = resolveMediaType(filename);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFilename() + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(file);
    }

    private String resolveMediaType(String filename) {
        String ext = FilenameUtils.getExtension(filename).toLowerCase(Locale.ROOT);
        return switch (ext) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG_VALUE;
            case "png" -> MediaType.IMAGE_PNG_VALUE;
            case "gif" -> MediaType.IMAGE_GIF_VALUE;
            case "webp" -> "image/webp";
            default -> {
                try {
                    Path path = storageService.load(filename);
                    String probed = Files.probeContentType(path);
                    yield probed != null ? probed : MediaType.APPLICATION_OCTET_STREAM_VALUE;
                } catch (IOException ignored) {
                    yield MediaType.APPLICATION_OCTET_STREAM_VALUE;
                }
            }
        };
    }
}
