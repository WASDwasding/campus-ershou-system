package com.campus.ershou.book;

import com.campus.ershou.common.file.FileUrls;
import com.campus.ershou.goods.GoodsImageRow;
import com.campus.ershou.goods.GoodsMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BookCatalog {

    private final BookMapper bookMapper;
    private final GoodsMapper goodsMapper;
    private final FileUrls fileUrls;

    public BookCatalog(BookMapper bookMapper, GoodsMapper goodsMapper, FileUrls fileUrls) {
        this.bookMapper = bookMapper;
        this.goodsMapper = goodsMapper;
        this.fileUrls = fileUrls;
    }

    public Map<Long, BookListing> summaries(Collection<Long> goodsIds) {
        if (goodsIds == null || goodsIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, BookListing> found = new HashMap<>();
        for (BookListing listing : bookMapper.listListings(goodsIds)) {
            found.put(listing.getGoodsId(), listing);
        }
        return found;
    }

    public boolean hasListing(long goodsId) {
        return bookMapper.findListing(goodsId) != null;
    }

    public boolean missingRequired(long goodsId) {
        BookListing listing = bookMapper.findListing(goodsId);
        if (listing == null) {
            return false;
        }
        return !requiredPresent(listing, goodsMapper.listImages(List.of(goodsId)));
    }

    public Map<String, Object> detail(long goodsId) {
        BookListing listing = bookMapper.findListing(goodsId);
        if (listing == null) {
            return null;
        }
        List<BookDefect> defects = bookMapper.listDefects(listing.getAssessmentId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bookKind", listing.getBookKind());
        data.put("edition", listing.getEdition());
        data.put("isbn", listing.getIsbn());
        data.put("grade", listing.getGrade());
        data.put("gradeSource", listing.getGradeSource());
        data.put("disclaimer", listing.getDisclaimer());
        data.put("assessmentId", listing.getAssessmentId());
        data.put("defects", BookViews.defectViews(defects));
        data.put("defectNote", defects.isEmpty() ? defectNote(listing.getGradeSource()) : null);
        return data;
    }

    public List<Map<String, Object>> photoCards(long goodsId) {
        BookListing listing = bookMapper.findListing(goodsId);
        if (listing == null) {
            return null;
        }
        Map<String, String> roles = new HashMap<>();
        for (BookPhoto photo : bookMapper.listPhotos(listing.getAssessmentId())) {
            roles.put(photo.getFileId(), photo.getRole());
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (GoodsImageRow image : goodsMapper.listImages(List.of(goodsId))) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileId", image.getFileId());
            item.put("role", roles.get(image.getFileId()));
            item.put("url", fileUrls.publicUrl(image.getFileId()));
            item.put("thumbUrl", fileUrls.thumbUrl(image.getFileId()));
            list.add(item);
        }
        return list;
    }

    private boolean requiredPresent(BookListing listing, List<GoodsImageRow> images) {
        Set<String> roles = rolesOf(listing.getAssessmentId(), images);
        if (!roles.containsAll(BookGrade.CONTENT_ROLES)) {
            return false;
        }
        return !"TEXTBOOK".equals(listing.getBookKind()) || roles.contains("COPYRIGHT");
    }

    private Set<String> rolesOf(long assessmentId, List<GoodsImageRow> images) {
        Set<String> fileIds = new HashSet<>();
        for (GoodsImageRow image : images) {
            fileIds.add(image.getFileId());
        }
        Set<String> roles = new HashSet<>();
        for (BookPhoto photo : bookMapper.listPhotos(assessmentId)) {
            if (fileIds.contains(photo.getFileId())) {
                roles.add(photo.getRole());
            }
        }
        return roles;
    }

    private static String defectNote(String source) {
        return BookGrade.SELLER_REPORTED.equals(source) ? "卖家自报" : "未检出瑕疵";
    }
}
