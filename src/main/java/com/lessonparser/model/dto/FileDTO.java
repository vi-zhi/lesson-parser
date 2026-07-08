package com.lessonparser.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileDTO {
    private Long id;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String storagePath;
    private String uploader;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
