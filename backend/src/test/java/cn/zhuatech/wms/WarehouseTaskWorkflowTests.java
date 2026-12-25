/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import cn.zhuatech.wms.dto.WmsDto.*;
import cn.zhuatech.wms.service.TaskWorkflow;
import cn.zhuatech.wms.model.WarehouseTask;
import cn.zhuatech.wms.common.BusinessException;
import cn.zhuatech.wms.common.TaskWorkflowConflict;
import cn.zhuatech.wms.repository.*;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WarehouseTaskWorkflowTests {
    @Autowired MockMvc mvc;
    @Autowired WarehouseTaskRepository tasks;
    @Autowired TaskTransitionRepository history;
    @Autowired UserRepository users;
    private final JsonMapper json = new JsonMapper();

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private String login(String username) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username",username,"password","Demo@2026"))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(response,"$.data.token");
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private org.springframework.test.web.servlet.ResultActions patchTask(
            long id, String auth, String target, int quantity, long revision, String note) throws Exception {
        var input = Map.of("status",target,"completedQty",quantity,"expectedRevision",revision,"remark",note);
        return mvc.perform(patch("/api/wms/tasks/"+id).header("Authorization",auth)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input)));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void ownProgressCannotOverwriteOtherWork() throws Exception {
        var token = login("operator");
        var task = tasks.findById(2L).orElseThrow();
        long rev = task.getRevision();
        patchTask(2,token,"IN_PROGRESS",0,rev,"开始").andExpect(status().isOk())
            .andExpect(jsonPath("$.data.revision").value(rev+1));
        patchTask(2,token,"IN_PROGRESS",3,rev+1,"首批").andExpect(status().isOk());
        mvc.perform(get("/api/wms/tasks/2/history").header("Authorization",token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].oldQty").value(0))
            .andExpect(jsonPath("$.data[0].newQty").value(3))
            .andExpect(jsonPath("$.data[0].actorName").value("operator"))
            .andExpect(jsonPath("$.data[1].oldStatus").value("WAITING"));
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void viewerCannotUpdate() throws Exception {
        patchTask(2,login("viewer"),"IN_PROGRESS",0,0,"").andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void noForeignAssignmentReadOrWrite() throws Exception {
        var token = login("operator");
        mvc.perform(get("/api/wms/tasks/4/history").header("Authorization",token))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/wms/tasks").header("Authorization",token))
            .andExpect(jsonPath("$.data[?(@.id==4)]").isEmpty());
        patchTask(4,token,"IN_PROGRESS",51,0,"恢复")
            .andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void staleSnapshotIsRejectedBeforeWrite() throws Exception {
        var task = tasks.findById(2L).orElseThrow();
        long revision = task.getRevision();
        String token = login("operator");
        patchTask(2,token,"IN_PROGRESS",0,revision,"领取").andExpect(status().isOk());
        patchTask(2,token,"IN_PROGRESS",6,revision,"旧页面").andExpect(status().isConflict());
        assertEquals(0,task.getCompletedQty());
        assertEquals(1,history.findTop100ByTaskIdOrderByTaskRevisionDesc(2L).size());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void validIncidentResumeAndFinish() throws Exception {
        String token = login("operator");
        var task = tasks.findById(3L).orElseThrow();
        long rev = task.getRevision();
        patchTask(3,token,"IN_PROGRESS",0,rev,"领取").andExpect(status().isOk());
        patchTask(3,token,"EXCEPTION",1,rev+1,"货位异常").andExpect(status().isOk());
        patchTask(3,token,"IN_PROGRESS",1,rev+2,"复核后恢复").andExpect(status().isOk());
        patchTask(3,token,"COMPLETED",task.getPlannedQty(),rev+3,"盘点完成")
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.completedAt").exists());
        assertEquals(4,history.findTop100ByTaskIdOrderByTaskRevisionDesc(3L).size());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void operatorCannotReassign() throws Exception {
        mvc.perform(patch("/api/wms/tasks/2").header("Authorization",login("operator"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"WAITING\",\"assignee\":\"Nobody\",\"remark\":\"变更\",\"expectedRevision\":0}"))
            .andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void malformedOrMissingVersionDenied() throws Exception {
        mvc.perform(patch("/api/wms/tasks/1").header("Authorization",login("operator"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\",\"completedQty\":48}"))
            .andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void rejectSilentClampingAndSkip() throws Exception {
        patchTask(2,login("operator"),"COMPLETED",36,0,"").andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void rejectUnderfill() throws Exception {
        var t = tasks.findById(1L).orElseThrow();
        patchTask(1,login("operator"),"COMPLETED",t.getCompletedQty(),t.getRevision(),"")
            .andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void rejectRollback() throws Exception {
        var t = tasks.findById(1L).orElseThrow();
        patchTask(1,login("operator"),"IN_PROGRESS",t.getCompletedQty()-1,t.getRevision(),"倒退")
            .andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void rejectOverfill() throws Exception {
        var t = tasks.findById(1L).orElseThrow();
        patchTask(1,login("operator"),"COMPLETED",t.getPlannedQty()+1,t.getRevision(),"")
            .andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void exceptionMustProvideReason() throws Exception {
        patchTask(3,login("operator"),"EXCEPTION",0,0,"  ").andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void retriesReturnSameWarehouseTaskOnlyForTheOriginalRequest() throws Exception {
        var manager = login("supervisor");
        String name = users.findByUsername("operator").orElseThrow().getFullName();
        String route = "/api/wms/tasks";
        String key = "000000000000000000000000000090ab";
        var command = new java.util.HashMap<String,Object>(Map.of("type","PICKING","zoneCode","A-02",
            "skuCode","TEST-REF-02","productName","测试耗材","plannedQty",7,"assignee",name));
        long prior = tasks.count();
        String first = mvc.perform(post(route).header("Authorization",manager).header("Idempotency-Key",key)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(command)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(first,"$.data.id");
        mvc.perform(post(route).header("Authorization",manager).header("Idempotency-Key",key)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(command)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id.intValue()));
        assertEquals(prior+1,tasks.count());
        assertEquals(1,history.findTop100ByTaskIdOrderByTaskRevisionDesc(id.longValue()).size());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void sameReferenceWithDifferentQuantityCannotCreateTask() throws Exception {
        var manager = login("supervisor");
        String name = users.findByUsername("operator").orElseThrow().getFullName();
        String key = "000000000000000000000000000090ac";
        var command = new java.util.HashMap<String,Object>(Map.of("type","PICKING","zoneCode","A-02",
            "skuCode","TEST-REF-03","productName","测试耗材","plannedQty",7,"assignee",name));
        mvc.perform(post("/api/wms/tasks").header("Authorization",manager).header("Idempotency-Key",key)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(command)))
            .andExpect(status().isOk());
        command.put("plannedQty",8);
        mvc.perform(post("/api/wms/tasks").header("Authorization",manager).header("Idempotency-Key",key)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(command)))
            .andExpect(status().isConflict());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void supervisorCanTransferWithoutUnintentionallyClearingProgress() throws Exception {
        var task = tasks.findById(4L).orElseThrow();
        int previousQty = task.getCompletedQty();
        assertTrue(previousQty>0);
        var owner = users.findByUsername("operator").orElseThrow().getFullName();
        var values = Map.of("status",task.getStatus(),"assignee",owner,"remark","接班处理",
            "expectedRevision",task.getRevision(),"completedQty",task.getCompletedQty());
        mvc.perform(patch("/api/wms/tasks/4").header("Authorization",login("supervisor"))
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(values)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.assignee").value(owner))
            .andExpect(jsonPath("$.data.completedQty").value(previousQty));
        mvc.perform(get("/api/wms/tasks/mine").header("Authorization",login("operator")))
            .andExpect(jsonPath("$.data[?(@.id==4)]").isNotEmpty());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void tasksDeniedToSupervisorOfAnotherWarehouse() throws Exception {
        var origin = users.findByUsername("supervisor").orElseThrow();
        users.saveAndFlush(new cn.zhuatech.wms.model.UserAccount(
            "lead_02",origin.getPassword(),"测试主管",origin.getRole(),"测试二号库"));
        var token = login("lead_02");
        mvc.perform(get("/api/wms/tasks").header("Authorization",token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/wms/tasks/1/history").header("Authorization",token))
            .andExpect(status().isForbidden());
        patchTask(1,token,"IN_PROGRESS",33,0,"测试").andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void duplicateProgressDoesNotWriteAnotherHistoryEntry() throws Exception {
        String token = login("operator");
        var current = tasks.findById(2L).orElseThrow();
        mvc.perform(patch("/api/wms/tasks/2").header("Authorization",token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"IN_PROGRESS\",\"expectedRevision\":0,\"completedQty\":0,\"remark\":\"开始\"}"))
            .andExpect(status().isOk());
        assertEquals(1,current.getRevision());
        assertEquals(1,history.findTop100ByTaskIdOrderByTaskRevisionDesc(2L).size());
        patchTask(2,token,"IN_PROGRESS",0,current.getRevision(),"开始")
            .andExpect(status().isBadRequest());
        assertEquals(1,history.findTop100ByTaskIdOrderByTaskRevisionDesc(2L).size());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void multipleActiveAccountsWithSameDisplayNameCannotTakeOnePersonsTasks() throws Exception {
        var origin = users.findByUsername("operator").orElseThrow();
        users.saveAndFlush(new cn.zhuatech.wms.model.UserAccount(
            "op_duplicate",origin.getPassword(),origin.getFullName(),origin.getRole(),origin.getWarehouse()));
        var auth=login("op_duplicate");
        mvc.perform(get("/api/wms/tasks/mine").header("Authorization",auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        patchTask(2,auth,"IN_PROGRESS",0,0,"开始").andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void invalidReferenceCannotInsertTask() throws Exception {
        var supervisor=login("supervisor");
        var manager=users.findByUsername("operator").orElseThrow();
        long count=tasks.count();
        mvc.perform(post("/api/wms/tasks").header("Authorization",supervisor)
            .header("Idempotency-Key","invalid").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("type","PICKING","zoneCode","A-01",
                "skuCode","SHOULD-NOT-SAVE","productName","测试","plannedQty",2,"assignee",manager.getFullName()))))
            .andExpect(status().isBadRequest());
        assertEquals(count,tasks.count());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void dashboardExcludesEmptyHistoryInsteadOfInventingResults() throws Exception {
        String auth = login("supervisor");
        mvc.perform(get("/api/wms/dashboard").param("businessDate","2001-01-01").header("Authorization",auth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.stats.todayInbound").value(0))
            .andExpect(jsonPath("$.data.stats.todayOutbound").value(0))
            .andExpect(jsonPath("$.data.stats.onTimeRate").doesNotExist())
            .andExpect(jsonPath("$.data.stats.inventoryAccuracy").doesNotExist())
            .andExpect(jsonPath("$.data.stats.pendingTasks").value(2))
            .andExpect(jsonPath("$.data.throughput.length()").value(24))
            .andExpect(jsonPath("$.data.throughput[23].hour").value("23:00"));
        mvc.perform(get("/api/wms/dashboard").param("businessDate","2026-02-30").header("Authorization",auth))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/wms/dashboard").param("businessDate","2199-01-02").header("Authorization",auth))
            .andExpect(status().isBadRequest());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void dashboardCannotCrossWarehouseBoundaries() throws Exception {
        var lead = users.findByUsername("supervisor").orElseThrow();
        users.saveAndFlush(new cn.zhuatech.wms.model.UserAccount(
            "qa_lead05", lead.getPassword(), "测试组长", lead.getRole(), "空仓五号"));
        mvc.perform(get("/api/wms/dashboard").header("Authorization",login("qa_lead05")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.stats.pendingTasks").value(0))
            .andExpect(jsonPath("$.data.stats.exceptionTasks").value(0))
            .andExpect(jsonPath("$.data.stats.occupancyRate").doesNotExist())
            .andExpect(jsonPath("$.data.stock").isEmpty())
            .andExpect(jsonPath("$.data.roster").isEmpty())
            .andExpect(jsonPath("$.data.warnings").isEmpty());
        mvc.perform(get("/api/wms/dashboard").header("Authorization",login("operator")))
            .andExpect(status().isForbidden());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentSubmissionsOnlyIncrementOnce() throws Exception {
        String auth = login("supervisor");
        String who = users.findByUsername("operator").orElseThrow().getFullName();
        var data = Map.of("type","PICKING","zoneCode","ZONE-TEST","skuCode","TEST-RACE",
            "productName","专用测试单","plannedQty",40,"assignee",who);
        var result = mvc.perform(post("/api/wms/tasks").header("Authorization", auth)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number key = JsonPath.read(result,"$.data.id");
        long id = key.longValue();
        try {
            var first = login("operator");
            var second = login("operator");
            patchTask(id, first,"IN_PROGRESS",0,0,"领取").andExpect(status().isOk());
            var start = new java.util.concurrent.CyclicBarrier(2);
            var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                var a=pool.submit(() -> {
                    start.await(5,java.util.concurrent.TimeUnit.SECONDS);
                    return patchTask(id,first,"IN_PROGRESS",11,1,"第一次").andReturn().getResponse().getStatus();
                });
                var b=pool.submit(() -> {
                    start.await(5,java.util.concurrent.TimeUnit.SECONDS);
                    return patchTask(id,second,"IN_PROGRESS",13,1,"第二次").andReturn().getResponse().getStatus();
                });
                var resultCodes = List.of(a.get(20,java.util.concurrent.TimeUnit.SECONDS),
                    b.get(20,java.util.concurrent.TimeUnit.SECONDS));
                assertEquals(List.of(200,409),resultCodes.stream().sorted().toList());
                var job=tasks.findById(id).orElseThrow();
                assertEquals(2L,job.getRevision());
                assertEquals(resultCodes.getFirst()==200?11:13,job.getCompletedQty());
                var entries=history.findTop100ByTaskIdOrderByTaskRevisionDesc(id);
                assertEquals(3,entries.size());
                assertEquals(job.getCompletedQty().intValue(),entries.getFirst().getNewQty());
            } finally {
                pool.shutdownNow();
                pool.awaitTermination(10,java.util.concurrent.TimeUnit.SECONDS);
            }
        } finally {
            history.deleteAll(history.findTop100ByTaskIdOrderByTaskRevisionDesc(id));
            tasks.deleteById(id);
        }
    }
}
