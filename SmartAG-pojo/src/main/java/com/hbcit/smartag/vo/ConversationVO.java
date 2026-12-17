package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话列表项：字段名严格对齐前端 AiAdvisor.vue
 * （conversationId / title / createdAt，前端会直接 upsert 到侧边栏）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationVO {

    /** 用字符串传，前端 encodeURIComponent 与 === 比较都更安全 */
    private String conversationId;

    private String title;

    /** ISO 格式时间，前端 new Date() 直接可解析 */
    private String createdAt;
}
