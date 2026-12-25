/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.controller;

import cn.zhuatech.wms.common.ApiResponse;
import cn.zhuatech.wms.dto.WmsDto.*;
import cn.zhuatech.wms.model.*;
import cn.zhuatech.wms.repository.*;
import cn.zhuatech.wms.service.WmsService;
import cn.zhuatech.wms.service.TaskWorkflow;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@RestController
@RequestMapping("/api/wms")
public class WmsController {
    private final WmsService service;
    private final TaskWorkflow workflow;
    private final InventoryBalanceRepository inventory;
    private final InboundReceiptRepository inbounds;
    private final OutboundWaveRepository waves;
    private final WarehouseZoneRepository zones;
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    public WmsController(WmsService service, TaskWorkflow workflow, InventoryBalanceRepository inventory,
                         InboundReceiptRepository inbounds, OutboundWaveRepository waves, WarehouseZoneRepository zones) {
        this.service = service; this.workflow = workflow; this.inventory = inventory;
        this.inbounds = inbounds; this.waves = waves; this.zones = zones;
    }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/dashboard")
    public ApiResponse<DashboardView> dashboard(@RequestParam(required = false) String businessDate) {
        try {
            var date = businessDate == null ? null : java.time.LocalDate.parse(businessDate);
            return ApiResponse.ok(service.dashboard(date));
        } catch (java.time.DateTimeException invalidDate) {
            throw new cn.zhuatech.wms.common.BusinessException("业务日期无效，请使用 YYYY-MM-DD");
        }
    }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/tasks") public ApiResponse<List<WarehouseTask>> tasks() { return ApiResponse.ok(workflow.visibleTasks(false)); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/tasks/mine") public ApiResponse<List<WarehouseTask>> myTasks() { return ApiResponse.ok(workflow.visibleTasks(true)); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    @GetMapping("/tasks/workers")
    public ApiResponse<List<TaskWorkflow.Worker>> workers() {
        return ApiResponse.ok(workflow.availableWorkers());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @GetMapping("/tasks/{id}/history")
    public ApiResponse<List<TaskTransition>> history(@PathVariable Long id) {
        return ApiResponse.ok(workflow.history(id));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR','OPERATOR')")
    @PatchMapping("/tasks/{id}") public ApiResponse<WarehouseTask> updateTask(@PathVariable Long id,
        @Valid @RequestBody TaskUpdateRequest request) { return ApiResponse.ok("任务已更新", workflow.updateTask(id, request)); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @PostMapping("/tasks") @PreAuthorize("hasAnyRole('ADMIN','SUPERVISOR')")
    public ApiResponse<WarehouseTask> createTask(@Valid @RequestBody TaskCreateRequest request,
        @RequestHeader(value = "Idempotency-Key", required = false) String reference) {
        return ApiResponse.ok("任务已受理", workflow.createTask(request, reference));
    }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/inventory") public ApiResponse<List<InventoryBalance>> inventory() { return ApiResponse.ok(inventory.findAllByOrderByZoneCodeAscLocationCodeAsc()); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/inbounds") public ApiResponse<List<InboundReceipt>> inbounds() { return ApiResponse.ok(inbounds.findAllByOrderByAppointmentAtAsc()); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/waves") public ApiResponse<List<OutboundWave>> waves() { return ApiResponse.ok(waves.findAllByOrderByCutoffAtAsc()); }
    /**
     * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
     */
    @GetMapping("/zones") public ApiResponse<List<WarehouseZone>> zones() { return ApiResponse.ok(zones.findAllByOrderByZoneCodeAsc()); }
}
