package com.campus.ershou.book;

public class BookListing {
    private Long goodsId;
    private Long assessmentId;
    private String bookKind;
    private String edition;
    private String isbn;
    private String grade;
    private String gradeSource;
    private String disclaimer;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public Long getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Long assessmentId) { this.assessmentId = assessmentId; }
    public String getBookKind() { return bookKind; }
    public void setBookKind(String bookKind) { this.bookKind = bookKind; }
    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getGradeSource() { return gradeSource; }
    public void setGradeSource(String gradeSource) { this.gradeSource = gradeSource; }
    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }
}
