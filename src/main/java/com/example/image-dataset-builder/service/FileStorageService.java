package com.example.veb.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
    private final Path uploadDir;

    public FileStorageService(@Value("${file.upload-dir:uploads}") String uploadDir) throws IOException {
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    @SuppressWarnings("all")
    public String storeFile(MultipartFile file) throws IOException {
        String original = StringUtils.cleanPath(file.getOriginalFilename());
        String ext = "";
        int i = original.lastIndexOf('.');
        if (i >= 0) ext = original.substring(i);
        String filename = UUID.randomUUID().toString() + ext;
        Path target = this.uploadDir.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString();
    }

    public String storeStream(java.io.InputStream inputStream, String originalFilename) throws IOException {
        String original = StringUtils.cleanPath(originalFilename == null ? "file" : originalFilename);
        String ext = "";
        int i = original.lastIndexOf('.');
        if (i >= 0) ext = original.substring(i);
        String filename = UUID.randomUUID().toString() + ext;
        Path target = this.uploadDir.resolve(filename);
        // copy from provided stream to target (will copy until stream end)
        Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString();
    }

    public boolean deleteFile(String pathStr) {
        try {
            if (pathStr == null) return false;
            Path path = Path.of(pathStr);
            return Files.deleteIfExists(path);
        } catch (Exception e) {
            return false;
        }
    }
}
