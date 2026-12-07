package vn.iotstar.services.impl;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;

import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import vn.iotstar.configs.StorageProperties;
import vn.iotstar.exceptions.StorageException;
import vn.iotstar.exceptions.StorageFileNotFoundException;
import vn.iotstar.services.IStorageService;

@Service
public class FileSystemStorageServiceImpl implements IStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileSystemStorageServiceImpl.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final Path rootLocation;

    public FileSystemStorageServiceImpl(StorageProperties properties) {
        if (properties.getLocation() == null || properties.getLocation().isBlank()) {
            throw new StorageException("Thư mục lưu trữ (storage.location) không được để trống.");
        }
        this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
    }

    @Override
    public String getStorageFilename(MultipartFile file, String id) {
        String ext = FilenameUtils.getExtension(file.getOriginalFilename());
        String normalizedExt = (ext == null) ? "" : ext.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(normalizedExt)) {
            throw new StorageException("Định dạng tệp không hợp lệ. Chỉ chấp nhận: jpg, jpeg, png, gif, webp.");
        }
        return "p" + id + "." + normalizedExt;
    }

    @Override
    public void store(MultipartFile file, String storeFilename) {
        if (file == null || file.isEmpty()) {
            throw new StorageException("Không thể lưu tệp rỗng.");
        }
        if (!StringUtils.hasText(storeFilename)) {
            throw new StorageException("Tên tệp lưu trữ không hợp lệ.");
        }

        String ext = FilenameUtils.getExtension(storeFilename).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new StorageException("Định dạng tệp không hợp lệ. Chỉ chấp nhận: jpg, jpeg, png, gif, webp.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new StorageException("Loại tệp không hợp lệ. Vui lòng chọn tệp hình ảnh (image/*).");
        }

        Path destinationFile = resolveSafePath(storeFilename);

        try {
            byte[] bytes = file.getBytes();
            if (!isRealImage(bytes, ext)) {
                throw new StorageException("Nội dung tệp không phải là hình ảnh hợp lệ.");
            }
            Files.createDirectories(rootLocation);
            Files.write(destinationFile, bytes);
        } catch (StorageException e) {
            throw e;
        } catch (IOException e) {
            throw new StorageException("Không thể lưu tệp: " + storeFilename, e);
        }
    }

    @Override
    public Resource loadAsResource(String filename) {
        try {
            Path file = resolveSafePath(filename);
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new StorageFileNotFoundException("Không tìm thấy hoặc không thể đọc tệp: " + filename);
        } catch (StorageException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageFileNotFoundException("Không thể đọc tệp: " + filename, e);
        }
    }

    @Override
    public Path load(String filename) {
        return resolveSafePath(filename);
    }

    @Override
    public void delete(String storeFilename) throws Exception {
        if (!StringUtils.hasText(storeFilename)) {
            return;
        }
        Path destinationFile = resolveSafePath(storeFilename);
        Files.deleteIfExists(destinationFile);
    }

    @Override
    public void deleteQuietly(String storeFilename) {
        if (!StringUtils.hasText(storeFilename)) {
            return;
        }
        try {
            delete(storeFilename);
        } catch (Exception e) {
            log.warn("Không thể xóa tệp {}: {}", storeFilename, e.getMessage());
        }
    }

    @Override
    public void deleteAfterCommit(String storeFilename) {
        if (!StringUtils.hasText(storeFilename)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteQuietly(storeFilename);
                }
            });
        } else {
            deleteQuietly(storeFilename);
        }
    }

    @Override
    public void deleteOnRollback(String storeFilename) {
        if (!StringUtils.hasText(storeFilename)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                        deleteQuietly(storeFilename);
                    }
                }
            });
        }
    }

    @Override
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new StorageException("Không thể khởi tạo thư mục lưu trữ: " + rootLocation, e);
        }
    }

    private Path resolveSafePath(String filename) {
        if (!StringUtils.hasText(filename) || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new StorageException("Tên tệp chứa đường dẫn không hợp lệ: " + filename);
        }
        Path destinationFile = this.rootLocation.resolve(filename).normalize().toAbsolutePath();
        if (!destinationFile.startsWith(this.rootLocation)
                || destinationFile.equals(this.rootLocation)
                || !destinationFile.getParent().equals(this.rootLocation)) {
            throw new StorageException("Không được phép truy cập tệp ngoài thư mục lưu trữ.");
        }
        return destinationFile;
    }

    private boolean isRealImage(byte[] bytes, String ext) throws IOException {
        if (bytes == null || bytes.length < 12) {
            return false;
        }
        if ("webp".equals(ext)) {
            String riff = new String(bytes, 0, 4, StandardCharsets.US_ASCII);
            String webp = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
            return "RIFF".equals(riff) && "WEBP".equals(webp);
        }
        return ImageIO.read(new ByteArrayInputStream(bytes)) != null;
    }
}
