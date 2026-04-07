package com.aicoze.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnippetLineFilterTest {

    private final SnippetLineFilter filter = new SnippetLineFilter();

    @Test
    void dedupesSimilarLines() {
        String in = "标题A 内容\n标题A 内容\n标题B\n";
        String out = filter.filter(in);
        assertTrue(out.contains("标题A"));
        assertTrue(out.contains("标题B"));
        assertEquals(2, out.split("\n").length);
    }
}
