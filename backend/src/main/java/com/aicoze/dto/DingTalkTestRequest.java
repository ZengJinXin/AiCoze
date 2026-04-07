package com.aicoze.dto;

/**
 * 开放平台机器人发群消息自检（不写入数据库）。
 */
public class DingTalkTestRequest {

    private String robotCode;
    private String openConversationId;
    /** 可选，默认「AiCoze 钉钉测试」 */
    private String title;
    /** 可选 Markdown 正文 */
    private String markdownText;

    public String getRobotCode() {
        return robotCode;
    }

    public void setRobotCode(String robotCode) {
        this.robotCode = robotCode;
    }

    public String getOpenConversationId() {
        return openConversationId;
    }

    public void setOpenConversationId(String openConversationId) {
        this.openConversationId = openConversationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMarkdownText() {
        return markdownText;
    }

    public void setMarkdownText(String markdownText) {
        this.markdownText = markdownText;
    }
}
