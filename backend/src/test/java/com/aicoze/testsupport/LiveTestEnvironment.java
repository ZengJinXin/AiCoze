package com.aicoze.testsupport;

/**
 * 外网联调开关：勿把密钥写进代码，仅在本地/CI 导出环境变量后运行。
 */
public final class LiveTestEnvironment {

    private LiveTestEnvironment() {
    }

    public static boolean liveFlag() {
        return "true".equalsIgnoreCase(safeEnv("AICOZE_LIVE_TEST"));
    }

    public static boolean deepseekLiveEnabled() {
        String key = safeEnv("DEEPSEEK_API_KEY");
        return liveFlag() && key != null && !key.trim().isEmpty();
    }

    /** 仅测飞书 Webhook，不要求 DeepSeek Key */
    public static boolean feishuLiveEnabled() {
        String url = safeEnv("FEISHU_LIVE_WEBHOOK_URL");
        return liveFlag() && url != null && !url.trim().isEmpty();
    }

    private static String safeEnv(String name) {
        try {
            return System.getenv(name);
        } catch (Exception e) {
            return null;
        }
    }
}
