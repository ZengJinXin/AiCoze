package com.aicoze.service;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 对标 Coze 代码节点：对「插件聚合」文本做轻量去重与截断，减少噪声后再送模型。
 */
@Component
public class SnippetLineFilter {

    private static final int MAX_LINES = 40;
    private static final int KEY_LEN = 96;

    public String filter(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return raw;
        }
        String[] lines = raw.split("\\r?\\n");
        Set<String> seenKeys = new LinkedHashSet<String>();
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String t = line.trim();
            if (t.isEmpty()) {
                continue;
            }
            String key = t.length() > KEY_LEN ? t.substring(0, KEY_LEN) : t;
            if (seenKeys.add(key)) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(t);
            }
            if (seenKeys.size() >= MAX_LINES) {
                break;
            }
        }
        return sb.length() == 0 ? raw.trim() : sb.toString();
    }
}
