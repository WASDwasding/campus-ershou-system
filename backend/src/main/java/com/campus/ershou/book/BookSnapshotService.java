package com.campus.ershou.book;

import com.campus.ershou.common.file.FileUrls;
import com.campus.ershou.common.util.Times;
import com.campus.ershou.goods.GoodsImageRow;
import com.campus.ershou.goods.GoodsMapper;
import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookSnapshotService {

    private final BookMapper bookMapper;
    private final GoodsMapper goodsMapper;
    private final ObjectMapper objectMapper;
    private final FileUrls fileUrls;

    public BookSnapshotService(BookMapper bookMapper, GoodsMapper goodsMapper, ObjectMapper objectMapper, FileUrls fileUrls) {
        this.bookMapper = bookMapper;
        this.goodsMapper = goodsMapper;
        this.objectMapper = objectMapper;
        this.fileUrls = fileUrls;
    }

    public void onCompleted(long orderId, long goodsId) {
        if (bookMapper.findSnapshot(orderId) != null) {
            return;
        }
        BookListing listing = bookMapper.findListing(goodsId);
        if (listing == null) {
            return;
        }
        Map<String, String> roles = new HashMap<>();
        for (BookPhoto photo : bookMapper.listPhotos(listing.getAssessmentId())) {
            roles.put(photo.getFileId(), photo.getRole());
        }
        ArrayNode photos = objectMapper.createArrayNode();
        for (GoodsImageRow image : goodsMapper.listImages(List.of(goodsId))) {
            photos.addObject()
                    .put("fileId", image.getFileId())
                    .put("role", roles.get(image.getFileId()));
        }
        ArrayNode defects = objectMapper.createArrayNode();
        for (BookDefect defect : bookMapper.listDefects(listing.getAssessmentId())) {
            defects.addObject()
                    .put("fileId", defect.getFileId())
                    .put("type", defect.getDefectType())
                    .put("x", defect.getX())
                    .put("y", defect.getY())
                    .put("width", defect.getWidth())
                    .put("height", defect.getHeight());
        }
        BookSnapshotRow row = new BookSnapshotRow();
        row.setOrderId(orderId);
        row.setGoodsId(goodsId);
        row.setAssessmentId(listing.getAssessmentId());
        row.setGrade(listing.getGrade());
        row.setGradeSource(listing.getGradeSource());
        row.setBookKind(listing.getBookKind());
        row.setEdition(listing.getEdition());
        row.setIsbn(listing.getIsbn());
        row.setPhotosJson(photos.toString());
        row.setDefectsJson(defects.toString());
        try {
            bookMapper.insertSnapshot(row);
        } catch (DuplicateKeyException ex) {
            // 双方确认几乎同时到达时，保留先写入的那一份。
        }
    }

    public Map<String, Object> view(long orderId) {
        BookSnapshotRow row = bookMapper.findSnapshot(orderId);
        if (row == null) {
            return null;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("grade", row.getGrade());
        data.put("gradeSource", row.getGradeSource());
        data.put("disclaimer", BookGrade.disclaimer(row.getGradeSource()));
        data.put("bookKind", row.getBookKind());
        data.put("edition", row.getEdition());
        data.put("isbn", row.getIsbn());
        data.put("assessmentId", row.getAssessmentId());
        data.put("photos", photos(row.getPhotosJson()));
        data.put("defects", jsonList(row.getDefectsJson()));
        data.put("frozenAt", Times.at(row.getFrozenAt()));
        return data;
    }

    private List<Map<String, Object>> photos(String raw) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (JsonNode item : array(raw)) {
            String fileId = item.path("fileId").asText(null);
            Map<String, Object> photo = new LinkedHashMap<>();
            photo.put("fileId", fileId);
            photo.put("role", item.path("role").isNull() ? null : item.path("role").asText());
            photo.put("url", fileId == null ? null : fileUrls.publicUrl(fileId));
            photo.put("thumbUrl", fileId == null ? null : fileUrls.thumbUrl(fileId));
            list.add(photo);
        }
        return list;
    }

    private List<Map<String, Object>> jsonList(String raw) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (JsonNode item : array(raw)) {
            list.add(objectMapper.convertValue(item, Map.class));
        }
        return list;
    }

    private List<JsonNode> array(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            JsonNode node = objectMapper.readTree(raw);
            if (!node.isArray()) {
                return List.of();
            }
            List<JsonNode> list = new ArrayList<>();
            node.forEach(list::add);
            return list;
        } catch (JacksonException ex) {
            return List.of();
        }
    }
}
