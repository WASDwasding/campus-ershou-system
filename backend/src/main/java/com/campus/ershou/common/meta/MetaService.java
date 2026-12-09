package com.campus.ershou.common.meta;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MetaService {

    public Map<String, Object> meta() {
        Map<String, Object> enums = new LinkedHashMap<>();
        enums.put("goodsCondition", List.of(
                item("NEW", "全新"),
                item("LIKE_NEW", "几乎全新"),
                item("GOOD", "轻微使用痕迹"),
                item("FAIR", "明显使用痕迹"),
                item("POOR", "有瑕疵但可用")
        ));
        enums.put("goodsStatus", List.of(
                item("ON_SALE", "在售"),
                item("RESERVED", "已预约"),
                item("MEETUP", "待面交"),
                item("DISPUTED", "申诉中"),
                item("SOLD", "已售出"),
                item("OFF_SHELF", "已下架"),
                item("REMOVED", "管理员下架"),
                item("DELETED", "已删除")
        ));
        enums.put("orderStatus", List.of(
                item("PENDING_PAY", "已预约"),
                item("PAID", "待面交"),
                item("COMPLETED", "已完成"),
                item("CANCELLED", "已取消"),
                item("DISPUTED", "申诉中")
        ));
        enums.put("paymentStatus", List.of(
                item("PENDING", "待支付"),
                item("PAID", "已支付"),
                item("CANCELLED", "已取消"),
                item("MOCK_REFUNDED", "模拟退回")
        ));
        enums.put("userStatus", List.of(
                item("ACTIVE", "正常")
        ));
        enums.put("verifyStatus", List.of(
                item("UNVERIFIED", "未认证"),
                item("PENDING", "审核中"),
                item("VERIFIED", "已认证"),
                item("REJECTED", "已驳回")
        ));
        enums.put("buildingType", List.of(
                item("DORM", "宿舍"),
                item("TEACHING", "教学楼"),
                item("CANTEEN", "食堂"),
                item("LIBRARY", "图书馆"),
                item("GATE", "校门"),
                item("OTHER", "其他")
        ));
        enums.put("disputeReason", List.of(
                item("GOODS_MISMATCH", "货不对版"),
                item("FALSE_DESCRIPTION", "虚假描述"),
                item("SUSPECTED_FRAUD", "疑似欺诈"),
                item("MISSED_MEETUP", "未按约定面交")
        ));
        enums.put("disputeStatus", List.of(
                item("OPEN", "处理中"),
                item("WITHDRAWN", "已撤回"),
                item("REJECTED", "已驳回"),
                item("RESOLVED", "已结案")
        ));
        enums.put("disputeResult", List.of(
                item("CANCEL", "取消订单"),
                item("COMPLETE", "继续完成"),
                item("REJECT", "驳回")
        ));
        enums.put("reportStatus", List.of(
                item("PENDING", "待处理"),
                item("DISMISSED", "已驳回"),
                item("REMOVED", "已下架")
        ));
        enums.put("messageType", List.of(
                item("TEXT", "文字")
        ));
        enums.put("bookGrade", List.of(
                item("A", "几乎全新"),
                item("B", "有折角或铅笔痕迹"),
                item("C", "有钢笔笔记"),
                item("D", "缺页或水渍"),
                item("E", "破损")
        ));
        enums.put("bookKind", List.of(
                item("TEXTBOOK", "教材"),
                item("PROFESSIONAL", "专业书"),
                item("LITERATURE", "文学书"),
                item("LEISURE", "闲书")
        ));
        enums.put("bookPhotoRole", List.of(
                item("COVER", "封面"),
                item("SPINE", "书脊"),
                item("INNER", "内页"),
                item("COPYRIGHT", "版权页")
        ));
        enums.put("bookDefect", List.of(
                item("FOLDED_CORNER", "折角"),
                item("STAIN", "污渍"),
                item("NOTE", "笔记"),
                item("MISSING_PAGE", "缺页"),
                item("WATER", "水渍"),
                item("DAMAGE", "破损")
        ));
        enums.put("bookGradeSource", List.of(
                item("MODEL_CONFIRMED", "卖家确认的成色"),
                item("SELLER_REPORTED", "卖家自报")
        ));
        enums.put("bookSuggestion", List.of(
                item("MATCH", "相符"),
                item("MISMATCH", "不符"),
                item("INSUFFICIENT", "证据不足")
        ));
        enums.put("whitelistStatus", List.of(
                item("ACTIVE", "在校"),
                item("LEFT", "已离校")
        ));
        enums.put("invoiceStatus", List.of(
                item("ISSUED", "已开具"),
                item("VOID", "已作废")
        ));
        enums.put("shipmentStatus", List.of(
                item("PICKED_UP", "已揽收"),
                item("IN_TRANSIT", "运输中"),
                item("DELIVERED", "已签收")
        ));

        Map<String, Object> limits = new LinkedHashMap<>();
        limits.put("payTimeoutMinutes", 15);
        limits.put("priceMin", 1);
        limits.put("priceMax", 9999900);
        limits.put("titleMin", 2);
        limits.put("titleMax", 30);
        limits.put("descriptionMin", 1);
        limits.put("descriptionMax", 500);
        limits.put("aliasMaxCount", 5);
        limits.put("aliasMax", 20);
        limits.put("tradeNoteMax", 100);
        limits.put("goodsImageMaxCount", 9);
        limits.put("goodsImageMaxBytes", 20 * 1024 * 1024);
        limits.put("nicknameMax", 16);
        limits.put("bioMax", 60);
        limits.put("messageMin", 1);
        limits.put("messageMax", 500);
        limits.put("bookDisputeDays", 7);
        limits.put("bookAssessPerDay", 20);
        limits.put("passwordMin", 8);
        limits.put("passwordMax", 64);
        limits.put("realNameMax", 20);
        limits.put("collegeMax", 30);
        limits.put("disputeDescriptionMin", 10);
        limits.put("disputeDescriptionMax", 500);
        limits.put("evidenceMaxCount", 3);
        limits.put("reportDescriptionMin", 1);
        limits.put("reportDescriptionMax", 300);
        limits.put("aiDailyDraft", 20);
        limits.put("aiDailyQuote", 20);
        limits.put("aiTimeoutSeconds", 10);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enums", enums);
        data.put("limits", limits);
        return data;
    }

    private static Map<String, String> item(String value, String label) {
        return Map.of("value", value, "label", label);
    }
}
