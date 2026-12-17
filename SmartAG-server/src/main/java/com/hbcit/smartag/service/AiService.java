package com.hbcit.smartag.service;

import com.hbcit.smartag.dto.ChatRequestDto;
import com.hbcit.smartag.vo.ConversationVO;
import com.hbcit.smartag.vo.ChatMessageVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/** AI 助手业务：会话管理 + 流式问答 */
public interface AiService {

    List<ConversationVO> listConversations(String userId);

    List<ChatMessageVO> listMessages(String conversationId);

    boolean deleteConversation(String conversationId);

    /** SSE 流式回答：先落库用户提问，边生成边推送，结束后落库回答 */
    SseEmitter chat(ChatRequestDto request, String userId);
}
