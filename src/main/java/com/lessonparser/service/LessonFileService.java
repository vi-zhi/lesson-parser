package com.lessonparser.service;

import com.lessonparser.model.dto.FileDTO;
import com.lessonparser.model.dto.FileUploadResponse;
import com.lessonparser.model.dto.ParseResultDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface LessonFileService {
    FileUploadResponse uploadFile(MultipartFile file, String uploader);
    List<FileDTO> listFiles();
    FileDTO getFileById(Long id);
    String getFileStatus(Long id);
    ParseResultDTO parseFile(Long id, String uploader);
    ParseResultDTO getParseResult(Long id);
}
