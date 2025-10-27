# ResMed File Share API - Code Submission

## Table of Contents
1. Project Overview
2. Design Decisions and Assumptions
3. Source Code
4. Testing
5. Running Instructions

## 1. Project Overview
A lightweight file-sharing REST API built with Spring Boot that provides file upload, download, and listing capabilities through RESTful endpoints.

## 2. Design Decisions and Assumptions

### Architecture Decisions
- Built using Spring Boot framework for rapid development and production-ready features
- RESTful API design following HTTP standards
- Stateless architecture without session management
- File metadata stored in JSON for simplicity and portability
- Local filesystem storage with UUID-based filenames

### Key Assumptions
- Running in a trusted environment (no authentication required)
- Single instance deployment
- File size limit of 20MB is sufficient
- No specific file type restrictions needed
- Basic error handling is sufficient for the use case

## 3. Source Code

### Main Application
```java
package com.resmed.fileshare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FileShareApplication {
    public static void main(String[] args) {
        SpringApplication.run(FileShareApplication.class, args);
    }
}
```

### Controller Layer
```java
package com.resmed.fileshare.controller;

import com.resmed.fileshare.model.FileMetadata;
import com.resmed.fileshare.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public ResponseEntity<FileMetadata> uploadFile(@RequestParam("file") MultipartFile file) throws IOException {
        FileMetadata metadata = fileService.saveFile(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(metadata);
    }

    @GetMapping
    public List<FileMetadata> listFiles() {
        return fileService.getAllFiles();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> downloadFile(@PathVariable String id) throws IOException {
        Path filePath = fileService.getFileById(id);
        FileSystemResource resource = new FileSystemResource(filePath);
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
```

### Service Layer
```java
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
```

### Model
```java
package com.resmed.fileshare.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileMetadata {
    private String id = UUID.randomUUID().toString();
    private String fileName;
    private long size;
    private Instant uploadTimestamp = Instant.now();
}
```

### Exception Handler
```java
package com.resmed.fileshare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> handleIO(IOException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneral(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Internal server error"));
    }
}
```

### Application Properties
```properties
# File size limits
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=20MB

# Upload directory
file.upload.dir=uploads
```

## 4. Testing

### Controller Tests
```java
package com.resmed.fileshare.controller;

import com.resmed.fileshare.model.FileMetadata;
import com.resmed.fileshare.service.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FileController.class)
public class FileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileService fileService;

    private FileMetadata testFile;

    @BeforeEach
    void setUp() {
        testFile = new FileMetadata();
        testFile.setId("test-id");
        testFile.setFileName("test.txt");
        testFile.setSize(1024L);
    }

    @Test
    void uploadFile_Success() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            "test content".getBytes()
        );

        when(fileService.saveFile(any())).thenReturn(testFile);

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("test-id"))
                .andExpect(jsonPath("$.fileName").value("test.txt"));
    }

    @Test
    void listFiles_Success() throws Exception {
        List<FileMetadata> files = Arrays.asList(testFile);
        when(fileService.getAllFiles()).thenReturn(files);

        mockMvc.perform(get("/files"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("test-id"))
                .andExpect(jsonPath("$[0].fileName").value("test.txt"));
    }

    @Test
    void downloadFile_Success() throws Exception {
        // Create a temporary file that actually exists
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());
        
        when(fileService.getFileById("test-id")).thenReturn(tempFile);

        mockMvc.perform(get("/files/test-id"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, 
                    containsString("attachment; filename=\"" + tempFile.getFileName().toString() + "\"")))
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM));
                
        Files.deleteIfExists(tempFile);
    }

    @Test
    void downloadFile_NotFound() throws Exception {
        when(fileService.getFileById("non-existent")).thenThrow(new IOException("File not found"));

        mockMvc.perform(get("/files/non-existent"))
                .andExpect(status().isBadRequest());
    }
}
```

### Service Tests
```java
package com.resmed.fileshare.service;

import com.resmed.fileshare.model.FileMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileServiceTest {

    private FileService fileService;
    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        Path uploadsDir = tempDir.resolve("uploads");
        Files.createDirectories(uploadsDir);
        // Create a fresh metadata file for each test
        Files.write(uploadsDir.resolve("metadata.json"), "[]".getBytes());
        fileService = new FileService(uploadsDir.toString());
    }

    @Test
    void saveFile_Success() throws IOException {
        // Create test file
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            "test content".getBytes()
        );

        FileMetadata metadata = fileService.saveFile(file);

        assertNotNull(metadata);
        assertNotNull(metadata.getId());
        assertEquals("test.txt", metadata.getFileName());
        assertEquals(12L, metadata.getSize()); // "test content".length()
    }

    @Test
    void getAllFiles_Success() throws IOException {
        // Save a test file first
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            "test content".getBytes()
        );
        FileMetadata saved = fileService.saveFile(file);

        // Get all files
        List<FileMetadata> files = fileService.getAllFiles();

        assertNotNull(files);
        assertFalse(files.isEmpty());
        assertEquals(1, files.size());
        assertEquals(saved.getId(), files.get(0).getId());
        assertEquals("test.txt", files.get(0).getFileName());
    }

    @Test
    void getFileById_Success() throws IOException {
        // Save a test file first
        String content = "test content";
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            content.getBytes()
        );
        FileMetadata savedFile = fileService.saveFile(file);

        // Get file path
        Path filePath = fileService.getFileById(savedFile.getId());

        assertTrue(Files.exists(filePath));
        assertEquals(content, Files.readString(filePath));
    }

    @Test
    void getFileById_NotFound() {
        assertThrows(IOException.class, () -> {
            fileService.getFileById("non-existent-id");
        });
    }
}
```

## 5. Running Instructions

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Building and Running
1. Clone the repository
2. Run `mvn clean install`
3. Run `mvn spring-boot:run`

### Testing
1. Run all tests: `mvn test`
2. Manual testing with curl:
```bash
# Upload
curl -F "file=@sample.txt" http://localhost:8080/files/upload

# List
curl http://localhost:8080/files

# Download (replace {id} with actual ID)
curl -O http://localhost:8080/files/{id}
```