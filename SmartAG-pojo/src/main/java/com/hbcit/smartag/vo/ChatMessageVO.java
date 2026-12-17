package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 历史消息项：前端只用到 role 与 content */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageVO {

    private String role;

    private String content;

    private String createdAt;
}
