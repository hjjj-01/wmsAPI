package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamAiGradingServiceTest {
    private final ExamAiGradingService service = new ExamAiGradingService(new ObjectMapper());

    @Test
    void keepsEssayPendingWhenAiIsDisabled() {
        ExamAiGradingService.GradeResult result = service.grade("题目", "参考答案", "", 10);

        assertFalse(result.isSuccess());
        assertEquals("AI评分未启用或配置不完整", result.getError());
    }

    @Test
    void parsesOpenAiCompatibleJsonResponse() throws Exception {
        String response = "{\"choices\":[{\"message\":{\"content\":"
                + "\"{\\\"score\\\":8,\\\"reason\\\":\\\"要点基本完整\\\",\\\"confidence\\\":0.9}\"}}]}";

        ExamAiGradingService.GradeResult result = service.parseApiResponse(response, 10);

        assertTrue(result.isSuccess());
        assertEquals(8, result.getScore());
        assertEquals("要点基本完整", result.getReason());
        assertEquals(0.9D, result.getConfidence(), 0.0001D);
    }

    @Test
    void acceptsJsonInsideMarkdownFence() throws Exception {
        String response = "{\"choices\":[{\"message\":{\"content\":"
                + "\"```json\\n{\\\"score\\\":0,\\\"reason\\\":\\\"不符合要求\\\",\\\"confidence\\\":1}\\n```\"}}]}";

        ExamAiGradingService.GradeResult result = service.parseApiResponse(response, 10);

        assertTrue(result.isSuccess());
        assertEquals(0, result.getScore());
    }

    @Test
    void rejectsScoreAboveQuestionMaximum() throws Exception {
        String response = "{\"choices\":[{\"message\":{\"content\":"
                + "\"{\\\"score\\\":11,\\\"reason\\\":\\\"错误分数\\\",\\\"confidence\\\":0.8}\"}}]}";

        ExamAiGradingService.GradeResult result = service.parseApiResponse(response, 10);

        assertFalse(result.isSuccess());
        assertEquals("AI评分超出题目分值范围", result.getError());
    }
}
