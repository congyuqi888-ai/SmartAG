package com.hbcit.smartag.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hbcit.smartag.dto.ChatRequestDto;
import com.hbcit.smartag.entity.AlertRecord;
import com.hbcit.smartag.entity.Conversation;
import com.hbcit.smartag.entity.ConversationMessage;
import com.hbcit.smartag.entity.CropBatch;
import com.hbcit.smartag.entity.CropGrowthStage;
import com.hbcit.smartag.entity.Greenhouse;
import com.hbcit.smartag.mapper.AlertRecordMapper;
import com.hbcit.smartag.mapper.ConversationMapper;
import com.hbcit.smartag.mapper.ConversationMessageMapper;
import com.hbcit.smartag.mapper.CropBatchMapper;
import com.hbcit.smartag.mapper.CropGrowthStageMapper;
import com.hbcit.smartag.mapper.GreenhouseMapper;
import com.hbcit.smartag.mapper.SensorDataMapper;
import com.hbcit.smartag.service.AiService;
import com.hbcit.smartag.vo.ChatMessageVO;
import com.hbcit.smartag.vo.ConversationVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI 助手实现。
 * <p>
 * 两种回答模式：
 * 1) 配置了 smartag.ai.api-key → 调用 OpenAI 兼容接口做真实大模型流式问答；
 * 2) 未配置（默认）→ 用「实时数据 + 农业知识规则」本地生成回答。
 * 本地模式不是假数据：温度、湿度、告警、生长阶段都是从 greenhouse_management 库实时查出来的，
 * 这样没有 API Key 也能演示完整的流式问答链路。
 */
@Slf4j
@Service
public class AiServiceImpl implements AiService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    /** 六种传感器 key 与中文名，顺序固定，前端按这个顺序展示 */
    private static final Map<String, String> SENSOR_LABEL = new java.util.LinkedHashMap<>();
    static {
        SENSOR_LABEL.put("temperature", "温度(℃)");
        SENSOR_LABEL.put("humidityAir", "空气湿度(%)");
        SENSOR_LABEL.put("humiditySoil", "土壤湿度(%)");
        SENSOR_LABEL.put("light", "光照(lx)");
        SENSOR_LABEL.put("co2", "二氧化碳(ppm)");
        SENSOR_LABEL.put("oxygen", "氧气(%)");
    }

    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    @Autowired
    private ConversationMapper conversationMapper;
    @Autowired
    private ConversationMessageMapper messageMapper;
    @Autowired
    private GreenhouseMapper greenhouseMapper;
    @Autowired
    private CropBatchMapper cropBatchMapper;
    @Autowired
    private CropGrowthStageMapper cropGrowthStageMapper;
    @Autowired
    private SensorDataMapper sensorDataMapper;
    @Autowired
    private AlertRecordMapper alertRecordMapper;

    @Value("${smartag.ai.api-key:}")
    private String apiKey;

    @Value("${smartag.ai.base-url:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${smartag.ai.model:deepseek-chat}")
    private String model;

    // ===================== 会话管理 =====================

    @Override
    public List<ConversationVO> listConversations(String userId) {
        List<Conversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getUserId, userId)
                        .orderByDesc(Conversation::getUpdateTime));
        List<ConversationVO> voList = new ArrayList<>();
        for (Conversation c : list) {
            voList.add(ConversationVO.builder()
                    .conversationId(String.valueOf(c.getId()))
                    .title(c.getTitle())
                    .createdAt(c.getCreateTime() == null ? null : c.getCreateTime().format(ISO_FMT))
                    .build());
        }
        return voList;
    }

    @Override
    public List<ChatMessageVO> listMessages(String conversationId) {
        Long id = parseId(conversationId);
        if (id == null) {
            return new ArrayList<>();
        }
        List<ConversationMessage> list = messageMapper.selectList(
                new LambdaQueryWrapper<ConversationMessage>()
                        .eq(ConversationMessage::getConversationId, id)
                        .orderByAsc(ConversationMessage::getId));
        List<ChatMessageVO> voList = new ArrayList<>();
        for (ConversationMessage m : list) {
            voList.add(ChatMessageVO.builder()
                    .role(m.getRole())
                    .content(m.getContent())
                    .createdAt(m.getCreateTime() == null ? null : m.getCreateTime().format(ISO_FMT))
                    .build());
        }
        return voList;
    }

    @Override
    public boolean deleteConversation(String conversationId) {
        Long id = parseId(conversationId);
        if (id == null) {
            return false;
        }
        messageMapper.delete(new LambdaQueryWrapper<ConversationMessage>()
                .eq(ConversationMessage::getConversationId, id));
        conversationMapper.deleteById(id);
        return true;
    }

    // ===================== 流式问答 =====================

    @Override
    public SseEmitter chat(ChatRequestDto request, String userId) {
        SseEmitter emitter = new SseEmitter(120_000L);

        executor.execute(() -> {
            try {
                String question = request.lastUserContent();
                // ① 会话：没有就新建，标题取问题前 20 个字
                Conversation conversation = resolveConversation(request.getConversationId(), userId, question);
                String convId = String.valueOf(conversation.getId());

                // ② 落库用户提问
                saveMessage(conversation.getId(), "user", question);

                // ③ 生成回答（大模型 or 本地知识库）
                String answer;
                if (apiKey != null && !apiKey.isBlank()) {
                    answer = streamFromModel(emitter, convId, conversation.getTitle(), question);
                } else {
                    answer = localAnswer(question);
                }

                // ④ 流式推送正文（本地模式一次性生成后分片推送，视觉上与真流式一致）
                streamText(emitter, convId, conversation.getTitle(), answer);

                // ⑤ 落库回答 + 结束标记
                saveMessage(conversation.getId(), "assistant", answer);
                touchConversation(conversation.getId());

                emitter.send(SseEmitter.event().data(stoppedChunk(convId)));
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                log.error("AI 对话失败", e);
                try {
                    emitter.send(SseEmitter.event().data(
                            "{\"error\":{\"message\":\"AI 服务异常：" + e.getMessage() + "\"}}"));
                    emitter.send(SseEmitter.event().data("[DONE]"));
                } catch (Exception ignored) {
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private Conversation resolveConversation(String conversationId, String userId, String question) {
        Long id = parseId(conversationId);
        if (id != null) {
            Conversation exist = conversationMapper.selectById(id);
            if (exist != null) {
                return exist;
            }
        }
        Conversation c = new Conversation();
        c.setUserId(userId);
        String title = question == null ? "新对话" : question.replaceAll("\\s+", " ");
        c.setTitle(title.length() > 20 ? title.substring(0, 20) : (title.isEmpty() ? "新对话" : title));
        conversationMapper.insert(c);
        return c;
    }

    private void saveMessage(Long conversationId, String role, String content) {
        ConversationMessage m = new ConversationMessage();
        m.setConversationId(conversationId);
        m.setRole(role);
        m.setContent(content == null ? "" : content);
        messageMapper.insert(m);
    }

    private void touchConversation(Long conversationId) {
        Conversation c = conversationMapper.selectById(conversationId);
        if (c != null) {
            c.setUpdateTime(LocalDateTime.now());
            conversationMapper.updateById(c);
        }
    }

    /** 逐片推送正文，每片 24 个字、间隔 20ms */
    private void streamText(SseEmitter emitter, String convId, String title, String text) throws Exception {
        int step = 24;
        for (int i = 0; i < text.length(); i += step) {
            String piece = text.substring(i, Math.min(text.length(), i + step));
            emitter.send(SseEmitter.event().data(chunk(convId, title, piece)));
            Thread.sleep(20);
        }
    }

    private String chunk(String convId, String title, String content) {
        return "{\"object\":\"chat.completion.chunk\",\"conversation_id\":\"" + convId + "\","
                + "\"title\":\"" + escape(title) + "\","
                + "\"choices\":[{\"index\":0,\"delta\":{\"content\":\"" + escape(content) + "\"},"
                + "\"finish_reason\":null}]}";
    }

    private String stoppedChunk(String convId) {
        return "{\"object\":\"chat.completion.chunk\",\"conversation_id\":\"" + convId + "\","
                + "\"choices\":[{\"index\":0,\"delta\":{},\"finish_reason\":\"stop\"}]}";
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
    }

    private Long parseId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ===================== 大模型流式调用（可选） =====================

    private String streamFromModel(SseEmitter emitter, String convId, String title, String question) throws Exception {
        String url = baseUrl.replaceAll("/+$", "") + "/chat/completions";
        String body = "{\"model\":\"" + escape(model) + "\",\"stream\":true,\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escape(systemPrompt()) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escape(question) + "\"}]}";

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<java.io.InputStream> resp =
                client.send(req, HttpResponse.BodyHandlers.ofInputStream());
        if (resp.statusCode() != 200) {
            log.warn("大模型返回 {}", resp.statusCode());
            return localAnswer(question);
        }

        ObjectMapper om = new ObjectMapper();
        StringBuilder answer = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) continue;
                try {
                    JsonNode node = om.readTree(data);
                    String delta = node.path("choices").path(0).path("delta").path("content").asText("");
                    if (!delta.isEmpty()) {
                        answer.append(delta);
                        emitter.send(SseEmitter.event().data(chunk(convId, title, delta)));
                    }
                } catch (Exception ignore) {
                    // 单条解析失败不影响整体流
                }
            }
        }
        return answer.length() == 0 ? localAnswer(question) : answer.toString();
    }

    private String systemPrompt() {
        return "你是 SmartAG 智慧农业系统的 AI 顾问，回答要简洁、分点、给出可执行建议。"
                + "当前系统实时数据如下：\n" + buildContext();
    }

    // ===================== 本地知识库回答 =====================

    private String localAnswer(String question) {
        String q = question == null ? "" : question;
        StringBuilder sb = new StringBuilder();
        sb.append("### 智慧农业助手\n\n");

        boolean hit = false;
        if (containsAny(q, "温度", "热", "冷", "低温", "高温", "℃")) {
            hit = true;
            sb.append(temperatureAdvice()).append("\n");
        }
        if (containsAny(q, "湿度", "浇水", "水分", "干", "涝", "土壤")) {
            hit = true;
            sb.append(humidityAdvice()).append("\n");
        }
        if (containsAny(q, "光照", "补光", "遮阳", "灯")) {
            hit = true;
            sb.append(lightAdvice()).append("\n");
        }
        if (containsAny(q, "二氧化碳", "co2", "CO2", "氧气", "通风")) {
            hit = true;
            sb.append(co2Advice()).append("\n");
        }
        if (containsAny(q, "告警", "报警", "异常", "报警记录")) {
            hit = true;
            sb.append(alertAdvice()).append("\n");
        }
        if (containsAny(q, "生长", "阶段", "作物", "种植", "什么时候", "开花", "结果")) {
            hit = true;
            sb.append(growthAdvice()).append("\n");
        }
        if (containsAny(q, "农事", "任务", "施肥", "打药", "整枝")) {
            hit = true;
            sb.append(farmingAdvice()).append("\n");
        }
        if (containsAny(q, "溯源", "批次", "全周期")) {
            hit = true;
            sb.append(traceAdvice()).append("\n");
        }
        if (!hit) {
            sb.append("我将结合当前大棚的实时环境数据给出整体判断：\n\n")
              .append(temperatureAdvice()).append("\n")
              .append(humidityAdvice()).append("\n")
              .append(alertAdvice()).append("\n");
            sb.append("> 你可以继续问：温度是否合适、要不要浇水、有哪些告警、作物现在处于什么阶段。\n");
        }
        sb.append("\n> 数据来源：greenhouse_management 数据库实时查询（")
          .append(LocalDateTime.now().format(DT_FMT)).append("）");
        return sb.toString();
    }

    private boolean containsAny(String text, String... keys) {
        for (String k : keys) {
            if (text.contains(k)) return true;
        }
        return false;
    }

    // -------- 各类建议生成 --------

    private String temperatureAdvice() {
        StringBuilder sb = new StringBuilder("**温度**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            Float t = latest(g.getGreenhouseId(), "temperature");
            if (t == null) {
                sb.append("- ").append(g.getName()).append("：暂无温度数据\n");
                continue;
            }
            String judge = t < 15 ? "偏低，建议加温或减少通风" : (t > 35 ? "偏高，需加强通风、遮阳降温" : "在适宜区间（15~35℃）");
            sb.append("- ").append(g.getName()).append("：").append(fmt(t)).append("℃，").append(judge).append("\n");
        }
        return sb.toString();
    }

    private String humidityAdvice() {
        StringBuilder sb = new StringBuilder("**湿度**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            Float air = latest(g.getGreenhouseId(), "humidity_air");
            Float soil = latest(g.getGreenhouseId(), "humidity_soil");
            sb.append("- ").append(g.getName()).append("：空气 ").append(fmt(air))
              .append("%、土壤 ").append(fmt(soil)).append("%");
            if (soil != null && soil < 40) {
                sb.append(" → 土壤偏干，建议滴灌补水 20~30 分钟");
            } else if (soil != null && soil > 80) {
                sb.append(" → 土壤偏湿，注意排水防烂根");
            } else {
                sb.append(" → 水分状况正常");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String lightAdvice() {
        StringBuilder sb = new StringBuilder("**光照**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            Float v = latest(g.getGreenhouseId(), "light");
            sb.append("- ").append(g.getName()).append("：").append(fmt(v)).append(" lx");
            if (v != null && v < 1000) {
                sb.append(" → 偏弱，阴天可补光 2~4 小时");
            } else if (v != null && v > 50000) {
                sb.append(" → 偏强，正午建议遮阳 30%");
            } else {
                sb.append(" → 正常");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String co2Advice() {
        StringBuilder sb = new StringBuilder("**气体环境**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            Float co2 = latest(g.getGreenhouseId(), "co2");
            Float o2 = latest(g.getGreenhouseId(), "oxygen");
            sb.append("- ").append(g.getName()).append("：CO₂ ").append(fmt(co2))
              .append(" ppm、O₂ ").append(fmt(o2)).append("%");
            if (co2 != null && co2 < 300) {
                sb.append(" → CO₂ 偏低，可适当减少通风时间");
            } else if (co2 != null && co2 > 1500) {
                sb.append(" → CO₂ 偏高，立即通风");
            } else {
                sb.append(" → 正常");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String alertAdvice() {
        List<AlertRecord> alerts = alertRecordMapper.findLatest(5);
        StringBuilder sb = new StringBuilder("**最近的告警**\n\n");
        if (alerts == null || alerts.isEmpty()) {
            sb.append("- 目前没有告警记录，环境稳定\n");
            return sb.toString();
        }
        for (AlertRecord a : alerts) {
            sb.append("- [").append(a.getAlertLevel() != null && a.getAlertLevel() == 0 ? "严重" : "警告").append("] ")
              .append(a.getAlertMessage());
            if (a.getCreateTime() != null) {
                sb.append("（").append(a.getCreateTime().format(DT_FMT)).append("）");
            }
            sb.append("\n");
        }
        sb.append("\n建议优先处理「严重」级告警，处理后可在告警列表标记为已处理。\n");
        return sb.toString();
    }

    private String growthAdvice() {
        StringBuilder sb = new StringBuilder("**作物生长阶段**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            CropBatch batch = cropBatchMapper.selectCurrentByGreenhouseId(g.getGreenhouseId());
            if (batch == null) {
                sb.append("- ").append(g.getName()).append("：当前没有在种作物\n");
                continue;
            }
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    batch.getPlantingDate().toLocalDate(), java.time.LocalDate.now());
            List<CropGrowthStage> stages = cropGrowthStageMapper.selectByCropId(batch.getCropId());
            String current = "未配置阶段";
            String next = "--";
            long acc = 0, daysToNext = 0;
            for (int i = 0; i < stages.size(); i++) {
                CropGrowthStage s = stages.get(i);
                if (days >= acc && days < acc + s.getDurationDays()) {
                    current = s.getStageName();
                    next = i + 1 < stages.size() ? stages.get(i + 1).getStageName() : "已成熟";
                    daysToNext = acc + s.getDurationDays() - days;
                    break;
                }
                acc += s.getDurationDays();
            }
            sb.append("- ").append(g.getName()).append("：").append(batch.getCropName())
              .append("，已种 ").append(days).append(" 天，当前「").append(current).append("」");
            if (daysToNext > 0) {
                sb.append("，距「").append(next).append("」约 ").append(daysToNext).append(" 天");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String farmingAdvice() {
        return "**农事操作建议**\n\n"
                + "- 浇水：土壤湿度低于 40% 时滴灌 20~30 分钟，避免正午高温时段\n"
                + "- 施肥：结果期每 10~15 天追一次复合肥（5kg/亩）\n"
                + "- 整枝：黄瓜抽蔓期及时绑蔓整枝，保持通风透光\n"
                + "- 记录：操作完成后在「农事管理」补一条记录并上传现场照片，方便溯源\n";
    }

    private String traceAdvice() {
        StringBuilder sb = new StringBuilder("**可溯源的批次**\n\n");
        for (Greenhouse g : allGreenhouses()) {
            CropBatch batch = cropBatchMapper.selectCurrentByGreenhouseId(g.getGreenhouseId());
            if (batch != null) {
                sb.append("- 批次 ").append(batch.getBatchId()).append("：").append(batch.getCropName())
                  .append("（").append(g.getName()).append("，种植于 ")
                  .append(batch.getPlantingDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                  .append("）\n");
            }
        }
        sb.append("\n在「绿色溯源」页输入批次号即可查看全周期环境平均数据与周趋势。\n");
        return sb.toString();
    }

    // -------- 取数工具 --------

    private List<Greenhouse> allGreenhouses() {
        return greenhouseMapper.selectList(null);
    }

    private Float latest(Integer greenhouseId, String sensorType) {
        List<Map<String, Object>> rows = sensorDataMapper.selectLatestByGreenhouseId(greenhouseId);
        if (rows == null) return null;
        for (Map<String, Object> row : rows) {
            if (sensorType.equals(String.valueOf(row.get("sensor_type")))) {
                Object v = row.get("data");
                return v == null ? null : Float.parseFloat(v.toString());
            }
        }
        return null;
    }

    private String fmt(Float v) {
        return v == null ? "--" : String.format("%.1f", v);
    }

    /** 给大模型用的实时上下文 */
    private String buildContext() {
        StringBuilder sb = new StringBuilder();
        for (Greenhouse g : allGreenhouses()) {
            sb.append(g.getName()).append("：");
            for (Map.Entry<String, String> e : SENSOR_LABEL.entrySet()) {
                String dbType = "humidityAir".equals(e.getKey()) ? "humidity_air"
                        : ("humiditySoil".equals(e.getKey()) ? "humidity_soil" : e.getKey());
                sb.append(e.getValue()).append("=").append(fmt(latest(g.getGreenhouseId(), dbType))).append(" ");
            }
            CropBatch batch = cropBatchMapper.selectCurrentByGreenhouseId(g.getGreenhouseId());
            if (batch != null) {
                sb.append("作物=").append(batch.getCropName());
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
