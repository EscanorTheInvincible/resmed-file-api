package com.resmed.fileshare.service;

import com.resmed.fileshare.model.FileMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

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