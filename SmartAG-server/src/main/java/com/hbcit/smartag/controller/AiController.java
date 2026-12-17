package com.hbcit.smartag.controller;

import com.hbcit.smartag.dto.ChatRequestDto;
import com.hbcit.smartag.service.AiService;
import com.hbcit.smartag.vo.ChatMessageVO;
import com.hbcit.smartag.vo.ConversationVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * AI 助手接口：路径与前端 AiAdvisor.vue + authFetch 完全一致
 * （前端用的是原生 fetch，BASE_URL 为空，所以这里必须自带 /api/ai 前缀）
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    private String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null || auth.getName() == null ? "anonymous" : auth.getName();
    }

    @GetMapping("/conversations")
    public List<ConversationVO> conversations() {
        return aiService.listConversations(currentUserId());
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public List<ChatMessageVO> messages(@PathVariable String conversationId) {
        return aiService.listMessages(conversationId);
    }

    @DeleteMapping("/deleteConversations/{conversationId}")
    public boolean delete(@PathVariable String conversationId) {
        return aiService.deleteConversation(conversationId);
    }

    /** 流式问答：OpenAI 兼容路径，返回 text/event-stream */
    @PostMapping(value = "/v1/chat/completions", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter chat(@RequestBody ChatRequestDto request) {
        return aiService.chat(request, currentUserId());
    }
}
