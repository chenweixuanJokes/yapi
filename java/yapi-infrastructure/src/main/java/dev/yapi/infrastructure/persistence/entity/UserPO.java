package dev.yapi.infrastructure.persistence.entity;

/** 用户表 PO，对应 {@code users} 表。时间为 epoch seconds（与原 YApi schema 一致）。 */
public class UserPO {
    private Long id;
    private String username;
    private String password;
    private String email;
    private String passsalt;
    private Boolean study;
    private String role;
    private String type;
    private Long addTime;
    private Long upTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasssalt() { return passsalt; }
    public void setPasssalt(String passsalt) { this.passsalt = passsalt; }
    public Boolean getStudy() { return study; }
    public void setStudy(Boolean study) { this.study = study; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getAddTime() { return addTime; }
    public void setAddTime(Long addTime) { this.addTime = addTime; }
    public Long getUpTime() { return upTime; }
    public void setUpTime(Long upTime) { this.upTime = upTime; }
}
