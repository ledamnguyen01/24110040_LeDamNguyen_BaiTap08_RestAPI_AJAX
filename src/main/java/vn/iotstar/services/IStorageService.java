package vn.iotstar.services;

import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface IStorageService {

    void init();

    void delete(String storeFilename) throws Exception;

    void deleteQuietly(String storeFilename);

    void deleteAfterCommit(String storeFilename);

    void deleteOnRollback(String storeFilename);

    Path load(String filename);

    Resource loadAsResource(String filename);

    void store(MultipartFile file, String storeFilename);

    String getStorageFilename(MultipartFile file, String id);
}
