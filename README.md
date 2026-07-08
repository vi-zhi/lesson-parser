# AI 教案解析平台 - 后端服务

## 1. 项目目标与业务场景

本项目是 AI 教育平台的核心后端模块之一，支持教师上传教案文件（PDF/DOC/DOCX），并通过 AI 自动解析教案内容，提取结构化信息（标题、年级学科、教学目标、关键词、摘要等）。

**业务场景：**
- 教师上传教案后，系统自动提取关键信息，便于后续检索和管理
- 支持 AI Provider 两种模式
- 完整的状态流转机制（待解析 → 解析中 → 解析成功/失败）

## 2. 技术栈说明

| 组件 | 技术选型                                        |
|------|---------------------------------------------|
| JDK | Java 17                                     |
| 框架 | Spring Boot 3.2.4                           |
| ORM | MyBatis Plus 3.5.5                          |
| 数据库 | MySQL 8.0                                   |
| 构建工具 | Maven 3.9                                   |
| 文件存储 | 本地目录                                        |
| 文件解析 | Apache POI (DOC/DOCX) + Apache PDFBox (PDF) |
| AI 解析 | Provider 接口 + deepseek 实现  |
| 日志 | SLF4J + Logback                             |

## 3. 启动方式

### 前置条件
1. 安装 Java 17+
2. 安装 MySQL 8.0
3. 安装 Maven 3.6+

### 启动步骤

```bash
# 1. 进入项目目录
cd lesson-parser

# 2. 初始化数据库
mysql -u root -p < sql/init.sql

# 3. 修改 application.yml 中的数据库连接信息（如需要）
# spring.datasource.username=root
# spring.datasource.password=你的密码

# 4. 编译打包
mvn clean package -DskipTests

# 5. 启动服务
java -jar target/lesson-parser-1.0.0.jar

# 或使用 Maven 直接运行
mvn spring-boot:run
```

服务默认运行在 `http://localhost:8080`

## 4. 数据库设计

### 表1：lesson_file（教案文件表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| file_name | VARCHAR(255) | 原始文件名 |
| file_type | VARCHAR(10) | 文件类型(pdf/doc/docx) |
| file_size | BIGINT | 文件大小(字节) |
| storage_path | VARCHAR(500) | 本地存储路径 |
| uploader | VARCHAR(100) | 上传人 |
| status | VARCHAR(20) | 状态(PENDING/PARSING/SUCCESS/FAILED) |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

### 表2：lesson_parse_result（解析结果表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| file_id | BIGINT | 外键，关联 lesson_file.id |
| title | VARCHAR(500) | 教案标题 |
| grade_subject | VARCHAR(100) | 年级学科 |
| teaching_objective | TEXT | 教学目标 |
| keywords | VARCHAR(1000) | 关键词 |
| summary | TEXT | 摘要 |
| model_name | VARCHAR(200) | 模型名称/Mock标识 |
| parse_duration_ms | BIGINT | 解析耗时(毫秒) |
| fail_reason | VARCHAR(1000) | 失败原因 |
| create_time | DATETIME | 创建时间 |

## 5. 接口说明

### 5.1 文件上传
```
POST /api/files/upload
Content-Type: multipart/form-data

参数:
- file: 文件（必填，仅允许 PDF/DOC/DOCX，最大 50MB）
- uploader: 上传人（可选，默认 anonymous）
```

**返回示例：**
```json
{
  "code": 200,
  "message": "上传成功",
  "data": {
    "fileId": 1,
    "fileName": "初中数学教案.pdf",
    "fileType": "pdf",
    "fileSize": 102400,
    "status": "PENDING",
    "message": "上传成功"
  }
}
```

### 5.2 文件列表
```
GET /api/files
```

**返回示例：**
```json
{
  "code": 200,
  "message": "查询成功",
  "data": [...],
  "total": 1
}
```

### 5.3 文件详情
```
GET /api/files/{id}
```

### 5.4 文件状态
```
GET /api/files/{id}/status
```

**返回示例：**
```json
{
  "code": 200,
  "message": "查询成功",
  "data": {
    "fileId": 1,
    "status": "PENDING"
  }
}
```

### 5.5 AI 解析
```
POST /api/files/{id}/parse
参数:
- uploader: 上传人（可选）
```

**状态流转：** PENDING → PARSING → SUCCESS / FAILED

**返回示例（解析成功）：**
```json
{
  "code": 200,
  "message": "解析成功",
  "data": {
    "title": "初中数学教案——一元二次方程",
    "gradeSubject": "七年级-数学",
    "teachingObjective": "掌握一元二次方程的求解方法；理解判别式的含义；能够运用公式法解方程",
    "keywords": "一元二次方程、求根公式、判别式、因式分解、配方法",
    "summary": "本教案围绕一元二次方程展开...",
    "modelName": "mock-llm-v1.0",
    "parseDurationMs": 1234
  }
}
```

### 5.6 查询解析结果
```
GET /api/files/{id}/parse-result
```

## 6. AI 工具使用说明

### 使用的 AI 工具

| 工具 | 用途 |
|------|------|
| Claude Code | 辅助生成项目骨架代码、Controller/Service/Mapper 层代码、SQL 建表语句、README 编写 |
| Claude | 架构设计建议、接口规范讨论、Provider 模式设计思路 |

### AI 辅助完成的内容
1. **项目结构设计**：基于 MyBatis Plus 的分层架构（Controller → Service → Mapper）
2. **Provider 模式实现**：AIProvider 接口 + MockAIProvider 实现，支持未来替换真实 LLM
3. **文件解析集成**：Apache POI + PDFBox 的文本提取方案
4. **异常处理体系**：全局异常处理器 + 业务异常枚举
5. **接口设计**：RESTful 风格接口，统一响应格式
6. **README 编写**：项目文档、接口说明、自测记录

### 人工检查和修改的内容
1. **文件提取逻辑**：发现 Apache POI 5.x 中 `HWPFDocument` 已从 `poi` 核心包移入独立的 `poi-scratchpad` 模块，修正了依赖引入和 import 路径
2. **状态流转设计**：手动调整了解析失败的异常处理流程，确保失败原因能正确写入数据库
3. **MockAIProvider**：根据需求设计了合理的 Mock 数据，使用 deepseek 模型模拟 AI 解析结果
4. **全局异常处理**：优化了统一响应格式，确保所有异常都返回一致的 JSON 结构
5. **AIProvider 注入**：简化了条件注解配置，使用 Spring 默认 Bean 注入策略


