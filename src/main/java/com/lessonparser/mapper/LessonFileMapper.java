package com.lessonparser.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lessonparser.model.entity.LessonFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LessonFileMapper extends BaseMapper<LessonFile> {
}
