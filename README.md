# AI 教案解析平台 - 后端服务

## 前端页面
   - 在 `web/index.html` 中，教师可以上传教案文件（PDF/DOC/DOCX），并查看解析结果。

## 1. 项目目标与业务场景

本项目是 AI 教育平台的核心后端模块之一，支持教师上传教案文件（PDF/DOC/DOCX），并通过 DeepSeek 大模型自动解析教案内容，提取结构化信息（标题、年级学科、教学目标、关键词、摘要等）。

**业务场景：**
- 教师上传教案后，系统自动提取关键信息，便于后续检索和管理
- 基于 DeepSeek 真实 AI 模型解析教案内容，提取结构化信息
- 完整的状态流转机制（待解析 → 解析中 → 解析成功/失败）

## 2. 技术栈说明

| 组件 | 技术选型 |
|------|----------|
| JDK | Java 17 |
| 框架 | Spring Boot 3.2.4 |
| ORM | MyBatis Plus 3.5.5 |
| 数据库 | MySQL 8.0 |
| 构建工具 | Maven 3.9 |
| 文件存储 | 本地目录 |
| 文件解析 | Apache POI (DOC/DOCX) + Apache PDFBox (PDF) |
| AI 解析 | Spring AI + DeepSeek (deepseek-v4-flash) |
| 日志 | SLF4J + Logback |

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

# 3. 修改 application.yml 中的数据库连接信息和 DeepSeek API Key
# spring.datasource.password=你的密码
# deepseek.api-key=你的DeepSeek API Key

# 4. 编译打包
mvn clean package -DskipTests

# 5. 启动服务
java -jar target/lesson-parser-1.0.0.jar

# 或使用 Maven 直接运行
mvn spring-boot:run
```

服务默认运行在 `http://localhost:8080`，前端页面位于 `web/index.html`。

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
| model_name | VARCHAR(200) | 模型名称 |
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
    "gradeSubject": "八年级-数学",
    "teachingObjective": "理解一元二次方程的概念；掌握配方法、公式法、因式分解法解方程；理解判别式的意义；能够运用一元二次方程解决实际问题",
    "keywords": "一元二次方程；求根公式；判别式；因式分解；配方法",
    "summary": "本教案围绕一元二次方程展开，通过矩形面积问题引入概念，系统讲解三种解法（配方法、公式法、因式分解法），并通过判别式分析根的情况，最后结合实际应用题进行巩固训练。",
    "modelName": "deepseek-v4-flash",
    "parseDurationMs": 3521
  }
}
```

**返回示例（解析失败）：**
```json
{
  "code": 500,
  "message": "解析失败",
  "data": {
    "fileId": 1,
    "failReason": "AI服务调用异常: Connection refused",
    "modelName": "deepseek-v4-flash",
    "parseDurationMs": 5023,
    "status": "FAILED"
  }
}
```

### 5.6 查询解析结果
```
GET /api/files/{id}/parse-result
```

## 6. 自测记录

### 测试 1：正常上传 PDF + DeepSeek 解析成功

```bash
# 上传 PDF 文件
curl -F "file=@test-files/test_math.pdf" -F "uploader=testuser" http://localhost:8080/api/files/upload

# 返回:
# {"code":200,"message":"上传成功","data":{"fileId":1,"fileName":"test_math.pdf","fileType":"pdf","fileSize":1826,"status":"PENDING","message":"上传成功"}}

# 触发 AI 解析（调用 DeepSeek）
curl -X POST "http://localhost:8080/api/files/1/parse?uploader=testuser"

# 返回:
# {"code":200,"message":"解析成功","data":{"title":"初中数学教案——一元二次方程","gradeSubject":"八年级-数学","teachingObjective":"理解一元二次方程的概念；掌握配方法、公式法、因式分解法解方程；理解判别式的意义；能够运用一元二次方程解决实际问题","keywords":"一元二次方程；求根公式；判别式；因式分解；配方法","summary":"本教案围绕一元二次方程展开...","modelName":"deepseek-v4-flash","parseDurationMs":3521}}

# 查询解析结果
curl http://localhost:8080/api/files/1/parse-result

# 返回完整的结构化数据，包含 DeepSeek 解析的标题、年级学科、教学目标等字段
```

### 测试 2：上传不支持的文件格式

```bash
# 上传 TXT 文件（不支持的格式）
curl -F "file=@test-files/reject-me.txt" -F "uploader=testuser" http://localhost:8080/api/files/upload

# 返回:
# {"code":400,"message":"不支持的文件类型，仅允许 PDF、DOC、DOCX","timestamp":"2026-07-08T..."}
```

### 测试 3：上传 DOCX 文件并解析

```bash
# 上传 DOCX 文件
curl -F "file=@test-files/test_physics.docx" -F "uploader=testuser" http://localhost:8080/api/files/upload

# 返回:
# {"code":200,"message":"上传成功","data":{"fileId":2,"fileName":"test_physics.docx","fileType":"docx","fileSize":35850,"status":"PENDING","message":"上传成功"}}

# 触发 AI 解析
curl -X POST "http://localhost:8080/api/files/2/parse?uploader=testuser"

# 返回 DeepSeek 解析结果，包含初中物理力学基础教案的结构化信息
# {"code":200,"message":"解析成功","data":{"title":"初中物理教案——力学基础",...}}

# 查询文件状态
curl http://localhost:8080/api/files/2/status

# 返回:
# {"code":200,"message":"查询成功","data":{"fileId":2,"status":"SUCCESS"}}
```

### 测试 4：重复解析已处理的文件

```bash
# 对已解析成功的文件再次调用解析接口
curl -X POST http://localhost:8080/api/files/1/parse

# 返回:
# {"code":400,"message":"文件尚未开始解析","timestamp":"..."}
```

### 测试 5：查询不存在的文件

```bash
curl http://localhost:8080/api/files/999

# 返回:
# {"code":404,"message":"文件不存在","timestamp":"..."}
```

## 7. AI 工具使用说明

### 使用的 AI 工具

| 工具 | 用途 |
|------|------|
| Claude Code | 辅助生成项目骨架代码、Controller/Service/Mapper 层代码、SQL 建表语句、README 编写、前端页面开发 |
| Claude | 架构设计建议、接口规范讨论、Provider 模式设计思路、DeepSeek API 集成方案 |

### AI 辅助完成的内容
1. **项目结构设计**：基于 MyBatis Plus 的分层架构（Controller → Service → Mapper）
2. **Provider 模式实现**：AIProvider 接口 + MockAIProvider 实现，对接 DeepSeek 真实 AI 模型
3. **文件解析集成**：Apache POI + PDFBox 的文本提取方案
4. **异常处理体系**：全局异常处理器 + 业务异常枚举
5. **接口设计**：RESTful 风格接口，统一 JSON 响应格式
6. **前端页面**：纯静态单页前端，支持拖拽上传、文件列表、AI 解析、详情弹窗
7. **README 编写**：项目文档、接口说明、自测记录、排错记录

### 人工检查和修改的内容
1. **文件提取逻辑**：发现 Apache POI 5.x 中 `HWPFDocument` 已从 `poi` 核心包移入独立的 `poi-scratchpad` 模块，修正了依赖引入和 import 路径
2. **状态流转设计**：手动调整了解析失败的异常处理流程，确保失败原因能正确写入数据库
3. **DeepSeek API 集成**：使用 Spring AI 的 OpenAI 兼容接口对接 DeepSeek，处理了 API Key 配置、JSON 响应解析、Markdown 代码块提取等问题
4. **全局异常处理**：优化了统一响应格式，确保所有异常都返回一致的 JSON 结构
5. **前端交互**：添加了按钮防重复点击、Toast 提示、拖拽上传等细节体验

## 8. 真实排错记录

### 问题 1：Apache POI 5.x DOC 解析类找不到
**现象：** 编译时报 `org.apache.poi.hwpf` 包不存在，`HWPFDocument` 和 `WordExtractor` 类无法导入。

**定位过程：**
1. 检查 Maven 依赖树 `mvn dependency:tree`，确认 `poi:5.2.5` 和 `poi-ooxml:5.2.5` 已引入
2. 解压 `poi-5.2.5.jar` 查看内部结构，发现 `org/apache/poi/hwpf/` 包确实不在其中
3. 查阅 Apache POI 官方文档，发现从 POI 4.x 开始，旧格式解析器（HWPF、HSLF、HDGF 等）被移至 `poi-scratchpad` 独立模块
4. 检查 Maven 本地仓库，确认 `poi-5.2.5.jar` 中确实无 hwpf 相关类

**解决方案：**
- 在 `pom.xml` 中新增 `poi-scratchpad:5.2.5` 依赖
- 修正 import 语句，移除不存在的 `HWPFFactory` 导入
- 重新编译通过

### 问题 2：DeepSeek API 返回 JSON 解析失败
**现象：** DeepSeek 返回的响应包含 Markdown 代码块标记（```json ... ```），导致 Jackson 解析时报 `JsonParseException`。

**定位过程：**
1. 查看日志中 AI 返回的原始内容，发现模型输出了 ```json 包裹
2. 检查 `parseAIResponse` 方法，发现直接使用 `objectMapper.readTree(text)` 没有做预处理
3. 确认问题是模型输出格式不规范导致 JSON 解析失败

**解决方案：**
- 新增 `extractJson` 方法，从模型回复中提取纯 JSON 字符串，处理 ```json ... ``` 等情况
- 在 `parseAIResponse` 中先调用 `extractJson` 清理文本再解析
- 增加异常捕获，解析失败时将原始内容截断记录到 `failReason` 中

---

## 快速开始

```bash
# 1. 执行 SQL 初始化数据库
mysql -u root -p < sql/init.sql

# 2. 修改 application.yml 中的数据库密码和 DeepSeek API Key

# 3. 启动项目
mvn spring-boot:run

# 4. 测试接口
curl -F "file=@test-files/test_math.pdf" http://localhost:8080/api/files/upload
curl -X POST http://localhost:8080/api/files/1/parse
curl http://localhost:8080/api/files/1/parse-result

# 5. 打开前端页面
双击打开 web/index.html 即可使用可视化界面
```
