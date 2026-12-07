package com.campus.ershou.book;

import java.util.Map;
import java.util.Set;

public final class BookGrade {

    public static final Set<String> GRADES = Set.of("A", "B", "C", "D", "E");
    public static final Set<String> KINDS = Set.of("TEXTBOOK", "PROFESSIONAL", "LITERATURE", "LEISURE");
    public static final Set<String> ROLES = Set.of("COVER", "SPINE", "INNER", "COPYRIGHT");
    public static final Set<String> CONTENT_ROLES = Set.of("COVER", "SPINE", "INNER");
    public static final Set<String> DEFECTS = Set.of(
            "FOLDED_CORNER", "STAIN", "DAMAGE", "NOTE", "MISSING_PAGE", "WATER");
    public static final String MODEL_CONFIRMED = "MODEL_CONFIRMED";
    public static final String SELLER_REPORTED = "SELLER_REPORTED";
    public static final String DISCLAIMER_MODEL = "以下为卖家确认的成色";
    public static final String DISCLAIMER_SELLER = "以下为卖家自报的成色";
    public static final String RECOGNITION_DISCLAIMER = "识别结果供卖家确认，不代表平台保证成色";
    public static final int LOW_CONFIDENCE = 55;

    private static final Map<String, String> DEFECT_FLOOR = Map.of(
            "FOLDED_CORNER", "B",
            "STAIN", "B",
            "NOTE", "C",
            "MISSING_PAGE", "D",
            "WATER", "D",
            "DAMAGE", "E"
    );
    private static final Map<String, String> DEFECT_LABEL = Map.of(
            "FOLDED_CORNER", "折角",
            "STAIN", "污渍",
            "NOTE", "笔记",
            "MISSING_PAGE", "缺页",
            "WATER", "水渍",
            "DAMAGE", "破损"
    );

    private BookGrade() {
    }

    public static String worse(String left, String right) {
        return rank(left) >= rank(right) ? left : right;
    }

    public static String floor(String defectType) {
        return DEFECT_FLOOR.get(defectType);
    }

    public static String capReason(String defectType) {
        String label = DEFECT_LABEL.getOrDefault(defectType, "瑕疵");
        return "检出" + label + "，成色最高记为 " + floor(defectType);
    }

    public static String conditionCode(String grade) {
        return switch (grade) {
            case "A" -> "LIKE_NEW";
            case "B" -> "GOOD";
            case "C" -> "FAIR";
            case "D", "E" -> "POOR";
            default -> null;
        };
    }

    public static String disclaimer(String source) {
        return SELLER_REPORTED.equals(source) ? DISCLAIMER_SELLER : DISCLAIMER_MODEL;
    }

    public static int[] band(String grade) {
        return switch (grade) {
            case "A" -> new int[]{1500, 3000};
            case "B" -> new int[]{800, 2000};
            case "C" -> new int[]{400, 1200};
            case "D" -> new int[]{200, 800};
            case "E" -> new int[]{100, 400};
            default -> null;
        };
    }

    public static String suggestionLabel(String suggestion) {
        return switch (suggestion) {
            case "MATCH" -> "相符";
            case "MISMATCH" -> "不符";
            case "INSUFFICIENT" -> "证据不足";
            default -> "未知";
        };
    }

    private static int rank(String grade) {
        return switch (grade == null ? "" : grade) {
            case "A" -> 0;
            case "B" -> 1;
            case "C" -> 2;
            case "D" -> 3;
            case "E" -> 4;
            default -> -1;
        };
    }
}
