package com.hbcit.smartag.dto;

import lombok.Data;

import java.util.List;

/**
 * AI 对话请求体。
 * 前端按 OpenAI 的 chat/completions 格式发：
 * { model, stream, conversation_id, messages:[{role,content}] }
 * <p>
 * 注意：pojo 模块没有引 jackson-annotations，不能用 @JsonAlias，
 * 这里额外提供一个 setConversation_id() ，Jackson 会把它当成 conversation_id 属性，
 * 于是 conversation_id 与 conversationId 两种写法都能绑上。
 */
@Data
public class ChatRequestDto {

    private String model;

    private Boolean stream;

    private String conversationId;

    private List<Message> messages;

    /** 兼容前端下划线写法 conversation_id */
    public void setConversation_id(String conversationId) {
        this.conversationId = conversationId;
    }

    @Data
    public static class Message {
        private String role;
        private String content;
    }

    /** 取最后一条用户提问 */
    public String lastUserContent() {
        if (messages == null || messages.isEmpty()) {
            return "";
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message m = messages.get(i);
            if (m != null && "user".equalsIgnoreCase(m.getRole()) && m.getContent() != null) {
                return m.getContent().trim();
            }
        }
        return messages.get(messages.size() - 1).getContent() == null
                ? "" : messages.get(messages.size() - 1).getContent().trim();
    }
}
