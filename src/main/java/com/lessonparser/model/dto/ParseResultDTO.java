package com.lessonparser.model.dto;

import lombok.Data;

@Data
public class ParseResultDTO {
    private Long fileId;
    private String title;
    private String gradeSubject;
    private String teachingObjective;
    private String keywords;
    private String summary;
    private String modelName;
    private Long parseDurationMs;
    private String failReason;
    private String status;
}
