/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Entity
@Table(name = "wms_task_transition", uniqueConstraints =
    @UniqueConstraint(name = "uk_task_transition", columnNames = {"task_id", "task_revision"}))
@Access(AccessType.FIELD)
public class TaskTransition {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "task_id", nullable = false) private Long taskId;
    @Column(name = "task_revision", nullable = false) private long taskRevision;
    @Column(nullable = false, length = 64) private String actorName;
    @Column(length = 20) private String oldStatus;
    @Column(nullable = false, length = 20) private String newStatus;
    @Column(nullable = false) private int oldQty;
    @Column(nullable = false) private int newQty;
    @Column(length = 40) private String oldOwner;
    @Column(length = 40) private String newOwner;
    @Column(length = 200) private String note;
    @Column(nullable = false) private LocalDateTime occurredAt;

    protected TaskTransition() {}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public TaskTransition(WarehouseTask task, String username, WarehouseTask.Status priorStatus,
                          int previousQuantity, String previousOwner, String note) {
        taskId = task.getId();
        taskRevision = task.getRevision();
        actorName = username;
        oldStatus = priorStatus == null ? null : priorStatus.name();
        newStatus = task.getStatus().name();
        oldQty = previousQuantity;
        newQty = task.getCompletedQty();
        oldOwner = previousOwner;
        newOwner = task.getAssignee();
        this.note = note;
        occurredAt = LocalDateTime.now();
    }

    public Long getTaskId() { return taskId; }
    public long getTaskRevision() { return taskRevision; }
    public String getActorName() { return actorName; }
    public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    public int getOldQty() { return oldQty; }
    public int getNewQty() { return newQty; }
    public String getOldOwner() { return oldOwner; }
    public String getNewOwner() { return newOwner; }
    public String getNote() { return note; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
}
