package dev.yapi.infrastructure.persistence.entity;

public class AvatarPO {
    private Long id;
    private Long uid;
    private String basecode;
    private String type;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUid() { return uid; }
    public void setUid(Long uid) { this.uid = uid; }
    public String getBasecode() { return basecode; }
    public void setBasecode(String basecode) { this.basecode = basecode; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
