package com.lessonparser.mock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lessonparser.model.dto.ParseResultDTO;
import com.lessonparser.provider.AIProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockAIProvider implements AIProvider {
    private static final String MODEL_ID = "deepseek-v4-flash";

    @Value("${deepseek.api-key:}")
    private String apiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 懒加载，避免无配置时报错
    private volatile OpenAiChatModel chatModel;

    /**
     * 获取聊天模型
     *
     * @return {@link OpenAiChatModel}
     */
    private ChatModel getChatModel() {

                    OpenAiApi openAiApi = OpenAiApi.builder()
                            .baseUrl("https://api.deepseek.com")
                            .apiKey(apiKey)
                            .completionsPath("/v1/chat/completions")
                            .embeddingsPath("/v1/embeddings")
                            .build();
                    ChatModel chatModel = OpenAiChatModel.builder()
                            .openAiApi(openAiApi)
                            .defaultOptions(OpenAiChatOptions.builder()
                                    .model(MODEL_ID)
                                    .build())
                            .build();
        return chatModel;
    }

    @Override
    public ParseResultDTO parse(String content, Long fileId) {
        long startTime = System.currentTimeMillis();
        ParseResultDTO result = new ParseResultDTO();
        result.setFileId(fileId);
        result.setModelName(MODEL_ID);

        log.info("[DashScope] Parsing file {} with Spring AI", fileId);

        try {
            String systemPrompt =
                    "你是一个教案解析助手。请仔细阅读输入的教案内容，提取以下信息并以严格的JSON格式返回（只返回JSON，不要其他文字）：" +
                    "{" +
                    "\"title\":\"教案标题\"," +
                    "\"gradeSubject\":\"年级-科目\"," +
                    "\"teachingObjective\":\"教学目标（用分号分隔的多条目标合并为一行文本）\"," +
                    "\"keywords\":\"关键词（用顿号分隔）\"," +
                    "\"summary\":\"内容摘要\"" +
                    "}";

            String userPrompt = "请解析以下教案内容：\n\n" + content;

            String fullMessage = "[System] " + systemPrompt + "\n\n[User] " + userPrompt;

            String aiResponse = getChatModel().call(fullMessage);
            log.info("[DashScope] AI response: {}", aiResponse);
            result = parseAIResponse(aiResponse, fileId, startTime);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            result.setFailReason("AI服务调用异常: " + e.getMessage());
            result.setParseDurationMs(duration);
            log.error("[DashScope] API call failed for file {}", fileId, e);
        }

        return result;
    }

    private ParseResultDTO parseAIResponse(String text, Long fileId, long startTime) {
        ParseResultDTO result = new ParseResultDTO();
        result.setFileId(fileId);
        result.setModelName(MODEL_ID);

        try {
            // 提取 JSON 部分，防止模型输出 ```json ... ``` 包裹
            String jsonText = extractJson(text);
            JsonNode node = objectMapper.readTree(jsonText.trim());
            long duration = System.currentTimeMillis() - startTime;
            result.setTitle(node.path("title").asText(null));
            result.setGradeSubject(node.path("gradeSubject").asText(null));
            result.setTeachingObjective(node.path("teachingObjective").asText(null));
            result.setKeywords(node.path("keywords").asText(null));
            result.setSummary(node.path("summary").asText(null));
            result.setParseDurationMs(duration);
            log.info("[DashScope] Successfully parsed file {}, title={}", fileId, result.getTitle());
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            result.setFailReason("AI返回格式解析失败: " + e.getMessage() + ", 原始内容: " + text.substring(0, Math.min(200, text.length())));
            result.setParseDurationMs(duration);
            log.error("[DashScope] Failed to parse AI response for file {}", fileId, e);
        }
        return result;
    }

    /**
     * 从模型回复中提取纯 JSON 字符串，处理 ```json ... ``` 等情况
     */
    private String extractJson(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        // 尝试提取 ```json ... ``` 或 ``` ... ``` 包裹的内容
        int firstBlock = text.indexOf("```");
        if (firstBlock >= 0) {
            int lastBlock = text.lastIndexOf("```");
            if (lastBlock > firstBlock) {
                return text.substring(firstBlock + 3, lastBlock).trim();
            }
        }
        return text;
    }

    @Override
    public String getName() {
        return "DashScopeAIProvider(qwen-math-turbo)";
    }
}
