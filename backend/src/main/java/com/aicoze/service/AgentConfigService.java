package com.aicoze.service;

import com.aicoze.client.ChatCompletionClient;
import com.aicoze.client.DingTalkOpenApiClient;
import com.aicoze.client.DingTalkWebhookClient;
import com.aicoze.client.FeishuWebhookClient;
import com.aicoze.config.DingTalkProperties;
import com.aicoze.dto.AgentConfigDto;
import com.aicoze.dto.AgentCreateRequest;
import com.aicoze.dto.AgentUpdateRequest;
import com.aicoze.dto.DingTalkTargetDto;
import com.aicoze.dto.DingTalkTargetRequest;
import com.aicoze.dto.FeishuDeliveryResultDto;
import com.aicoze.dto.FeishuTargetDto;
import com.aicoze.dto.FeishuTargetRequest;
import com.aicoze.dto.NewsDigestResponse;
import com.aicoze.dto.OutboundPushPreviewResponse;
import com.aicoze.dto.OutboundPushTargetItemDto;
import com.aicoze.dto.ScheduleSlotDto;
import com.aicoze.dto.ScheduleSlotRequest;
import com.aicoze.dto.TryChatResponse;
import com.aicoze.entity.AgentConfig;
import com.aicoze.entity.AgentDingTalkTarget;
import com.aicoze.entity.AgentFeishuTarget;
import com.aicoze.entity.AgentScheduleSlot;
import com.aicoze.entity.GlobalDingTalkTarget;
import com.aicoze.repository.AgentConfigRepository;
import com.aicoze.repository.GlobalDingTalkTargetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AgentConfigService {

    private static final int MAX_SCHEDULE_SLOTS = 48;

    private static final DateTimeFormatter TIME_OF_DAY_FORMAT = DateTimeFormatter.ISO_LOCAL_TIME;

    private static final String DIGEST_SYSTEM = "你是资深行业情报编辑。根据用户给出的两个关键词与「昨天..今天」时间窗，阅读原始素材，输出「当日热点简报」。"
            + "使用 Markdown，包含两个分组（分别以关键词命名），每组 3～6 条；每条含：标题、一句摘要、时效/可信度备注。"
            + "剔除明显与时间窗无关或年份过旧的条目。";

    private static final String DEFAULT_SNIPPETS = "【模拟插件聚合结果】\n"
            + "1. （大模型）头部云厂商发布推理模型降价与路由策略更新\n"
            + "2. （信贷）商业银行信用卡资产质量与风险预警简报更新\n";

    private final AgentConfigRepository repository;
    private final ChatCompletionClient chatCompletionClient;
    private final FeishuWebhookClient feishuWebhookClient;
    private final DingTalkWebhookClient dingTalkWebhookClient;
    private final DingTalkOpenApiClient dingTalkOpenApiClient;
    private final SnippetLineFilter snippetLineFilter;
    private final AppSettingsService appSettingsService;
    private final GlobalDingTalkTargetRepository globalDingTalkTargetRepository;
    private final JobLogService jobLogService;
    private final DingTalkProperties dingTalkProperties;

    public AgentConfigService(
            AgentConfigRepository repository,
            ChatCompletionClient chatCompletionClient,
            FeishuWebhookClient feishuWebhookClient,
            DingTalkWebhookClient dingTalkWebhookClient,
            DingTalkOpenApiClient dingTalkOpenApiClient,
            SnippetLineFilter snippetLineFilter,
            AppSettingsService appSettingsService,
            GlobalDingTalkTargetRepository globalDingTalkTargetRepository,
            JobLogService jobLogService,
            DingTalkProperties dingTalkProperties
    ) {
        this.repository = repository;
        this.chatCompletionClient = chatCompletionClient;
        this.feishuWebhookClient = feishuWebhookClient;
        this.dingTalkWebhookClient = dingTalkWebhookClient;
        this.dingTalkOpenApiClient = dingTalkOpenApiClient;
        this.snippetLineFilter = snippetLineFilter;
        this.appSettingsService = appSettingsService;
        this.globalDingTalkTargetRepository = globalDingTalkTargetRepository;
        this.jobLogService = jobLogService;
        this.dingTalkProperties = dingTalkProperties;
    }

    @Transactional(readOnly = true)
    public List<AgentConfigDto> list() {
        return repository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AgentConfigDto get(Long id) {
        AgentConfig entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在"));
        return toDto(entity);
    }

    @Transactional
    public AgentConfigDto create(AgentCreateRequest req) {
        if (repository.existsByName(req.getName().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "名称已存在");
        }
        AgentConfig e = new AgentConfig();
        applyCreate(e, req);
        e.setNewsKeyword(trimToNull(req.getNewsKeyword()));
        e.setNewsKeyword2(trimToNull(req.getNewsKeyword2()));
        if (req.getScheduleEnabled() != null) {
            e.setScheduleEnabled(req.getScheduleEnabled());
        }
        applyScheduleTimeZone(e, req.getScheduleTimeZone());
        applyScheduleSlotsForCreate(e, req.getScheduleSlots());
        assertScheduleCoherent(e);
        applyFeishuPersistence(e, req.getFeishuTargets(), req.getFeishuWebhookUrl());
        applyDingTalkPersistence(e, req.getDingTalkTargets());
        return toDto(repository.save(e));
    }

    @Transactional
    public AgentConfigDto update(Long id, AgentUpdateRequest req) {
        AgentConfig e = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在"));
        String name = req.getName().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "名称已存在");
        }
        e.setName(name);
        e.setSystemPrompt(req.getSystemPrompt());
        if (req.getModel() != null && !req.getModel().trim().isEmpty()) {
            e.setModel(req.getModel().trim());
        }
        if (req.getTemperature() != null) {
            e.setTemperature(req.getTemperature());
        }
        if (req.getEnableThinking() != null) {
            e.setEnableThinking(req.getEnableThinking());
        }
        e.setNewsKeyword(trimToNull(req.getNewsKeyword()));
        e.setNewsKeyword2(trimToNull(req.getNewsKeyword2()));
        if (req.getScheduleEnabled() != null) {
            e.setScheduleEnabled(req.getScheduleEnabled());
        }
        applyScheduleTimeZone(e, req.getScheduleTimeZone());
        if (req.getScheduleSlots() != null) {
            syncScheduleSlotsFromRequests(e, req.getScheduleSlots());
        }
        assertScheduleCoherent(e);
        applyFeishuPersistence(e, req.getFeishuTargets(), req.getFeishuWebhookUrl());
        applyDingTalkPersistence(e, req.getDingTalkTargets());
        return toDto(repository.save(e));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在");
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public TryChatResponse tryChat(Long id, String userMessage, boolean deliverOutbound) {
        AgentConfig e = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在"));

        Map<String, String> sys = new HashMap<String, String>();
        sys.put("role", "system");
        sys.put("content", e.getSystemPrompt() == null ? "" : e.getSystemPrompt());

        Map<String, String> user = new HashMap<String, String>();
        user.put("role", "user");
        user.put("content", userMessage);

        String model = resolveChatModel(e);
        ChatCompletionClient.ChatCompletionResult result = chatCompletionClient.chatCompletion(
                model,
                e.getTemperature() == null ? 0.7D : e.getTemperature(),
                Arrays.asList(sys, user)
        );

        String reply = result.getContent();
        List<FeishuDeliveryResultDto> deliveryResults = new ArrayList<FeishuDeliveryResultDto>();
        int deliveredCount = 0;
        if (deliverOutbound) {
            List<OutboundEndpoint> endpoints = collectOutboundEndpoints(e);
            if (endpoints.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "未配置飞书或钉钉推送目标，无法推送");
            }
            OutboundDeliveryBundle bundle = deliverBodyToConfiguredEndpoints(e, endpoints, reply, "试跑");
            deliveryResults = bundle.deliveryResults;
            deliveredCount = bundle.deliveredCount;
        }
        return new TryChatResponse(
                reply,
                result.getUsage(),
                deliveredCount > 0,
                deliveredCount,
                deliveryResults
        );
    }

    /**
     * 与 {@link #collectOutboundEndpoints} 一致：合并全局与本智能体启用目标，供试跑/简报勾选推送前展示。
     */
    @Transactional(readOnly = true)
    public OutboundPushPreviewResponse pushPreview(Long id) {
        AgentConfig e = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在"));
        List<OutboundEndpoint> endpoints = collectOutboundEndpoints(e);
        OutboundPushPreviewResponse resp = new OutboundPushPreviewResponse();
        resp.setTotalCount(endpoints.size());
        List<OutboundPushTargetItemDto> rows = new ArrayList<OutboundPushTargetItemDto>();
        for (OutboundEndpoint ep : endpoints) {
            OutboundPushTargetItemDto row = new OutboundPushTargetItemDto();
            row.setChannel(ep.kind == OutboundEndpoint.Kind.FEISHU ? "feishu" : "dingtalk");
            row.setTargetLabel(ep.displayName != null ? ep.displayName
                    : (ep.kind == OutboundEndpoint.Kind.FEISHU ? "飞书" : "钉钉"));
            row.setDestinationMasked(ep.maskedDestination());
            rows.add(row);
        }
        resp.setTargets(rows);
        return resp;
    }

    @Transactional(readOnly = true)
    public NewsDigestResponse newsDigest(Long id, String rawSnippetsOptional, boolean deliverToFeishu) {
        AgentConfig e = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "智能体不存在"));

        Instant jobStart = Instant.now();
        try {
            String k1 = keywordOrDefault(e.getNewsKeyword(), "大模型");
            String k2 = keywordOrDefault(e.getNewsKeyword2(), "信贷");

            ZoneId zone = ZoneId.of("Asia/Shanghai");
            LocalDate today = LocalDate.now(zone);
            LocalDate yesterday = today.minusDays(1);
            String window = yesterday.toString() + ".." + today.toString();

            String snippets = rawSnippetsOptional == null || rawSnippetsOptional.trim().isEmpty()
                    ? DEFAULT_SNIPPETS
                    : rawSnippetsOptional.trim();
            snippets = snippetLineFilter.filter(snippets);

            Map<String, String> sys = new HashMap<String, String>();
            sys.put("role", "system");
            sys.put("content", DIGEST_SYSTEM);

            String userText = "关键词1：" + k1 + "\n关键词2：" + k2 + "\n时间窗（昨天..今天）：" + window
                    + "\n原始素材：\n" + snippets;

            Map<String, String> user = new HashMap<String, String>();
            user.put("role", "user");
            user.put("content", userText);

            String model = resolveChatModel(e);
            ChatCompletionClient.ChatCompletionResult result = chatCompletionClient.chatCompletion(
                    model,
                    e.getTemperature() == null ? 0.7D : e.getTemperature(),
                    Arrays.asList(sys, user)
            );

            List<OutboundEndpoint> endpoints = collectOutboundEndpoints(e);
            List<FeishuDeliveryResultDto> deliveryResults = new ArrayList<FeishuDeliveryResultDto>();
            int deliveredCount = 0;
            if (deliverToFeishu) {
                if (endpoints.isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "未配置飞书或钉钉推送目标，无法推送");
                }
                String body = result.getContent();
                OutboundDeliveryBundle bundle = deliverBodyToConfiguredEndpoints(e, endpoints, body, "新闻简报");
                deliveryResults = bundle.deliveryResults;
                deliveredCount = bundle.deliveredCount;
            }

            String jobStatus = computeJobStatus(deliverToFeishu, deliveryResults, deliveredCount);
            NewsDigestResponse resp = new NewsDigestResponse(
                    result.getContent(),
                    result.getUsage(),
                    deliveredCount > 0,
                    deliveredCount,
                    deliveryResults
            );
            jobLogService.recordNewsDigest(
                    id,
                    jobStart,
                    jobStatus,
                    deliverToFeishu,
                    deliveredCount,
                    null,
                    result.getUsage()
            );
            return resp;
        } catch (ResponseStatusException ex) {
            String reason = ex.getReason() != null ? ex.getReason() : ex.getMessage();
            jobLogService.recordNewsDigest(
                    id,
                    jobStart,
                    "FAILED",
                    deliverToFeishu,
                    0,
                    reason,
                    null
            );
            throw ex;
        } catch (Exception ex) {
            jobLogService.recordNewsDigest(
                    id,
                    jobStart,
                    "FAILED",
                    deliverToFeishu,
                    0,
                    ex.getMessage(),
                    null
            );
            throw ex;
        }
    }

    private static String computeJobStatus(
            boolean deliverToFeishu,
            List<FeishuDeliveryResultDto> deliveryResults,
            int deliveredCount
    ) {
        if (!deliverToFeishu || deliveryResults.isEmpty()) {
            return "SUCCESS";
        }
        boolean anyFail = false;
        for (FeishuDeliveryResultDto r : deliveryResults) {
            if (!r.isSuccess()) {
                anyFail = true;
                break;
            }
        }
        if (anyFail && deliveredCount > 0) {
            return "PARTIAL";
        }
        if (anyFail) {
            return "PARTIAL";
        }
        return "SUCCESS";
    }

    private static final class OutboundDeliveryBundle {
        final List<FeishuDeliveryResultDto> deliveryResults;
        final int deliveredCount;

        OutboundDeliveryBundle(List<FeishuDeliveryResultDto> deliveryResults, int deliveredCount) {
            this.deliveryResults = deliveryResults;
            this.deliveredCount = deliveredCount;
        }
    }

    private OutboundDeliveryBundle deliverBodyToConfiguredEndpoints(
            AgentConfig e,
            List<OutboundEndpoint> endpoints,
            String body,
            String scenarioLabel
    ) {
        List<FeishuDeliveryResultDto> deliveryResults = new ArrayList<FeishuDeliveryResultDto>();
        int deliveredCount = 0;
        for (OutboundEndpoint ep : endpoints) {
            FeishuDeliveryResultDto row = new FeishuDeliveryResultDto();
            row.setChannel(ep.kind == OutboundEndpoint.Kind.FEISHU ? "feishu" : "dingtalk");
            row.setTargetLabel(ep.displayName != null ? ep.displayName : (ep.kind == OutboundEndpoint.Kind.FEISHU ? "飞书" : "钉钉"));
            row.setWebhookUrlMasked(ep.maskedDestination());
            String prefix = "【AiCoze " + scenarioLabel + "】\n智能体：" + e.getName();
            if (ep.displayName != null) {
                prefix += "\n推送备注：" + ep.displayName;
            }
            prefix += "\n\n";
            try {
                if (ep.kind == OutboundEndpoint.Kind.FEISHU) {
                    feishuWebhookClient.sendText(ep.webhookUrl, prefix + body);
                } else if (trimToNull(ep.webhookUrl) != null) {
                    String dingText = DingTalkWebhookClient.ensureSecurityKeywordInText(
                            prefix + body,
                            ep.dingWebhookSecurityKeyword,
                            dingTalkProperties.resolvedWebhookSecurityKeyword()
                    );
                    dingTalkWebhookClient.sendText(ep.webhookUrl, ep.webhookSignSecret, dingText);
                } else {
                    String mdTitle = scenarioLabel + " · " + e.getName();
                    dingTalkOpenApiClient.sendMarkdown(ep.robotCode, ep.openConversationId, mdTitle, prefix + body);
                }
                row.setSuccess(true);
                deliveredCount++;
            } catch (Exception ex) {
                row.setSuccess(false);
                row.setMessage(truncateMessage(ex.getMessage(), 500));
            }
            deliveryResults.add(row);
        }
        return new OutboundDeliveryBundle(deliveryResults, deliveredCount);
    }

    private static String maskWebhookUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return "";
        }
        String u = url.trim();
        if (u.length() <= 14) {
            return "****";
        }
        return "****" + u.substring(u.length() - 10);
    }

    private static String truncateMessage(String m, int max) {
        if (m == null) {
            return null;
        }
        if (m.length() <= max) {
            return m;
        }
        return m.substring(0, max) + "...";
    }

    /**
     * 若传入 feishuTargets 则整表替换子表；若结果为空则回退写入单列 feishu_webhook_url（兼容旧版）。
     */
    private void applyFeishuPersistence(AgentConfig e, List<FeishuTargetRequest> targets, String legacyWebhook) {
        if (targets != null) {
            syncFeishuTargets(e, targets);
        }
        if (e.getFeishuTargets().isEmpty()) {
            e.setFeishuWebhookUrl(trimToNull(legacyWebhook));
        } else {
            e.setFeishuWebhookUrl(null);
        }
    }

    private void syncFeishuTargets(AgentConfig e, List<FeishuTargetRequest> requests) {
        e.getFeishuTargets().clear();
        if (requests == null) {
            return;
        }
        int order = 0;
        for (FeishuTargetRequest r : requests) {
            String url = trimToNull(r.getWebhookUrl());
            if (url == null) {
                continue;
            }
            AgentFeishuTarget t = new AgentFeishuTarget();
            t.setAgent(e);
            t.setDisplayName(trimToNull(r.getDisplayName()));
            t.setWebhookUrl(url);
            t.setEnabled(r.getEnabled() == null || Boolean.TRUE.equals(r.getEnabled()));
            t.setSortOrder(order++);
            e.getFeishuTargets().add(t);
        }
    }

    /** 若传入 dingTalkTargets 则整表替换子表 */
    private void applyDingTalkPersistence(AgentConfig e, List<DingTalkTargetRequest> targets) {
        if (targets != null) {
            syncDingTalkTargets(e, targets);
        }
    }

    private void syncDingTalkTargets(AgentConfig e, List<DingTalkTargetRequest> requests) {
        Map<String, String> urlToSignSecret = new HashMap<String, String>();
        Map<String, String> urlToKeyword = new HashMap<String, String>();
        for (AgentDingTalkTarget ot : new ArrayList<AgentDingTalkTarget>(e.getDingTalkTargets())) {
            String u = trimToNull(ot.getWebhookUrl());
            String s = trimToNull(ot.getWebhookSignSecret());
            if (u != null && s != null) {
                urlToSignSecret.put(u, s);
            }
            String kw = trimToNull(ot.getWebhookSecurityKeyword());
            if (u != null && kw != null) {
                urlToKeyword.put(u, kw);
            }
        }
        e.getDingTalkTargets().clear();
        if (requests == null) {
            return;
        }
        int order = 0;
        for (DingTalkTargetRequest r : requests) {
            String url = trimToNull(r.getWebhookUrl());
            String rc = trimToNull(r.getRobotCode());
            String oc = trimToNull(r.getOpenConversationId());
            boolean hasW = url != null;
            boolean hasO = rc != null && oc != null;
            if (!hasW && !hasO) {
                continue;
            }
            if (hasW && hasO) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "钉钉推送目标不能同时填写 Webhook 与 robotCode/openConversationId");
            }
            AgentDingTalkTarget t = new AgentDingTalkTarget();
            t.setAgent(e);
            t.setDisplayName(trimToNull(r.getDisplayName()));
            t.setWebhookUrl(url);
            t.setRobotCode(rc);
            t.setOpenConversationId(oc);
            if (hasW) {
                String sec;
                if (Boolean.TRUE.equals(r.getClearWebhookSignSecret())) {
                    sec = null;
                } else if (trimToNull(r.getWebhookSignSecret()) != null) {
                    sec = trimToNull(r.getWebhookSignSecret());
                } else {
                    sec = urlToSignSecret.get(url);
                }
                t.setWebhookSignSecret(sec);
                if (trimToNull(r.getWebhookSecurityKeyword()) != null) {
                    t.setWebhookSecurityKeyword(trimToNull(r.getWebhookSecurityKeyword()));
                } else {
                    t.setWebhookSecurityKeyword(urlToKeyword.get(url));
                }
            } else {
                t.setWebhookSignSecret(null);
                t.setWebhookSecurityKeyword(null);
            }
            t.setEnabled(r.getEnabled() == null || Boolean.TRUE.equals(r.getEnabled()));
            t.setSortOrder(r.getSortOrder() != null ? r.getSortOrder() : order);
            e.getDingTalkTargets().add(t);
            order++;
        }
    }

    private List<OutboundEndpoint> collectOutboundEndpoints(AgentConfig e) {
        List<OutboundEndpoint> list = new ArrayList<OutboundEndpoint>();
        boolean anyStructuredFeishu = false;
        for (FeishuTargetDto g : appSettingsService.listEnabledGlobalFeishuSorted()) {
            String u = trimToNull(g.getWebhookUrl());
            if (u == null) {
                continue;
            }
            String label = trimToNull(g.getDisplayName());
            list.add(OutboundEndpoint.feishu(label != null ? "[全局] " + label : "[全局]", u));
            anyStructuredFeishu = true;
        }
        for (GlobalDingTalkTarget gt : globalDingTalkTargetRepository.findAllByOrderBySortOrderAsc()) {
            if (Boolean.FALSE.equals(gt.getEnabled())) {
                continue;
            }
            String label = trimToNull(gt.getDisplayName());
            String glabel = label != null ? "[全局] " + label : "[全局]";
            String u = trimToNull(gt.getWebhookUrl());
            String rc = trimToNull(gt.getRobotCode());
            String oc = trimToNull(gt.getOpenConversationId());
            boolean w = u != null;
            boolean o = rc != null && oc != null;
            if (!w && !o) {
                continue;
            }
            if (w) {
                list.add(OutboundEndpoint.dingWebhook(
                        glabel,
                        u,
                        trimToNull(gt.getWebhookSignSecret()),
                        trimToNull(gt.getWebhookSecurityKeyword())
                ));
            } else {
                list.add(OutboundEndpoint.dingOpenApi(glabel, rc, oc));
            }
        }
        if (e.getFeishuTargets() != null) {
            for (AgentFeishuTarget t : e.getFeishuTargets()) {
                if (Boolean.FALSE.equals(t.getEnabled())) {
                    continue;
                }
                String u = trimToNull(t.getWebhookUrl());
                if (u == null) {
                    continue;
                }
                list.add(OutboundEndpoint.feishu(trimToNull(t.getDisplayName()), u));
                anyStructuredFeishu = true;
            }
        }
        if (e.getDingTalkTargets() != null) {
            for (AgentDingTalkTarget t : e.getDingTalkTargets()) {
                if (Boolean.FALSE.equals(t.getEnabled())) {
                    continue;
                }
                String u = trimToNull(t.getWebhookUrl());
                String rc = trimToNull(t.getRobotCode());
                String oc = trimToNull(t.getOpenConversationId());
                if (u != null) {
                    list.add(OutboundEndpoint.dingWebhook(
                            trimToNull(t.getDisplayName()),
                            u,
                            trimToNull(t.getWebhookSignSecret()),
                            trimToNull(t.getWebhookSecurityKeyword())
                    ));
                } else if (rc != null && oc != null) {
                    list.add(OutboundEndpoint.dingOpenApi(trimToNull(t.getDisplayName()), rc, oc));
                }
            }
        }
        if (!anyStructuredFeishu) {
            String leg = trimToNull(e.getFeishuWebhookUrl());
            if (leg != null) {
                list.add(OutboundEndpoint.feishu(null, leg));
            }
        }
        return list;
    }

    private static final class OutboundEndpoint {
        private enum Kind {
            FEISHU, DINGTALK
        }

        private final Kind kind;
        private final String displayName;
        private final String webhookUrl;
        private final String webhookSignSecret;
        /** 仅钉钉 Webhook：关键词安全模式 */
        private final String dingWebhookSecurityKeyword;
        private final String robotCode;
        private final String openConversationId;

        private OutboundEndpoint(
                Kind kind,
                String displayName,
                String webhookUrl,
                String webhookSignSecret,
                String dingWebhookSecurityKeyword,
                String robotCode,
                String openConversationId
        ) {
            this.kind = kind;
            this.displayName = displayName;
            this.webhookUrl = webhookUrl;
            this.webhookSignSecret = webhookSignSecret;
            this.dingWebhookSecurityKeyword = dingWebhookSecurityKeyword;
            this.robotCode = robotCode;
            this.openConversationId = openConversationId;
        }

        static OutboundEndpoint feishu(String displayName, String webhookUrl) {
            return new OutboundEndpoint(Kind.FEISHU, displayName, webhookUrl, null, null, null, null);
        }

        static OutboundEndpoint dingWebhook(
                String displayName,
                String webhookUrl,
                String webhookSignSecret,
                String webhookSecurityKeyword
        ) {
            return new OutboundEndpoint(
                    Kind.DINGTALK,
                    displayName,
                    webhookUrl,
                    webhookSignSecret,
                    webhookSecurityKeyword,
                    null,
                    null
            );
        }

        static OutboundEndpoint dingOpenApi(String displayName, String robotCode, String openConversationId) {
            return new OutboundEndpoint(Kind.DINGTALK, displayName, null, null, null, robotCode, openConversationId);
        }

        String maskedDestination() {
            if (kind == Kind.FEISHU || trimToNull(webhookUrl) != null) {
                return maskWebhookUrl(webhookUrl);
            }
            return maskDingOpenApi(robotCode, openConversationId);
        }
    }

    private static String maskDingOpenApi(String robotCode, String openConversationId) {
        String rc = robotCode == null ? "" : robotCode.trim();
        if (rc.length() <= 6) {
            return "open-api:****";
        }
        return "open-api:****" + rc.substring(rc.length() - 6);
    }

    private AgentConfigDto toDto(AgentConfig e) {
        AgentConfigDto d = new AgentConfigDto();
        d.setId(e.getId());
        d.setName(e.getName());
        d.setSystemPrompt(e.getSystemPrompt());
        d.setModel(e.getModel());
        d.setTemperature(e.getTemperature());
        d.setEnableThinking(e.getEnableThinking());
        d.setNewsKeyword(e.getNewsKeyword());
        d.setNewsKeyword2(e.getNewsKeyword2());
        d.setScheduleEnabled(e.getScheduleEnabled());
        d.setScheduleTimeZone(e.getScheduleTimeZone());
        List<ScheduleSlotDto> slots = new ArrayList<ScheduleSlotDto>();
        if (e.getScheduleSlots() != null) {
            for (AgentScheduleSlot s : e.getScheduleSlots()) {
                slots.add(toScheduleSlotDto(s));
            }
        }
        d.setScheduleSlots(slots);
        d.setCreatedAt(e.getCreatedAt());
        d.setUpdatedAt(e.getUpdatedAt());

        List<FeishuTargetDto> targets = new ArrayList<FeishuTargetDto>();
        if (e.getFeishuTargets() != null) {
            for (AgentFeishuTarget t : e.getFeishuTargets()) {
                targets.add(toFeishuTargetDto(t));
            }
        }
        if (targets.isEmpty() && trimToNull(e.getFeishuWebhookUrl()) != null) {
            FeishuTargetDto syn = new FeishuTargetDto();
            syn.setDisplayName("（旧版单 Webhook，保存后将迁入列表）");
            syn.setWebhookUrl(e.getFeishuWebhookUrl());
            syn.setEnabled(true);
            syn.setSortOrder(0);
            targets.add(syn);
        }
        d.setFeishuTargets(targets);

        List<DingTalkTargetDto> dingRows = new ArrayList<DingTalkTargetDto>();
        if (e.getDingTalkTargets() != null) {
            for (AgentDingTalkTarget t : e.getDingTalkTargets()) {
                dingRows.add(toDingTalkTargetDto(t));
            }
        }
        d.setDingTalkTargets(dingRows);
        return d;
    }

    private static DingTalkTargetDto toDingTalkTargetDto(AgentDingTalkTarget t) {
        DingTalkTargetDto dto = new DingTalkTargetDto();
        dto.setId(t.getId());
        dto.setDisplayName(t.getDisplayName());
        dto.setWebhookUrl(t.getWebhookUrl());
        String wsec = trimToNull(t.getWebhookSignSecret());
        dto.setWebhookSignSecretConfigured(wsec != null);
        dto.setWebhookSignSecretHint(wsec != null ? maskSignTail(wsec) : null);
        dto.setWebhookSecurityKeyword(t.getWebhookSecurityKeyword());
        dto.setRobotCode(t.getRobotCode());
        dto.setOpenConversationId(t.getOpenConversationId());
        dto.setEnabled(t.getEnabled());
        dto.setSortOrder(t.getSortOrder());
        return dto;
    }

    private static String maskSignTail(String secret) {
        if (secret.length() <= 4) {
            return "****";
        }
        return "****" + secret.substring(secret.length() - 4);
    }

    private static FeishuTargetDto toFeishuTargetDto(AgentFeishuTarget t) {
        FeishuTargetDto dto = new FeishuTargetDto();
        dto.setId(t.getId());
        dto.setDisplayName(t.getDisplayName());
        dto.setWebhookUrl(t.getWebhookUrl());
        dto.setEnabled(t.getEnabled());
        dto.setSortOrder(t.getSortOrder());
        return dto;
    }

    private static ScheduleSlotDto toScheduleSlotDto(AgentScheduleSlot s) {
        ScheduleSlotDto dto = new ScheduleSlotDto();
        dto.setId(s.getId());
        if (s.getTimeOfDay() != null) {
            dto.setTimeOfDay(TIME_OF_DAY_FORMAT.format(s.getTimeOfDay()));
        }
        dto.setEnabled(s.getEnabled());
        dto.setSortOrder(s.getSortOrder());
        return dto;
    }

    private void applyScheduleTimeZone(AgentConfig e, String timeZoneRaw) {
        if (timeZoneRaw == null) {
            return;
        }
        String t = trimToNull(timeZoneRaw);
        if (t == null) {
            e.setScheduleTimeZone("Asia/Shanghai");
            return;
        }
        try {
            ZoneId.of(t);
        } catch (DateTimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无效的时区：" + t);
        }
        e.setScheduleTimeZone(t);
    }

    private void applyScheduleSlotsForCreate(AgentConfig e, List<ScheduleSlotRequest> requests) {
        if (requests != null) {
            syncScheduleSlotsFromRequests(e, requests);
        }
        if (Boolean.TRUE.equals(e.getScheduleEnabled()) && !hasEnabledScheduleSlot(e)) {
            addDefaultScheduleSlot(e);
        }
    }

    private void assertScheduleCoherent(AgentConfig e) {
        if (!Boolean.TRUE.equals(e.getScheduleEnabled())) {
            return;
        }
        if (!hasEnabledScheduleSlot(e)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "启用定时推送时请至少配置一条有效的推送时刻");
        }
    }

    private static boolean hasEnabledScheduleSlot(AgentConfig e) {
        if (e.getScheduleSlots() == null || e.getScheduleSlots().isEmpty()) {
            return false;
        }
        for (AgentScheduleSlot s : e.getScheduleSlots()) {
            if (Boolean.FALSE.equals(s.getEnabled())) {
                continue;
            }
            return true;
        }
        return false;
    }

    private static void addDefaultScheduleSlot(AgentConfig e) {
        AgentScheduleSlot s = new AgentScheduleSlot();
        s.setAgent(e);
        s.setTimeOfDay(LocalTime.of(10, 0, 0));
        s.setEnabled(Boolean.TRUE);
        s.setSortOrder(0);
        e.getScheduleSlots().add(s);
    }

    private void syncScheduleSlotsFromRequests(AgentConfig e, List<ScheduleSlotRequest> requests) {
        if (requests.size() > MAX_SCHEDULE_SLOTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "定时推送时刻最多 " + MAX_SCHEDULE_SLOTS + " 条");
        }
        e.getScheduleSlots().clear();
        int order = 0;
        for (ScheduleSlotRequest r : requests) {
            String raw = trimToNull(r.getTimeOfDay());
            if (raw == null) {
                continue;
            }
            LocalTime t = parseTimeOfDay(raw);
            AgentScheduleSlot s = new AgentScheduleSlot();
            s.setAgent(e);
            s.setTimeOfDay(t);
            s.setEnabled(r.getEnabled() == null || Boolean.TRUE.equals(r.getEnabled()));
            s.setSortOrder(r.getSortOrder() != null ? r.getSortOrder() : order);
            e.getScheduleSlots().add(s);
            order++;
        }
    }

    private static LocalTime parseTimeOfDay(String raw) {
        String s = raw.trim();
        try {
            return LocalTime.parse(s, TIME_OF_DAY_FORMAT);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalTime.parse(s, DateTimeFormatter.ofPattern("H:mm"));
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalTime.parse(s, DateTimeFormatter.ofPattern("HH:mm"));
        } catch (DateTimeParseException ignored) {
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无效的推送时刻（需 HH:mm 或 HH:mm:ss）：" + raw);
    }

    private void applyCreate(AgentConfig e, AgentCreateRequest req) {
        e.setName(req.getName().trim());
        e.setSystemPrompt(req.getSystemPrompt());
        if (req.getModel() != null && !req.getModel().trim().isEmpty()) {
            e.setModel(req.getModel().trim());
        } else {
            e.setModel("deepseek-chat");
        }
        if (req.getTemperature() != null) {
            e.setTemperature(req.getTemperature());
        } else {
            e.setTemperature(0.7D);
        }
        if (req.getEnableThinking() != null) {
            e.setEnableThinking(req.getEnableThinking());
        } else {
            e.setEnableThinking(Boolean.FALSE);
        }
    }

    static String resolveChatModel(AgentConfig e) {
        if (Boolean.TRUE.equals(e.getEnableThinking())) {
            return "deepseek-reasoner";
        }
        String m = e.getModel() == null ? "" : e.getModel().trim();
        if (m.isEmpty()) {
            return "deepseek-chat";
        }
        if ("deepseek-v3.2".equals(m) || "deepseek-v3".equals(m) || "deepseek-v3.1".equals(m)) {
            return "deepseek-chat";
        }
        return m;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String keywordOrDefault(String stored, String def) {
        String t = trimToNull(stored);
        return t == null ? def : t;
    }
}
