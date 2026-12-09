package com.campus.ershou.book;

import com.campus.ershou.auth.WhitelistService;
import com.campus.ershou.book.dto.PublishBookRequest;
import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.api.FieldErrorItem;
import com.campus.ershou.common.campus.BuildingMapper;
import com.campus.ershou.common.campus.BuildingView;
import com.campus.ershou.common.util.ContactInfo;
import com.campus.ershou.common.util.ProhibitedText;
import com.campus.ershou.goods.GoodsImageRow;
import com.campus.ershou.goods.GoodsMapper;
import com.campus.ershou.goods.GoodsRow;
import com.campus.ershou.goods.GoodsService;
import com.campus.ershou.user.UserEntity;
import com.campus.ershou.user.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class BookPublishService {

    private final BookMapper bookMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsService goodsService;
    private final UserService userService;
    private final BuildingMapper buildingMapper;
    private final BookCatalog bookCatalog;
    private final WhitelistService whitelistService;

    public BookPublishService(
            BookMapper bookMapper,
            GoodsMapper goodsMapper,
            GoodsService goodsService,
            UserService userService,
            BuildingMapper buildingMapper,
            BookCatalog bookCatalog,
            WhitelistService whitelistService
    ) {
        this.bookMapper = bookMapper;
        this.goodsMapper = goodsMapper;
        this.goodsService = goodsService;
        this.userService = userService;
        this.buildingMapper = buildingMapper;
        this.bookCatalog = bookCatalog;
        this.whitelistService = whitelistService;
    }

    public Map<String, Object> priceRange(long userId, String title, String grade) {
        userService.requireUser(userId);
        if (title == null || count(title) < 2 || count(title) > 30) {
            throw ApiException.validation(List.of(new FieldErrorItem("title", "书名长度为 2–30")));
        }
        if (!BookGrade.GRADES.contains(grade)) {
            throw ApiException.validation(List.of(new FieldErrorItem("grade", "成色不合法")));
        }
        List<Integer> samples = bookMapper.samplePrices(title, grade);
        int[] band = BookGrade.band(grade);
        int floor = band[0];
        int ceiling = band[1];
        if (samples.size() >= 3) {
            floor = samples.stream().mapToInt(Integer::intValue).min().orElse(floor);
            ceiling = samples.stream().mapToInt(Integer::intValue).max().orElse(ceiling);
        }
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("title", title);
        data.put("grade", grade);
        data.put("available", true);
        data.put("priceFloor", floor);
        data.put("priceCeiling", ceiling);
        data.put("sampleCount", samples.size());
        data.put("disclaimer", "仅供参考，不改标价");
        return data;
    }

    @Transactional
    public Map<String, Object> publish(long sellerId, PublishBookRequest request) {
        UserEntity seller = userService.requireUser(sellerId);
        if (!"VERIFIED".equals(seller.getVerifyStatus())) {
            throw ApiException.of(ErrorCode.NOT_VERIFIED);
        }
        if (seller.isPublishBanned()) {
            throw ApiException.of(ErrorCode.PUBLISH_BANNED);
        }
        whitelistService.requireTrading(sellerId);
        BookAssessment assessment = bookMapper.findAssessment(request.assessmentId());
        if (assessment == null || assessment.getSellerId() == null || assessment.getSellerId() != sellerId) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        if (!"DONE".equals(assessment.getStatus())) {
            String message = "NEED_RETAKE".equals(assessment.getStatus())
                    ? "照片需要补拍，这次评估不能发布"
                    : "成色评估尚未完成";
            throw ApiException.of(ErrorCode.BOOK_ASSESSMENT_PENDING, message);
        }
        if (bookMapper.findListingByAssessment(assessment.getId()) != null) {
            throw ApiException.of(ErrorCode.BOOK_ASSESSMENT_USED);
        }
        if (!assessment.getBookKind().equals(request.bookKind())) {
            throw ApiException.validation(List.of(new FieldErrorItem("bookKind", "书类要和评估时一致")));
        }
        if (!BookGrade.GRADES.contains(request.grade())) {
            throw ApiException.validation(List.of(new FieldErrorItem("grade", "成色不合法")));
        }
        List<String> aliases = aliases(request.aliases());
        if (ContactInfo.contains(request.title())
                || ContactInfo.contains(request.description())
                || ContactInfo.contains(request.edition())
                || ContactInfo.contains(request.tradeNote())
                || aliases.stream().anyMatch(ContactInfo::contains)) {
            throw ApiException.of(ErrorCode.CONTACT_INFO_NOT_ALLOWED);
        }
        rejectProhibited(request.title(), "title");
        rejectProhibited(request.description(), "description");
        rejectProhibited(request.edition(), "edition");
        rejectProhibited(request.tradeNote(), "tradeNote");
        for (String alias : aliases) {
            rejectProhibited(alias, "aliases");
        }
        if (count(request.description()) < 1) {
            throw ApiException.validation(List.of(new FieldErrorItem("description", "描述长度为 1–500")));
        }
        String isbn = isbn(request.isbn());
        BuildingView meetup = buildingMapper.findEnabledById(request.meetupBuildingId());
        if (meetup == null || !Boolean.TRUE.equals(meetup.getMeetupPoint())) {
            throw ApiException.validation(List.of(new FieldErrorItem("meetupBuildingId", "面交楼栋不可用")));
        }
        Long categoryId = bookMapper.findBooksCategoryId();
        if (categoryId == null) {
            throw ApiException.validation(List.of(new FieldErrorItem("bookKind", "教材书籍分类不可用")));
        }
        List<BookPhoto> photos = bookMapper.listPhotos(assessment.getId());
        long contentPhotos = photos.stream().filter(photo -> BookGrade.CONTENT_ROLES.contains(photo.getRole())).count();
        if (("A".equals(request.grade()) || "B".equals(request.grade())) && contentPhotos < 3) {
            throw ApiException.validation(List.of(new FieldErrorItem("grade", "少于三张内容照片不能标 A 或 B")));
        }
        String source = !assessment.isLowConfidence()
                && request.grade().equals(assessment.getGrade())
                ? BookGrade.MODEL_CONFIRMED
                : BookGrade.SELLER_REPORTED;
        GoodsRow goods = new GoodsRow();
        goods.setSellerId(sellerId);
        goods.setTitle(request.title());
        goods.setDescription(request.description());
        goods.setCategoryId(categoryId);
        goods.setConditionCode(BookGrade.conditionCode(request.grade()));
        goods.setPrice(request.price());
        goods.setOriginalPrice(request.originalPrice());
        goods.setMeetupBuildingId(request.meetupBuildingId());
        goods.setTradeNote(request.tradeNote());
        goods.setStatus("ON_SALE");
        goods.setStock(1);
        goods.setVersion(0);
        goodsMapper.insert(goods);
        int sort = 0;
        for (BookPhoto photo : photos) {
            GoodsImageRow image = new GoodsImageRow();
            image.setGoodsId(goods.getId());
            image.setFileId(photo.getFileId());
            image.setSort(sort++);
            goodsMapper.insertImage(image);
        }
        for (int i = 0; i < aliases.size(); i++) {
            goodsMapper.insertAlias(goods.getId(), i, aliases.get(i));
        }
        BookListing listing = new BookListing();
        listing.setGoodsId(goods.getId());
        listing.setAssessmentId(assessment.getId());
        listing.setBookKind(request.bookKind());
        listing.setEdition(request.edition());
        listing.setIsbn(isbn);
        listing.setGrade(request.grade());
        listing.setGradeSource(source);
        listing.setDisclaimer(BookGrade.disclaimer(source));
        try {
            bookMapper.insertListing(listing);
        } catch (DuplicateKeyException ex) {
            throw ApiException.of(ErrorCode.BOOK_ASSESSMENT_USED);
        }
        return goodsService.detail(sellerId, goods.getId());
    }

    @Transactional
    public Map<String, Object> removeImage(long sellerId, long goodsId, String fileId) {
        userService.requireUser(sellerId);
        GoodsRow goods = goodsMapper.findById(goodsId);
        if (goods == null || "DELETED".equals(goods.getStatus())) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        if (goods.getSellerId() == null || goods.getSellerId() != sellerId) {
            throw ApiException.of(ErrorCode.FORBIDDEN);
        }
        if (!bookCatalog.hasListing(goodsId)) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        if (!"ON_SALE".equals(goods.getStatus()) && !"OFF_SHELF".equals(goods.getStatus())) {
            throw ApiException.of(ErrorCode.GOODS_NOT_EDITABLE, "交易进行中或已成交的图片不能删除");
        }
        if (bookMapper.countSnapshots(goodsId) > 0) {
            throw ApiException.of(ErrorCode.GOODS_NOT_EDITABLE, "成交快照中的图片不能删除");
        }
        if (goodsMapper.deleteImage(goodsId, fileId) != 1) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        if (goodsMapper.listImages(List.of(goodsId)).isEmpty()) {
            throw ApiException.validation(List.of(new FieldErrorItem("fileId", "至少保留一张照片")));
        }
        if ("ON_SALE".equals(goods.getStatus()) && bookCatalog.missingRequired(goodsId)) {
            goodsMapper.offShelfOne(goodsId, sellerId);
        }
        return goodsService.detail(sellerId, goodsId);
    }

    private static void rejectProhibited(String text, String field) {
        if (ProhibitedText.contains(text)) {
            throw ApiException.of(ErrorCode.PROHIBITED_CONTENT, Map.of(
                    "fieldErrors", List.of(new FieldErrorItem(field, "内容包含禁售信息"))));
        }
    }

    private static String isbn(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replace("-", "").replace(" ", "");
        if (!digits.matches("\\d{10}|\\d{13}")) {
            throw ApiException.validation(List.of(new FieldErrorItem("isbn", "ISBN 应为 10 位或 13 位数字")));
        }
        return digits;
    }

    private static List<String> aliases(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        if (raw.size() > 5) {
            throw ApiException.validation(List.of(new FieldErrorItem("aliases", "同义叫法最多 5 条")));
        }
        List<String> aliases = new ArrayList<>();
        for (String item : raw) {
            String text = item == null ? "" : item.trim();
            int length = count(text);
            if (length < 1 || length > 20) {
                throw ApiException.validation(List.of(new FieldErrorItem("aliases", "每条同义叫法 1–20 字")));
            }
            aliases.add(text);
        }
        return aliases;
    }

    private static int count(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }
}
