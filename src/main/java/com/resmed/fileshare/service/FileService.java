package com.resmed.fileshare.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resmed.fileshare.model.FileMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class FileService {

    private final Path uploadDir;
    private final File metadataFile;
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    private final Map<String, FileMetadata> metadataMap = new HashMap<>();

    public FileService(@Value("${file.upload.dir:uploads}") String uploadDir) throws IOException {
        this.uploadDir = Paths.get(uploadDir);
        this.metadataFile = this.uploadDir.resolve("metadata.json").toFile();
        if (!Files.exists(this.uploadDir)) Files.createDirectories(this.uploadDir);
        loadMetadata();
    }

    public FileMetadata saveFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new IOException("File is empty");
        if (file.getSize() > 20 * 1024 * 1024) throw new IOException("File exceeds 20MB limit");

        FileMetadata metadata = new FileMetadata();
        metadata.setFileName(file.getOriginalFilename());
        metadata.setSize(file.getSize());

        Path filePath = uploadDir.resolve(metadata.getId() + "_" + metadata.getFileName());
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        metadataMap.put(metadata.getId(), metadata);
        saveMetadata();
        return metadata;
    }

    public List<FileMetadata> getAllFiles() {
        return new ArrayList<>(metadataMap.values());
    }

    public Path getFileById(String id) throws IOException {
        FileMetadata metadata = metadataMap.get(id);
        if (metadata == null) throw new IOException("File not found");
        return uploadDir.resolve(id + "_" + metadata.getFileName());
    }

    private void loadMetadata() {
        try {
            if (metadataFile.exists()) {
                List<FileMetadata> list = mapper.readValue(metadataFile, new TypeReference<>() {});
                list.forEach(meta -> metadataMap.put(meta.getId(), meta));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void saveMetadata() {
        try (FileOutputStream fos = new FileOutputStream(metadataFile)) {
            mapper.writerWithDefaultPrettyPrinter().writeValue(fos, metadataMap.values());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
