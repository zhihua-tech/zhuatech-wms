/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.model;

import jakarta.persistence.*;
import java.util.Objects;
import java.time.LocalDateTime;

/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@Entity
@Table(name = "wms_task", indexes = {
    @Index(name = "idx_wms_task_status", columnList = "status"),
    @Index(name = "idx_wms_task_assignee", columnList = "assignee")
})
public class WarehouseTask extends BaseEntity {
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public enum Type { RECEIVING, PUTAWAY, PICKING, REPLENISHMENT, COUNTING, PACKING }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public enum Status { WAITING, IN_PROGRESS, EXCEPTION, COMPLETED }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public enum Priority { NORMAL, HIGH, URGENT }

    @Column(nullable = false, unique = true, length = 32) private String taskNo;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24) private Type type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Status status;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private Priority priority;
    @Column(nullable = false, length = 60) private String warehouseName;
    @Column(nullable = false, length = 20) private String zoneCode;
    @Column(length = 30) private String sourceLocation;
    @Column(length = 30) private String targetLocation;
    @Column(nullable = false, length = 40) private String skuCode;
    @Column(nullable = false, length = 120) private String productName;
    @Column(length = 40) private String batchNo;
    @Column(nullable = false) private Integer plannedQty;
    @Column(nullable = false) private Integer completedQty;
    @Column(length = 40) private String assignee;
    @Column(nullable = false) private LocalDateTime dueAt;
    @Version private long revision;

    @Column(name = "request_key", length = 32, unique = true, updatable = false)
    private String requestKey;
    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;
    @Column(name = "first_owner", length = 40, updatable = false)
    private String firstOwner;

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public void identifyCreation(String key, String actor) {
        if (getId() != null || createdBy != null) throw new IllegalStateException("不得重复标记来源");
        requestKey = key;
        createdBy = actor;
        firstOwner = assignee;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public boolean sameCreation(String actor, Type requestedType, String site,
          String zone, String fromLocation, String toLocation, String sku, String name,
          String lot, int plan, String owner) {
        return Objects.equals(createdBy, actor) && type == requestedType
            && Objects.equals(warehouseName, site) && Objects.equals(zoneCode, zone)
            && Objects.equals(sourceLocation, fromLocation) && Objects.equals(targetLocation, toLocation)
            && Objects.equals(skuCode, sku) && Objects.equals(productName, name)
            && Objects.equals(batchNo, lot) && plannedQty == plan && Objects.equals(firstOwner, owner);
    }
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    @Column(length = 200) private String remark;

    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    protected WarehouseTask() {}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public WarehouseTask(String taskNo, Type type, Status status, Priority priority, String warehouseName,
                         String zoneCode, String sourceLocation, String targetLocation, String skuCode,
                         String productName, String batchNo, Integer plannedQty, Integer completedQty,
                         String assignee, LocalDateTime dueAt) {
        this.taskNo = taskNo; this.type = type; this.status = status; this.priority = priority;
        this.warehouseName = warehouseName; this.zoneCode = zoneCode; this.sourceLocation = sourceLocation;
        this.targetLocation = targetLocation; this.skuCode = skuCode; this.productName = productName;
        this.batchNo = batchNo; this.plannedQty = plannedQty; this.completedQty = completedQty;
        this.assignee = assignee; this.dueAt = dueAt;
        if (status == Status.IN_PROGRESS) this.startedAt = LocalDateTime.now().minusMinutes(18);
        if (status == Status.COMPLETED) this.completedAt = LocalDateTime.now().minusMinutes(9);
    }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public void update(Status next, int quantity, String owner, String note) {
        if (next == Status.IN_PROGRESS && startedAt == null) startedAt = LocalDateTime.now();
        if (next == Status.COMPLETED) completedAt = LocalDateTime.now();
        status = next;
        completedQty = quantity;
        assignee = owner;
        remark = note;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public long getRevision() { return revision; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getTaskNo() { return taskNo; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Type getType() { return type; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Status getStatus() { return status; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Priority getPriority() { return priority; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getWarehouseName() { return warehouseName; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getZoneCode() { return zoneCode; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getSourceLocation() { return sourceLocation; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getTargetLocation() { return targetLocation; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getSkuCode() { return skuCode; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getProductName() { return productName; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getBatchNo() { return batchNo; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Integer getPlannedQty() { return plannedQty; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public Integer getCompletedQty() { return completedQty; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getAssignee() { return assignee; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public LocalDateTime getDueAt() { return dueAt; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public LocalDateTime getStartedAt() { return startedAt; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public LocalDateTime getCompletedAt() { return completedAt; }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public String getRemark() { return remark; }
}
