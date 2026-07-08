package com.lessonparser.exception;

import lombok.Getter;

@Getter
public enum BusinessException {
    FILE_NOT_FOUND(404, "文件不存在"),
    FILE_TYPE_NOT_ALLOWED(400, "不支持的文件类型，仅允许 PDF、DOC、DOCX"),
    FILE_TOO_LARGE(400, "文件大小超过 50MB 限制"),
    FILE_UPLOAD_FAILED(500, "文件上传失败"),
    PARSE_NOT_STARTED(400, "文件尚未开始解析"),
    PARSE_IN_PROGRESS(400, "文件正在解析中，请稍后再查询"),
    PARSE_FAILED(500, "文件解析失败"),
    FILE_EMPTY(400, "上传文件为空");

    private final int code;
    private final String message;

    BusinessException(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
