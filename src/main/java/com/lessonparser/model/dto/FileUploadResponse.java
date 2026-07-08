package com.lessonparser.model.dto;

import lombok.Data;

@Data
public class FileUploadResponse {
    private Long fileId;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String status;
    private String message;
}
