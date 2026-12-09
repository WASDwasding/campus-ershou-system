package com.campus.ershou.auth;

import java.time.LocalDateTime;

public class WhitelistRow {

    private Long id;
    private String studentNoHash;
    private String studentNoMasked;
    private String name;
    private String college;
    private String status;
    private Long importedBy;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getStudentNoHash() { return studentNoHash; }
    public void setStudentNoHash(String studentNoHash) { this.studentNoHash = studentNoHash; }
    public String getStudentNoMasked() { return studentNoMasked; }
    public void setStudentNoMasked(String studentNoMasked) { this.studentNoMasked = studentNoMasked; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getImportedBy() { return importedBy; }
    public void setImportedBy(Long importedBy) { this.importedBy = importedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
