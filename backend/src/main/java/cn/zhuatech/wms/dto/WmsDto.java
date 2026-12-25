/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.dto;

import jakarta.validation.constraints.*;
import java.util.List;

/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
public final class WmsDto {
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    private WmsDto() {}

    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record DashboardStats(long todayInbound, long todayOutbound, long pendingTasks, long exceptionTasks,
                                 Long inventoryUnits, Integer occupancyRate, Double inventoryAccuracy,
                                 Double onTimeRate, long activeOperators) {}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record ThroughputPoint(String hour, long inbound, long outbound) {}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record WarningView(String level, String title, String detail, String owner) {}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record DashboardView(DashboardStats stats, List<ThroughputPoint> throughput,
                                List<WarningView> warnings, java.time.LocalDate businessDate,
                                java.time.LocalDateTime generatedAt, String warehouse,
                                List<StockUnit> stock, List<OperatorLoad> roster,
                                long locations, long occupied) {}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record StockUnit(String unit, long available, long allocated, long expiredRows) {}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record OperatorLoad(String warehouse, String name, long waiting, long working,
                               long exceptions, long overdue, long dueSoon, long closed,
                               long punctual) {}

    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record TaskUpdateRequest(@NotBlank(message = "请选择任务状态") String status,
                                    @Min(value = 0, message = "完成数量不能小于 0") Integer completedQty,
                                    @Size(max = 40) String assignee, @Size(max = 200) String remark,
                                    @NotNull(message = "请刷新任务并提交版本号") @PositiveOrZero Long expectedRevision) {}
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public record TaskCreateRequest(@NotBlank(message = "请输入任务类型") String type,
                                    @NotBlank(message = "请输入库区") @Size(max = 20) String zoneCode,
                                    @Size(max = 30) String sourceLocation, @Size(max = 30) String targetLocation,
                                    @NotBlank(message = "请输入 SKU") @Size(max = 40) String skuCode,
                                    @NotBlank(message = "请输入商品名称") @Size(max = 120) String productName,
                                    @Size(max = 40) String batchNo,
                                    @NotNull(message = "请输入计划数量") @Min(value = 1, message = "计划数量至少为 1") Integer plannedQty,
                                    @NotBlank @Size(max = 40) String assignee) {}
}
