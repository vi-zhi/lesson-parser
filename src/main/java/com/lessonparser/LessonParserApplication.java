package com.lessonparser;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = {
        org.springframework.ai.autoconfigure.openai.OpenAiAutoConfiguration.class
})
@MapperScan("com.lessonparser.mapper")
public class LessonParserApplication {
    public static void main(String[] args) {
        SpringApplication.run(LessonParserApplication.class, args);
    }
}
