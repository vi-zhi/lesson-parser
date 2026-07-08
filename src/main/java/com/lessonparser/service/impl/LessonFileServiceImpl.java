package com.lessonparser.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lessonparser.exception.BusinessException;
import com.lessonparser.exception.GlobalException;
import com.lessonparser.mapper.LessonFileMapper;
import com.lessonparser.mapper.LessonParseResultMapper;
import com.lessonparser.model.dto.*;
import com.lessonparser.model.entity.LessonFile;
import com.lessonparser.model.entity.LessonParseResult;
import com.lessonparser.mock.MockAIProvider;
import com.lessonparser.provider.AIProvider;
import com.lessonparser.service.FileContentExtractor;
import com.lessonparser.service.LessonFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LessonFileServiceImpl implements LessonFileService {

    private final LessonFileMapper lessonFileMapper;
    private final LessonParseResultMapper parseResultMapper;
    private final FileContentExtractor contentExtractor;
    private final AIProvider aiProvider;

    @Value("${lesson.parser.upload-dir:./uploads}")
    private String uploadDir;

    private static final List<String> ALLOWED_TYPES = List.of("pdf", "doc", "docx");
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB

    @Override
    @Transactional
    public FileUploadResponse uploadFile(MultipartFile file, String uploader) {
        if (file == null || file.isEmpty()) {
            throw new GlobalException(BusinessException.FILE_EMPTY);
        }

        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new GlobalException(BusinessException.FILE_TOO_LARGE);
        }

        // Determine file type from extension
        String originalFileName = file.getOriginalFilename();
        String fileType = "";
        if (originalFileName != null && originalFileName.contains(".")) {
            fileType = originalFileName.substring(originalFileName.lastIndexOf(".") + 1).toLowerCase();
        }

        if (!ALLOWED_TYPES.contains(fileType)) {
            throw new GlobalException(BusinessException.FILE_TYPE_NOT_ALLOWED);
        }

        // Save file to disk (use absolute path to avoid CWD issues)
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        if (!Files.exists(uploadPath)) {
            try {
                Files.createDirectories(uploadPath);
            } catch (IOException e) {
                throw new GlobalException(BusinessException.FILE_UPLOAD_FAILED);
            }
        }

        String savedFileName = UUID.randomUUID().toString() + "." + fileType;
        Path savedPath = uploadPath.resolve(savedFileName).toAbsolutePath().normalize();
        try {
            file.transferTo(savedPath.toFile());
        } catch (IOException e) {
            log.error("Failed to save file", e);
            throw new GlobalException(BusinessException.FILE_UPLOAD_FAILED);
        }

        // Save record to DB
        LessonFile lessonFile = new LessonFile();
        lessonFile.setFileName(originalFileName);
        lessonFile.setFileType(fileType);
        lessonFile.setFileSize((long) file.getSize());
        lessonFile.setStoragePath(savedPath.toString());
        lessonFile.setUploader(uploader != null ? uploader : "anonymous");
        lessonFile.setStatus("PENDING");
        lessonFile.setCreateTime(LocalDateTime.now());
        lessonFile.setUpdateTime(LocalDateTime.now());
        lessonFileMapper.insert(lessonFile);

        log.info("File uploaded successfully: id={}, name={}, size={}",
                lessonFile.getId(), lessonFile.getFileName(), lessonFile.getFileSize());

        FileUploadResponse response = new FileUploadResponse();
        response.setFileId(lessonFile.getId());
        response.setFileName(lessonFile.getFileName());
        response.setFileType(lessonFile.getFileType());
        response.setFileSize(lessonFile.getFileSize());
        response.setStatus(lessonFile.getStatus());
        response.setMessage("上传成功");
        return response;
    }

    @Override
    public List<FileDTO> listFiles() {
        LambdaQueryWrapper<LessonFile> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(LessonFile::getCreateTime);
        List<LessonFile> files = lessonFileMapper.selectList(wrapper);
        return files.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public FileDTO getFileById(Long id) {
        LessonFile file = lessonFileMapper.selectById(id);
        if (file == null) {
            throw new GlobalException(BusinessException.FILE_NOT_FOUND);
        }
        return toDTO(file);
    }

    @Override
    public String getFileStatus(Long id) {
        LessonFile file = lessonFileMapper.selectById(id);
        if (file == null) {
            throw new GlobalException(BusinessException.FILE_NOT_FOUND);
        }
        return file.getStatus();
    }

    @Override
    @Transactional
    public ParseResultDTO parseFile(Long id, String uploader) {
        LessonFile file = lessonFileMapper.selectById(id);
        if (file == null) {
            throw new GlobalException(BusinessException.FILE_NOT_FOUND);
        }

        if (!"PENDING".equals(file.getStatus())) {
            throw new GlobalException(BusinessException.PARSE_NOT_STARTED);
        }

        // Update status to parsing
        file.setStatus("PARSING");
        file.setUpdateTime(LocalDateTime.now());
        lessonFileMapper.updateById(file);

        try {
            // Extract text content
            String content = contentExtractor.extractContent(file.getStoragePath(), file.getFileType());

            // Call AI provider to parse
            long startTime = System.currentTimeMillis();
            ParseResultDTO parseResult = aiProvider.parse(content, id);
            long duration = System.currentTimeMillis() - startTime;
            parseResult.setParseDurationMs(duration);

            // Save parse result
            saveParseResult(file.getId(), parseResult);

            // Update file status
            file.setStatus("SUCCESS");
            file.setUpdateTime(LocalDateTime.now());
            lessonFileMapper.updateById(file);

            log.info("File parsed successfully: id={}, provider={}", id, aiProvider.getName());
            return parseResult;

        } catch (Exception e) {
            log.error("File parsing failed: id={}", id, e);
            // Update file status to failed
            file.setStatus("FAILED");
            file.setUpdateTime(LocalDateTime.now());
            lessonFileMapper.updateById(file);

            // Save failure result
            ParseResultDTO errorResult = new ParseResultDTO();
            errorResult.setFileId(id);
            errorResult.setFailReason("解析异常: " + e.getMessage());
            errorResult.setModelName(aiProvider.getName());
            saveParseResult(file.getId(), errorResult);

            throw new GlobalException(BusinessException.PARSE_FAILED);
        }
    }

    @Override
    public ParseResultDTO getParseResult(Long id) {
        LessonFile file = lessonFileMapper.selectById(id);
        if (file == null) {
            throw new GlobalException(BusinessException.FILE_NOT_FOUND);
        }

        if ("PARSING".equals(file.getStatus())) {
            throw new GlobalException(BusinessException.PARSE_IN_PROGRESS);
        }

        ParseResultDTO dto = new ParseResultDTO();
        dto.setStatus(file.getStatus());

        if ("SUCCESS".equals(file.getStatus()) || "FAILED".equals(file.getStatus())) {
            LambdaQueryWrapper<LessonParseResult> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LessonParseResult::getFileId, id);
            wrapper.orderByDesc(LessonParseResult::getCreateTime);
            wrapper.last("LIMIT 1");

            LessonParseResult result = parseResultMapper.selectOne(wrapper);
            if (result != null) {
                dto.setTitle(result.getTitle());
                dto.setGradeSubject(result.getGradeSubject());
                dto.setTeachingObjective(result.getTeachingObjective());
                dto.setKeywords(result.getKeywords());
                dto.setSummary(result.getSummary());
                dto.setModelName(result.getModelName());
                dto.setParseDurationMs(result.getParseDurationMs());
                dto.setFailReason(result.getFailReason());
                dto.setFileId(result.getFileId());
            }
        } else {
            dto.setFailReason("文件尚未解析，当前状态: " + file.getStatus());
        }

        return dto;
    }

    private void saveParseResult(Long fileId, ParseResultDTO dto) {
        LessonParseResult result = new LessonParseResult();
        result.setFileId(fileId);
        result.setTitle(dto.getTitle());
        result.setGradeSubject(dto.getGradeSubject());
        result.setTeachingObjective(dto.getTeachingObjective());
        result.setKeywords(dto.getKeywords());
        result.setSummary(dto.getSummary());
        result.setModelName(dto.getModelName());
        result.setParseDurationMs(dto.getParseDurationMs());
        result.setFailReason(dto.getFailReason());
        result.setCreateTime(LocalDateTime.now());
        parseResultMapper.insert(result);
    }

    private FileDTO toDTO(LessonFile file) {
        FileDTO dto = new FileDTO();
        dto.setId(file.getId());
        dto.setFileName(file.getFileName());
        dto.setFileType(file.getFileType());
        dto.setFileSize(file.getFileSize());
        dto.setStoragePath(file.getStoragePath());
        dto.setUploader(file.getUploader());
        dto.setStatus(file.getStatus());
        dto.setCreateTime(file.getCreateTime());
        dto.setUpdateTime(file.getUpdateTime());
        return dto;
    }
}
