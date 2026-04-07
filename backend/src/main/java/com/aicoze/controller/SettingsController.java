package com.aicoze.controller;

import com.aicoze.client.DingTalkOpenApiClient;
import com.aicoze.client.DingTalkWebhookClient;
import com.aicoze.config.DingTalkProperties;
import com.aicoze.dto.AppSettingsResponseDto;
import com.aicoze.dto.AppSettingsUpdateDto;
import com.aicoze.dto.DingTalkTestRequest;
import com.aicoze.dto.DingTalkTestResponse;
import com.aicoze.dto.DingTalkWebhookTestRequest;
import com.aicoze.service.AppSettingsService;
import com.aicoze.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final AppSettingsService appSettingsService;
    private final AuditService auditService;
    private final DingTalkOpenApiClient dingTalkOpenApiClient;
    private final DingTalkWebhookClient dingTalkWebhookClient;
    private final DingTalkProperties dingTalkProperties;

    public SettingsController(
            AppSettingsService appSettingsService,
            AuditService auditService,
            DingTalkOpenApiClient dingTalkOpenApiClient,
            DingTalkWebhookClient dingTalkWebhookClient,
            DingTalkProperties dingTalkProperties
    ) {
        this.appSettingsService = appSettingsService;
        this.auditService = auditService;
        this.dingTalkOpenApiClient = dingTalkOpenApiClient;
        this.dingTalkWebhookClient = dingTalkWebhookClient;
        this.dingTalkProperties = dingTalkProperties;
    }

    @GetMapping
    public AppSettingsResponseDto get() {
        return appSettingsService.toResponse();
    }

    @PutMapping
    public AppSettingsResponseDto put(@RequestBody AppSettingsUpdateDto body) {
        AppSettingsResponseDto updated = appSettingsService.update(body);
        auditService.record(
                "SETTINGS_UPDATE",
                "AppSettings",
                "1",
                "defaultModel=" + updated.getDefaultModel()
        );
        return updated;
    }

    /**
     * 使用环境变量或库中保存的钉钉 Client ID/Secret 换票，向指定群发送一条 Markdown 测试消息（不写库）。
     */
    @PostMapping("/dingtalk-test")
    public DingTalkTestResponse dingTalkTest(@RequestBody DingTalkTestRequest body) {
        if (body == null
                || !StringUtils.hasText(body.getRobotCode())
                || !StringUtils.hasText(body.getOpenConversationId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请提供 robotCode 与 openConversationId");
        }
        String title = StringUtils.hasText(body.getTitle()) ? body.getTitle().trim() : "AiCoze 钉钉测试";
        String md = StringUtils.hasText(body.getMarkdownText())
                ? body.getMarkdownText().trim()
                : "### 测试\n\n来自 AiCoze 后端 `POST /api/settings/dingtalk-test`，时间：`"
                        + java.time.Instant.now()
                        + "`";
        dingTalkOpenApiClient.sendMarkdown(
                body.getRobotCode().trim(),
                body.getOpenConversationId().trim(),
                title,
                md
        );
        auditService.record("DINGTALK_TEST", "DingTalkOpenApi", body.getRobotCode().trim(), "ok");
        return new DingTalkTestResponse(true, "已调用钉钉发群消息接口，请到群内查看");
    }

    /**
     * 旧版自定义机器人：向 Webhook 发送一条文本测试消息（不写库）。
     */
    @PostMapping("/dingtalk-webhook-test")
    public DingTalkTestResponse dingTalkWebhookTest(@RequestBody DingTalkWebhookTestRequest body) {
        if (body == null || !StringUtils.hasText(body.getWebhookUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请提供 webhookUrl");
        }
        String url = body.getWebhookUrl().trim();
        String signSecret = StringUtils.hasText(body.getWebhookSignSecret())
                ? body.getWebhookSignSecret().trim()
                : appSettingsService.findGlobalDingTalkSignSecretByWebhookUrl(url).orElse(null);
        String perKw = appSettingsService.findGlobalDingTalkWebhookKeywordByWebhookUrl(url).orElse(null);
        String testText = DingTalkWebhookClient.ensureSecurityKeywordInText(
                "【AiCoze 测试】钉钉自定义机器人 Webhook 联调成功，时间：" + java.time.Instant.now(),
                perKw,
                dingTalkProperties.resolvedWebhookSecurityKeyword()
        );
        dingTalkWebhookClient.sendText(url, signSecret, testText);
        auditService.record("DINGTALK_WEBHOOK_TEST", "DingTalkWebhook", maskWebhook(url), "ok");
        return new DingTalkTestResponse(true, "已向 Webhook 发送测试文本，请到群内查看");
    }

    private static String maskWebhook(String url) {
        if (url.length() <= 24) {
            return "****";
        }
        return url.substring(0, 12) + "…" + url.substring(url.length() - 8);
    }
}
