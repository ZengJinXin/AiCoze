package com.aicoze.service;

import com.aicoze.entity.AgentConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgentConfigServiceResolveModelTest {

    @Test
    void thinkingUsesReasoner() {
        AgentConfig e = new AgentConfig();
        e.setEnableThinking(true);
        e.setModel("deepseek-chat");
        assertEquals("deepseek-reasoner", AgentConfigService.resolveChatModel(e));
    }

    @Test
    void mapsLegacyDashScopeNames() {
        AgentConfig e = new AgentConfig();
        e.setEnableThinking(false);
        e.setModel("deepseek-v3.2");
        assertEquals("deepseek-chat", AgentConfigService.resolveChatModel(e));
    }

    @Test
    void preservesExplicitModel() {
        AgentConfig e = new AgentConfig();
        e.setEnableThinking(false);
        e.setModel("deepseek-chat");
        assertEquals("deepseek-chat", AgentConfigService.resolveChatModel(e));
    }
}
