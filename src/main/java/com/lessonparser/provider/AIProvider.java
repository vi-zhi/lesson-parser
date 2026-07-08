package com.lessonparser.provider;

import com.lessonparser.model.dto.ParseResultDTO;

public interface AIProvider {
    /**
     * Parse lesson plan content and return structured result
     */
    ParseResultDTO parse(String content, Long fileId);

    /**
     * Return the provider name / model identifier
     */
    String getName();
}
