package com.lessonparser.service;

public interface FileContentExtractor {
    /**
     * Extract text content from uploaded file
     */
    String extractContent(String filePath, String fileType);
}
