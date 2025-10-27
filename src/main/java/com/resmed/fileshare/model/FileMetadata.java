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
