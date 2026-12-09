package com.campus.ershou.common.util;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

public final class ProhibitedText {

    static final List<String> WORDS = List.of(
            "盗版",
            "扫描版",
            "扫描件",
            "电子版",
            "电子书",
            "考试答案",
            "出售答案",
            "试题答案",
            "假证",
            "身份证",
            "学生证"
    );

    private ProhibitedText() {
    }

    public static boolean contains(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        for (String word : WORDS) {
            if (normalized.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
