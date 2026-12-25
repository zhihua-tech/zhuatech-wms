/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.service;

import cn.zhuatech.wms.common.BusinessException;
import cn.zhuatech.wms.common.TaskWorkflowConflict;
import cn.zhuatech.wms.dto.WmsDto.TaskCreateRequest;
import cn.zhuatech.wms.dto.WmsDto.TaskUpdateRequest;
import cn.zhuatech.wms.model.*;
import cn.zhuatech.wms.repository.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Service
@Transactional(readOnly = true)
public class TaskWorkflow {
    private final CurrentUserService current;
    private final UserRepository accounts;
    private final WarehouseTaskRepository tasks;
    private final TaskTransitionRepository changes;

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public TaskWorkflow(CurrentUserService current, UserRepository accounts,
                        WarehouseTaskRepository tasks, TaskTransitionRepository changes) {
        this.current = current;
        this.accounts = accounts;
        this.tasks = tasks;
        this.changes = changes;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private UserAccount actor() {
        UserAccount account = current.get();
        if (!account.isEnabled()) throw new AccessDeniedException("账号已停用");
        return account;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private boolean manages(UserAccount user) {
        return user.getRole() == UserAccount.Role.ADMIN
            || user.getRole() == UserAccount.Role.SUPERVISOR;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private boolean scope(UserAccount user, String site) {
        return user.getRole() == UserAccount.Role.ADMIN
            || (user.getRole() == UserAccount.Role.VIEWER && "全部仓库".equals(user.getWarehouse()))
            || Objects.equals(user.getWarehouse(), site);
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private boolean singleOwner(UserAccount user) {
        var matches = accounts.findByFullNameAndWarehouseAndEnabledTrue(
            user.getFullName(), user.getWarehouse());
        return matches.size() == 1 && matches.getFirst().getId().equals(user.getId());
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public List<WarehouseTask> visibleTasks(boolean personal) {
        UserAccount user = actor();
        boolean ownOnly = personal || user.getRole() == UserAccount.Role.OPERATOR;
        if (ownOnly && !singleOwner(user)) return List.of();
        var list = ownOnly ? tasks.findByAssigneeOrderByDueAtAsc(user.getFullName())
            : tasks.findAllByOrderByDueAtAsc();
        return list.stream()
            .filter(t -> scope(user,t.getWarehouseName()))
            .filter(t -> !ownOnly || user.getFullName().equals(t.getAssignee())).toList();
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private WarehouseTask lookup(Long id, UserAccount user) {
        WarehouseTask task = tasks.findById(id).orElseThrow(() -> new BusinessException("任务不可用"));
        if (!scope(user, task.getWarehouseName()) ||
            (user.getRole() == UserAccount.Role.OPERATOR &&
                (!user.getFullName().equals(task.getAssignee()) || !singleOwner(user)))) {
            throw new AccessDeniedException("非本人或非当前仓库任务");
        }
        return task;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public List<TaskTransition> history(Long id) {
        lookup(id, actor());
        return changes.findTop100ByTaskIdOrderByTaskRevisionDesc(id);
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private String validateOwner(String name, String warehouse) {
        if (name == null || name.isBlank()) throw new BusinessException("请指定仓内执行人");
        var users = accounts.findByFullNameAndWarehouseAndEnabledTrue(name.strip(),warehouse);
        if (users.size()!=1 || users.getFirst().getRole()!=UserAccount.Role.OPERATOR
            || !warehouse.equals(users.getFirst().getWarehouse())
            || !name.strip().equals(users.getFirst().getFullName())) {
            throw new BusinessException("请指定本仓唯一且在职的操作员姓名");
        }
        return users.getFirst().getFullName();
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Transactional
    public WarehouseTask updateTask(Long id, TaskUpdateRequest request) {
        UserAccount user = actor();
        if (!manages(user) && user.getRole()!=UserAccount.Role.OPERATOR) {
            throw new AccessDeniedException("无任务处理权限");
        }
        WarehouseTask task = lookup(id, user);
        if (!Objects.equals(request.expectedRevision(), task.getRevision())) throw new TaskWorkflowConflict();
        var previous = task.getStatus();
        int prior = task.getCompletedQty();
        String original = task.getAssignee();
        String nextOwner = original;
        if (request.assignee()!=null && !request.assignee().strip().equals(original)) {
            if (!manages(user)) throw new AccessDeniedException("仅主管可以改派");
            nextOwner = validateOwner(request.assignee(),task.getWarehouseName());
        }
        WarehouseTask.Status next;
        try {
            next = WarehouseTask.Status.valueOf(request.status());
        } catch (IllegalArgumentException invalid) {
            throw new BusinessException("无效的任务状态");
        }
        int amount = request.completedQty() == null ? prior : request.completedQty();
        String note = request.remark() == null ? "" : request.remark().strip();
        boolean transfer = !Objects.equals(nextOwner, original);
        boolean reasonRequired = transfer || next == WarehouseTask.Status.EXCEPTION
            || previous == WarehouseTask.Status.EXCEPTION;
        if (previous == WarehouseTask.Status.COMPLETED) throw new BusinessException("已结任务不能修改");
        if (reasonRequired && note.isBlank()) throw new BusinessException("请填写异常、恢复或改派原因");
        if (amount < prior || amount > task.getPlannedQty()) {
            throw new BusinessException("累计数量不得回退或超出计划");
        }
        if (next == WarehouseTask.Status.COMPLETED && amount != task.getPlannedQty()) {
            throw new BusinessException("未足量完成，不能完工");
        }
        if (next != WarehouseTask.Status.COMPLETED && amount == task.getPlannedQty()
            && next != WarehouseTask.Status.EXCEPTION) throw new BusinessException("数量已达计划，请确认完工");
        if (transfer && (next!=previous || amount!=prior)) throw new BusinessException("改派请单独提交");
        if (!transfer && next==previous && amount==prior && note.isEmpty()) {
            throw new BusinessException("任务内容没有变化");
        }
        boolean valid = switch (previous) {
            case WAITING -> (next==WarehouseTask.Status.IN_PROGRESS && amount==prior)
                || (next==WarehouseTask.Status.EXCEPTION && amount==prior) || transfer;
            case IN_PROGRESS -> next != WarehouseTask.Status.WAITING;
            case EXCEPTION -> (next==WarehouseTask.Status.IN_PROGRESS || next==WarehouseTask.Status.EXCEPTION)
                && amount==prior;
            case COMPLETED -> false;
        };
        if (!valid) throw new BusinessException("任务状态或进度不匹配，请依次领取、作业和完工");
        if (nextOwner==null || nextOwner.isBlank()) throw new BusinessException("请先改派任务");
        String saved = note.isEmpty() ? task.getRemark() : note;
        if (next==previous && amount==prior && !transfer && Objects.equals(saved,task.getRemark())) {
            throw new BusinessException("请勿重复提交相同内容");
        }
        task.update(next, amount, nextOwner, saved);
        tasks.flush();
        changes.save(new TaskTransition(task, user.getUsername(), previous, prior, original, note));
        return task;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Worker(String fullName, String warehouse) {}

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public List<Worker> availableWorkers() {
        var user = actor();
        if (!manages(user)) throw new AccessDeniedException("没有指派权限");
        var scoped = accounts.findByEnabledTrueOrderByFullNameAsc().stream()
            .filter(u -> scope(user, u.getWarehouse())).toList();
        var people = scoped.stream()
            .collect(java.util.stream.Collectors.groupingBy(u -> List.of(
                u.getFullName(), Objects.toString(u.getWarehouse(),"")), java.util.stream.Collectors.counting()));
        return scoped.stream()
            .filter(u -> u.getRole()==UserAccount.Role.OPERATOR && u.getWarehouse()!=null)
            .filter(u -> people.get(List.of(u.getFullName(),u.getWarehouse()))==1L)
            .map(u -> new Worker(u.getFullName(),u.getWarehouse())).toList();
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Transactional
    public WarehouseTask createTask(TaskCreateRequest request, String reference) {
        UserAccount user = actor();
        if (!manages(user)) throw new AccessDeniedException("无新建权限");
        if (request.assignee() == null || request.assignee().isBlank()) throw new BusinessException("请选择执行人");
        String warehouse = user.getWarehouse();
        if (user.getRole() == UserAccount.Role.ADMIN) {
            var eligible = accounts.findByFullNameAndEnabledTrue(request.assignee().strip()).stream()
                .filter(a -> a.getRole()==UserAccount.Role.OPERATOR).toList();
            if (eligible.size()!=1) throw new BusinessException("请指定唯一执行人");
            warehouse = eligible.getFirst().getWarehouse();
        }
        String owner = validateOwner(request.assignee(),warehouse);
        WarehouseTask.Type type;
        try {
            type = WarehouseTask.Type.valueOf(request.type());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("任务类型不正确");
        }
        if (reference != null) {
            if (!reference.matches("[a-f0-9]{32}")) throw new BusinessException("创建请求编号格式不正确");
            var previous = tasks.findByRequestKey(reference);
            if (previous.isPresent()) {
                WarehouseTask found = previous.get();
                if (!found.sameCreation(user.getUsername(),type,warehouse,request.zoneCode(),
                        request.sourceLocation(),request.targetLocation(),request.skuCode(),
                        request.productName(),request.batchNo(),request.plannedQty(),owner)) {
                    throw new TaskWorkflowConflict();
                }
                return found;
            }
        }
        String number = "WT" + UUID.randomUUID().toString().replace("-","").substring(0,28);
        WarehouseTask task = new WarehouseTask(number,type,WarehouseTask.Status.WAITING,
            WarehouseTask.Priority.NORMAL,warehouse,request.zoneCode(),request.sourceLocation(),request.targetLocation(),
            request.skuCode(),request.productName(),request.batchNo(),request.plannedQty(),0,owner,
            LocalDateTime.now().plusHours(2));
        task.identifyCreation(reference, user.getUsername());
        try {
            task = tasks.saveAndFlush(task);
        } catch (org.springframework.dao.DataIntegrityViolationException failure) {
            if (reference != null && failure.getMostSpecificCause().getMessage() != null
                    && failure.getMostSpecificCause().getMessage().toLowerCase(Locale.ROOT).contains("uk_wms_task_request")) {
                throw new TaskWorkflowConflict();
            }
            throw failure;
        }
        changes.save(new TaskTransition(task,user.getUsername(),null,0,null,"新建指派"));
        return task;
    }
}
