package com.aicoze.service;

import com.aicoze.dto.AppSettingsResponseDto;
import com.aicoze.dto.AppSettingsUpdateDto;
import com.aicoze.dto.DingTalkTargetDto;
import com.aicoze.dto.DingTalkTargetRequest;
import com.aicoze.dto.FeishuTargetDto;
import com.aicoze.dto.FeishuTargetRequest;
import com.aicoze.entity.AppGlobalSettings;
import com.aicoze.entity.GlobalDingTalkTarget;
import com.aicoze.entity.GlobalFeishuTarget;
import com.aicoze.repository.AppGlobalSettingsRepository;
import com.aicoze.repository.GlobalDingTalkTargetRepository;
import com.aicoze.repository.GlobalFeishuTargetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AppSettingsService {

    private final AppGlobalSettingsRepository repository;
    private final GlobalFeishuTargetRepository globalFeishuTargetRepository;
    private final GlobalDingTalkTargetRepository globalDingTalkTargetRepository;

    public AppSettingsService(
            AppGlobalSettingsRepository repository,
            GlobalFeishuTargetRepository globalFeishuTargetRepository,
            GlobalDingTalkTargetRepository globalDingTalkTargetRepository
    ) {
        this.repository = repository;
        this.globalFeishuTargetRepository = globalFeishuTargetRepository;
        this.globalDingTalkTargetRepository = globalDingTalkTargetRepository;
    }

    @Transactional(readOnly = true)
    public AppGlobalSettings getOrCreate() {
        return repository.findById(AppGlobalSettings.SINGLETON_ID).orElseGet(() -> {
            AppGlobalSettings row = new AppGlobalSettings();
            row.setId(AppGlobalSettings.SINGLETON_ID);
            return repository.save(row);
        });
    }

    @Transactional(readOnly = true)
    public AppSettingsResponseDto toResponse() {
        AppGlobalSettings s = repository.findById(AppGlobalSettings.SINGLETON_ID).orElse(null);
        AppSettingsResponseDto dto = new AppSettingsResponseDto();
        if (s == null) {
            dto.setDeepseekBaseUrl("");
            dto.setDefaultModel("");
            dto.setDeepseekApiKeyConfigured(false);
            dto.setDeepseekApiKeyHint(null);
            dto.setDingTalkOpenApiConfigured(false);
            dto.setDingTalkAppKeyHint(null);
            dto.setDingTalkAppSecretHint(null);
            dto.setGlobalFeishuTargets(listAllGlobalFeishuDtos());
            dto.setGlobalDingTalkTargets(listAllGlobalDingTalkDtos());
            return dto;
        }
        dto.setDeepseekBaseUrl(s.getDeepseekBaseUrl() != null ? s.getDeepseekBaseUrl() : "");
        dto.setDefaultModel(s.getDefaultModel() != null ? s.getDefaultModel() : "");
        String key = s.getDeepseekApiKey();
        boolean configured = key != null && !key.trim().isEmpty();
        dto.setDeepseekApiKeyConfigured(configured);
        dto.setDeepseekApiKeyHint(configured ? maskKey(key.trim()) : null);
        String dtk = s.getDingtalkAppKey();
        String dts = s.getDingtalkAppSecret();
        boolean dtOk = dtk != null && !dtk.trim().isEmpty() && dts != null && !dts.trim().isEmpty();
        dto.setDingTalkOpenApiConfigured(dtOk);
        dto.setDingTalkAppKeyHint(dtOk ? maskKey(dtk.trim()) : null);
        dto.setDingTalkAppSecretHint(dtOk ? maskKey(dts.trim()) : null);
        dto.setGlobalFeishuTargets(listAllGlobalFeishuDtos());
        dto.setGlobalDingTalkTargets(listAllGlobalDingTalkDtos());
        return dto;
    }

    @Transactional
    public AppSettingsResponseDto update(AppSettingsUpdateDto body) {
        if (body == null) {
            return toResponse();
        }
        AppGlobalSettings s = getOrCreate();
        if (body.getDeepseekBaseUrl() != null) {
            String u = body.getDeepseekBaseUrl().trim();
            s.setDeepseekBaseUrl(u.isEmpty() ? null : u);
        }
        if (body.getDefaultModel() != null) {
            String m = body.getDefaultModel().trim();
            s.setDefaultModel(m.isEmpty() ? null : m);
        }
        if (Boolean.TRUE.equals(body.getUpdateDeepseekApiKey())) {
            String k = body.getDeepseekApiKey();
            if (k == null || k.trim().isEmpty()) {
                s.setDeepseekApiKey(null);
            } else {
                s.setDeepseekApiKey(k.trim());
            }
        }
        if (Boolean.TRUE.equals(body.getUpdateDingTalkOpenApiCredentials())) {
            String dk = body.getDingTalkAppKey();
            String dsec = body.getDingTalkAppSecret();
            boolean kBlank = dk == null || dk.trim().isEmpty();
            boolean sBlank = dsec == null || dsec.trim().isEmpty();
            if (kBlank != sBlank) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "钉钉应用凭证需同时填写 Client ID 与 Secret，或两者皆留空以清除"
                );
            }
            if (kBlank) {
                s.setDingtalkAppKey(null);
                s.setDingtalkAppSecret(null);
            } else {
                s.setDingtalkAppKey(dk.trim());
                s.setDingtalkAppSecret(dsec.trim());
            }
        }
        if (body.getGlobalFeishuTargets() != null) {
            replaceGlobalFeishuTargets(body.getGlobalFeishuTargets());
        }
        if (body.getGlobalDingTalkTargets() != null) {
            replaceGlobalDingTalkTargets(body.getGlobalDingTalkTargets());
        }
        repository.save(s);
        return toResponse();
    }

    /** 供 LLM 调用：库中配置的 Key，可能为空 */
    @Transactional(readOnly = true)
    public String getDeepseekApiKeyForUse() {
        return repository.findById(AppGlobalSettings.SINGLETON_ID)
                .map(AppGlobalSettings::getDeepseekApiKey)
                .filter(k -> k != null && !k.trim().isEmpty())
                .map(String::trim)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public String getDeepseekBaseUrlForUse() {
        return repository.findById(AppGlobalSettings.SINGLETON_ID)
                .map(AppGlobalSettings::getDeepseekBaseUrl)
                .filter(u -> u != null && !u.trim().isEmpty())
                .map(String::trim)
                .orElse(null);
    }

    /** 库中钉钉 Client ID；与 {@link #getDingtalkAppSecretForUse()} 成对出现 */
    @Transactional(readOnly = true)
    public String getDingtalkAppKeyForUse() {
        return repository.findById(AppGlobalSettings.SINGLETON_ID)
                .map(AppGlobalSettings::getDingtalkAppKey)
                .filter(k -> k != null && !k.trim().isEmpty())
                .map(String::trim)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public String getDingtalkAppSecretForUse() {
        return repository.findById(AppGlobalSettings.SINGLETON_ID)
                .map(AppGlobalSettings::getDingtalkAppSecret)
                .filter(k -> k != null && !k.trim().isEmpty())
                .map(String::trim)
                .orElse(null);
    }

    /** 已启用且 URL 非空的系统级 Webhook，顺序与配置一致，供简报推送合并使用 */
    @Transactional(readOnly = true)
    public List<FeishuTargetDto> listEnabledGlobalFeishuSorted() {
        return globalFeishuTargetRepository.findAllByOrderBySortOrderAsc().stream()
                .filter(t -> t.getEnabled() != Boolean.FALSE)
                .map(this::toGlobalFeishuDto)
                .filter(d -> d.getWebhookUrl() != null && !d.getWebhookUrl().trim().isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * 供 Webhook 自检：按完整 Webhook URL 查找全局钉钉目标上保存的加签密钥（未配置则 empty）。
     */
    @Transactional(readOnly = true)
    public Optional<String> findGlobalDingTalkSignSecretByWebhookUrl(String webhookUrl) {
        String u = trimToNull(webhookUrl);
        if (u == null) {
            return Optional.empty();
        }
        return globalDingTalkTargetRepository.findAllByOrderBySortOrderAsc().stream()
                .filter(t -> u.equals(trimToNull(t.getWebhookUrl())))
                .map(t -> trimToNull(t.getWebhookSignSecret()))
                .filter(s -> s != null)
                .findFirst();
    }

    /** 供 Webhook 自检：按 URL 查找全局钉钉目标上保存的「关键词」安全词。 */
    @Transactional(readOnly = true)
    public Optional<String> findGlobalDingTalkWebhookKeywordByWebhookUrl(String webhookUrl) {
        String u = trimToNull(webhookUrl);
        if (u == null) {
            return Optional.empty();
        }
        return globalDingTalkTargetRepository.findAllByOrderBySortOrderAsc().stream()
                .filter(t -> u.equals(trimToNull(t.getWebhookUrl())))
                .map(t -> trimToNull(t.getWebhookSecurityKeyword()))
                .filter(s -> s != null)
                .findFirst();
    }

    @Transactional(readOnly = true)
    public List<DingTalkTargetDto> listEnabledGlobalDingTalkSorted() {
        return globalDingTalkTargetRepository.findAllByOrderBySortOrderAsc().stream()
                .filter(t -> t.getEnabled() != Boolean.FALSE)
                .map(this::toGlobalDingTalkDto)
                .filter(d -> dingTargetDtoIsDeliverable(d))
                .collect(Collectors.toList());
    }

    private static boolean dingTargetDtoIsDeliverable(DingTalkTargetDto d) {
        boolean w = d.getWebhookUrl() != null && !d.getWebhookUrl().trim().isEmpty();
        boolean o = d.getRobotCode() != null && !d.getRobotCode().trim().isEmpty()
                && d.getOpenConversationId() != null && !d.getOpenConversationId().trim().isEmpty();
        return w || o;
    }

    private List<FeishuTargetDto> listAllGlobalFeishuDtos() {
        List<FeishuTargetDto> list = new ArrayList<FeishuTargetDto>();
        for (GlobalFeishuTarget t : globalFeishuTargetRepository.findAllByOrderBySortOrderAsc()) {
            list.add(toGlobalFeishuDto(t));
        }
        return list;
    }

    private List<DingTalkTargetDto> listAllGlobalDingTalkDtos() {
        List<DingTalkTargetDto> list = new ArrayList<DingTalkTargetDto>();
        for (GlobalDingTalkTarget t : globalDingTalkTargetRepository.findAllByOrderBySortOrderAsc()) {
            list.add(toGlobalDingTalkDto(t));
        }
        return list;
    }

    private FeishuTargetDto toGlobalFeishuDto(GlobalFeishuTarget t) {
        FeishuTargetDto d = new FeishuTargetDto();
        d.setId(t.getId());
        d.setDisplayName(t.getDisplayName());
        d.setWebhookUrl(t.getWebhookUrl());
        d.setEnabled(t.getEnabled());
        d.setSortOrder(t.getSortOrder());
        return d;
    }

    private DingTalkTargetDto toGlobalDingTalkDto(GlobalDingTalkTarget t) {
        DingTalkTargetDto d = new DingTalkTargetDto();
        d.setId(t.getId());
        d.setDisplayName(t.getDisplayName());
        d.setWebhookUrl(t.getWebhookUrl());
        String wsec = trimToNull(t.getWebhookSignSecret());
        d.setWebhookSignSecretConfigured(wsec != null);
        d.setWebhookSignSecretHint(wsec != null ? maskKey(wsec) : null);
        d.setWebhookSecurityKeyword(t.getWebhookSecurityKeyword());
        d.setRobotCode(t.getRobotCode());
        d.setOpenConversationId(t.getOpenConversationId());
        d.setEnabled(t.getEnabled());
        d.setSortOrder(t.getSortOrder());
        return d;
    }

    private void replaceGlobalFeishuTargets(List<FeishuTargetRequest> requests) {
        globalFeishuTargetRepository.deleteAll();
        if (requests == null || requests.isEmpty()) {
            return;
        }
        int order = 0;
        List<GlobalFeishuTarget> batch = new ArrayList<GlobalFeishuTarget>();
        for (FeishuTargetRequest r : requests) {
            String url = trimToNull(r.getWebhookUrl());
            if (url == null) {
                continue;
            }
            GlobalFeishuTarget t = new GlobalFeishuTarget();
            t.setDisplayName(trimToNull(r.getDisplayName()));
            t.setWebhookUrl(url);
            t.setEnabled(r.getEnabled() == null || Boolean.TRUE.equals(r.getEnabled()));
            t.setSortOrder(order++);
            batch.add(t);
        }
        globalFeishuTargetRepository.saveAll(batch);
    }

    private void replaceGlobalDingTalkTargets(List<DingTalkTargetRequest> requests) {
        List<GlobalDingTalkTarget> oldList = globalDingTalkTargetRepository.findAll();
        Map<String, String> urlToSignSecret = new HashMap<String, String>();
        Map<String, String> urlToKeyword = new HashMap<String, String>();
        for (GlobalDingTalkTarget o : oldList) {
            String u = trimToNull(o.getWebhookUrl());
            String s = trimToNull(o.getWebhookSignSecret());
            if (u != null && s != null) {
                urlToSignSecret.put(u, s);
            }
            String kw = trimToNull(o.getWebhookSecurityKeyword());
            if (u != null && kw != null) {
                urlToKeyword.put(u, kw);
            }
        }
        globalDingTalkTargetRepository.deleteAll();
        if (requests == null || requests.isEmpty()) {
            return;
        }
        int order = 0;
        List<GlobalDingTalkTarget> batch = new ArrayList<GlobalDingTalkTarget>();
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
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "钉钉全局目标不能同时填写 Webhook 与 robotCode/openConversationId");
            }
            GlobalDingTalkTarget t = new GlobalDingTalkTarget();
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
            batch.add(t);
            order++;
        }
        globalDingTalkTargetRepository.saveAll(batch);
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String maskKey(String key) {
        if (key.length() <= 4) {
            return "****";
        }
        return "****" + key.substring(key.length() - 4);
    }
}
