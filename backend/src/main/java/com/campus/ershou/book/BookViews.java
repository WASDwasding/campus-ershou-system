package com.campus.ershou.book;

import com.campus.ershou.common.file.FileUrls;
import com.campus.ershou.common.util.Times;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class BookViews {

    private BookViews() {
    }

    static Map<String, Object> assessment(BookAssessment row, List<BookPhoto> photos, List<BookDefect> defects, FileUrls urls, boolean admin) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("assessmentId", row.getId());
        data.put("status", row.getStatus());
        data.put("bookKind", row.getBookKind());
        data.put("title", row.getTitle());
        data.put("grade", row.getGrade());
        data.put("confidence", row.getConfidence());
        data.put("lowConfidence", row.isLowConfidence());
        data.put("gradeCapped", row.isGradeCapped());
        data.put("capReason", row.getCapReason());
        data.put("blankPage", row.isBlankPage());
        data.put("modelVersion", row.getModelVersion());
        data.put("hint", row.getHint());
        data.put("disclaimer", BookGrade.RECOGNITION_DISCLAIMER);
        data.put("photos", photoViews(photos, urls));
        data.put("defects", defectViews(defects));
        data.put("createdAt", Times.at(row.getCreatedAt()));
        data.put("finishedAt", Times.at(row.getFinishedAt()));
        if (admin) {
            data.put("sellerId", row.getSellerId());
            data.put("inspectedAt", Times.at(row.getInspectedAt()));
            data.put("inspectNote", row.getInspectNote());
        }
        return data;
    }

    static List<Map<String, Object>> photoViews(List<BookPhoto> photos, FileUrls urls) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (BookPhoto photo : photos) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileId", photo.getFileId());
            item.put("role", photo.getRole());
            item.put("url", urls.publicUrl(photo.getFileId()));
            item.put("thumbUrl", urls.thumbUrl(photo.getFileId()));
            list.add(item);
        }
        return list;
    }

    static List<Map<String, Object>> defectViews(List<BookDefect> defects) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (BookDefect defect : defects) {
            list.add(defectView(defect.getFileId(), defect.getDefectType(), defect.getX(), defect.getY(), defect.getWidth(), defect.getHeight()));
        }
        return list;
    }

    static Map<String, Object> defectView(String fileId, String type, Integer x, Integer y, Integer width, Integer height) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("fileId", fileId);
        item.put("type", type);
        item.put("x", x);
        item.put("y", y);
        item.put("width", width);
        item.put("height", height);
        return item;
    }
}
