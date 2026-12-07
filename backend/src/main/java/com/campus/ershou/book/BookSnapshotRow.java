package com.campus.ershou.book;

import java.time.LocalDateTime;

public class BookSnapshotRow {
    private Long orderId;
    private Long goodsId;
    private Long assessmentId;
    private String grade;
    private String gradeSource;
    private String bookKind;
    private String edition;
    private String isbn;
    private String photosJson;
    private String defectsJson;
    private LocalDateTime frozenAt;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public Long getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Long assessmentId) { this.assessmentId = assessmentId; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getGradeSource() { return gradeSource; }
    public void setGradeSource(String gradeSource) { this.gradeSource = gradeSource; }
    public String getBookKind() { return bookKind; }
    public void setBookKind(String bookKind) { this.bookKind = bookKind; }
    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getPhotosJson() { return photosJson; }
    public void setPhotosJson(String photosJson) { this.photosJson = photosJson; }
    public String getDefectsJson() { return defectsJson; }
    public void setDefectsJson(String defectsJson) { this.defectsJson = defectsJson; }
    public LocalDateTime getFrozenAt() { return frozenAt; }
    public void setFrozenAt(LocalDateTime frozenAt) { this.frozenAt = frozenAt; }
}
