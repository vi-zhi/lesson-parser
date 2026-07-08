package com.lessonparser.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lessonparser.model.entity.LessonParseResult;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LessonParseResultMapper extends BaseMapper<LessonParseResult> {
}
