package com.resmed.fileshare.controller;

import com.resmed.fileshare.model.FileMetadata;
import com.resmed.fileshare.service.FileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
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