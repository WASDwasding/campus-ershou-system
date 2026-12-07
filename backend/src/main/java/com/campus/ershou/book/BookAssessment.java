package com.campus.ershou.book;

import java.time.LocalDateTime;

public class BookAssessment {
    private Long id;
    private Long sellerId;
    private String bookKind;
    private String title;
    private String status;
    private String grade;
    private Integer confidence;
    private boolean lowConfidence;
    private boolean gradeCapped;
    private String capReason;
    private boolean blankPage;
    private String modelVersion;
    private String hint;
    private Long inspectedBy;
    private LocalDateTime inspectedAt;
    private String inspectNote;
    private LocalDateTime createdAt;
    private LocalDateTime finishedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public String getBookKind() { return bookKind; }
    public void setBookKind(String bookKind) { this.bookKind = bookKind; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public Integer getConfidence() { return confidence; }
    public void setConfidence(Integer confidence) { this.confidence = confidence; }
    public boolean isLowConfidence() { return lowConfidence; }
    public void setLowConfidence(boolean lowConfidence) { this.lowConfidence = lowConfidence; }
    public boolean isGradeCapped() { return gradeCapped; }
    public void setGradeCapped(boolean gradeCapped) { this.gradeCapped = gradeCapped; }
    public String getCapReason() { return capReason; }
    public void setCapReason(String capReason) { this.capReason = capReason; }
    public boolean isBlankPage() { return blankPage; }
    public void setBlankPage(boolean blankPage) { this.blankPage = blankPage; }
    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
    public String getHint() { return hint; }
    public void setHint(String hint) { this.hint = hint; }
    public Long getInspectedBy() { return inspectedBy; }
    public void setInspectedBy(Long inspectedBy) { this.inspectedBy = inspectedBy; }
    public LocalDateTime getInspectedAt() { return inspectedAt; }
    public void setInspectedAt(LocalDateTime inspectedAt) { this.inspectedAt = inspectedAt; }
    public String getInspectNote() { return inspectNote; }
    public void setInspectNote(String inspectNote) { this.inspectNote = inspectNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
}
