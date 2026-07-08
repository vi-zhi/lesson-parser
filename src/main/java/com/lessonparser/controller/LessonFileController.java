package com.lessonparser.controller;

import com.lessonparser.exception.GlobalException;
import com.lessonparser.model.dto.FileDTO;
import com.lessonparser.model.dto.FileUploadResponse;
import com.lessonparser.model.dto.ParseResultDTO;
import com.lessonparser.service.LessonFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class LessonFileController {

    private final LessonFileService lessonFileService;

    /**
     * POST /api/files/upload - Upload a lesson plan file
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "uploader", required = false, defaultValue = "anonymous") String uploader) {
        FileUploadResponse response = lessonFileService.uploadFile(file, uploader);
        Map<String, Object> body = new HashMap<>();
        body.put("code", 200);
        body.put("message", "上传成功");
        body.put("data", response);
        return ResponseEntity.ok(body);
    }

    /**
     * GET /api/files - List all files
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listFiles() {
        List<FileDTO> files = lessonFileService.listFiles();
        Map<String, Object> body = new HashMap<>();
        body.put("code", 200);
        body.put("message", "查询成功");
        body.put("data", files);
        body.put("total", files.size());
        return ResponseEntity.ok(body);
    }

    /**
     * GET /api/files/{id} - Get file detail
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getFile(@PathVariable Long id) {
        FileDTO file = lessonFileService.getFileById(id);
        Map<String, Object> body = new HashMap<>();
        body.put("code", 200);
        body.put("message", "查询成功");
        body.put("data", file);
        return ResponseEntity.ok(body);
    }

    /**
     * GET /api/files/{id}/status - Get file status
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> getStatus(@PathVariable Long id) {
        String status = lessonFileService.getFileStatus(id);
        Map<String, Object> body = new HashMap<>();
        body.put("code", 200);
        body.put("message", "查询成功");
        body.put("data", Map.of("fileId", id, "status", status));
        return ResponseEntity.ok(body);
    }

    /**
     * POST /api/files/{id}/parse - Trigger AI parsing
     */
    @PostMapping("/{id}/parse")
    public ResponseEntity<Map<String, Object>> parseFile(
            @PathVariable Long id,
            @RequestParam(value = "uploader", required = false, defaultValue = "anonymous") String uploader) {
        try {
            ParseResultDTO result = lessonFileService.parseFile(id, uploader);
            Map<String, Object> body = new HashMap<>();
            body.put("code", 200);
            body.put("message", "解析成功");
            body.put("data", result);
            return ResponseEntity.ok(body);
        } catch (GlobalException e) {
            Map<String, Object> body = new HashMap<>();
            body.put("code", e.getCode());
            body.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }

    /**
     * GET /api/files/{id}/parse-result - Get parse result
     */
    @GetMapping("/{id}/parse-result")
    public ResponseEntity<Map<String, Object>> getParseResult(@PathVariable Long id) {
        try {
            ParseResultDTO result = lessonFileService.getParseResult(id);
            Map<String, Object> body = new HashMap<>();
            body.put("code", 200);
            body.put("message", "查询成功");
            body.put("data", result);
            return ResponseEntity.ok(body);
        } catch (GlobalException e) {
            Map<String, Object> body = new HashMap<>();
            body.put("code", e.getCode());
            body.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(body);
        }
    }
}
