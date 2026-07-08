package com.lessonparser.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("lesson_parse_result")
public class LessonParseResult {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private String title;
    private String gradeSubject;
    private String teachingObjective;
    private String keywords;
    private String summary;
    private String modelName;
    private Long parseDurationMs;
    private String failReason;
    private LocalDateTime createTime;
}
