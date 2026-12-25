/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.service;

import cn.zhuatech.wms.common.BusinessException;
import cn.zhuatech.wms.dto.WmsDto.*;
import cn.zhuatech.wms.model.UserAccount;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Service
@Transactional(readOnly = true)
public class WmsService {
    private final NamedParameterJdbcTemplate db;
    private final CurrentUserService users;

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public WmsService(NamedParameterJdbcTemplate db, CurrentUserService users) {
        this.db = db;
        this.users = users;
    }

    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public DashboardView dashboard(LocalDate day) {
        UserAccount user = users.get();
        if (!user.isEnabled() || user.getRole() == UserAccount.Role.OPERATOR) {
            throw new AccessDeniedException("请进入现场作业端");
        }
        LocalDateTime now = LocalDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));
        LocalDate today = now.toLocalDate();
        LocalDate selected = day == null ? today : day;
        if (selected.isAfter(today) || selected.isBefore(LocalDate.of(2000,1,1))) {
            throw new BusinessException("业务日期应自 2000 年起，且不得晚于今天");
        }
        boolean global = user.getRole() == UserAccount.Role.ADMIN ||
            (user.getRole() == UserAccount.Role.VIEWER && "全部仓库".equals(user.getWarehouse()));
        String site = user.getWarehouse();
        if (!global && (site == null || site.isBlank())) throw new AccessDeniedException("账号未绑定仓库");
        String predicate = global ? "1=1" : "warehouse_name = :site";
        var args = new MapSqlParameterSource()
            .addValue("start",selected.atStartOfDay())
            .addValue("finish",selected.plusDays(1).atStartOfDay())
            .addValue("now",now).addValue("horizon",now.plusMinutes(30)).addValue("site",site);
        long[] incoming = new long[24];
        long[] outgoing = new long[24];
        db.query("SELECT HOUR(appointment_at) bucket, SUM(received_qty) qty FROM wms_inbound_receipt WHERE "
            + predicate + " AND appointment_at >= :start AND appointment_at < :finish GROUP BY HOUR(appointment_at)",
            args, (org.springframework.jdbc.core.RowCallbackHandler) row -> {
                incoming[row.getInt("bucket")] = row.getLong("qty");
            });
        db.query("SELECT HOUR(cutoff_at) bucket, SUM(picked_qty) qty FROM wms_outbound_wave WHERE "
            + predicate + " AND cutoff_at >= :start AND cutoff_at < :finish GROUP BY HOUR(cutoff_at)",
            args, (org.springframework.jdbc.core.RowCallbackHandler) row -> {
                outgoing[row.getInt("bucket")] = row.getLong("qty");
            });
        List<ThroughputPoint> hourly = new ArrayList<>();
        for (int i=0; i<24; i++) {
            hourly.add(new ThroughputPoint("%02d:00".formatted(i), incoming[i],outgoing[i]));
        }
        List<StockUnit> stock = db.query("""
            SELECT unit, SUM(available_qty) available, SUM(allocated_qty) allocated,
              SUM(CASE WHEN expiry_date < :nowDate AND (available_qty+allocated_qty)>0 THEN 1 ELSE 0 END) expired_rows
            FROM wms_inventory WHERE """ + " " + predicate + " GROUP BY unit ORDER BY unit",
            args.addValue("nowDate",today), (r,i)->new StockUnit(r.getString("unit"),r.getLong("available"),
                r.getLong("allocated"), r.getLong("expired_rows")));
        long[] capacity = db.queryForObject(
            "SELECT SUM(location_count) spaces, SUM(used_location_count) used_count FROM wms_warehouse_zone WHERE "
            + predicate,args,(r,i)->new long[]{r.getLong("spaces"),r.getLong("used_count")});
        var roster = db.query("""
            SELECT COALESCE(NULLIF(TRIM(assignee),''),'未分配') worker, warehouse_name,
              SUM(CASE WHEN status='WAITING' THEN 1 ELSE 0 END) waiting_total,
              SUM(CASE WHEN status='IN_PROGRESS' THEN 1 ELSE 0 END) working_total,
              SUM(CASE WHEN status='EXCEPTION' THEN 1 ELSE 0 END) exceptions,
              SUM(CASE WHEN status<>'COMPLETED' AND due_at<:now THEN 1 ELSE 0 END) overdue,
              SUM(CASE WHEN status<>'COMPLETED' AND due_at>=:now AND due_at<=:horizon THEN 1 ELSE 0 END) at_risk,
              SUM(CASE WHEN status='COMPLETED' AND completed_at>=:start AND completed_at<:finish THEN 1 ELSE 0 END) finished,
              SUM(CASE WHEN status='COMPLETED' AND completed_at>=:start AND completed_at<:finish
                AND completed_at<=due_at THEN 1 ELSE 0 END) on_time
            FROM wms_task WHERE """ + " " + predicate + """
             GROUP BY warehouse_name, COALESCE(NULLIF(TRIM(assignee),''),'未分配')
             HAVING SUM(CASE WHEN status<>'COMPLETED' OR (completed_at>=:start AND completed_at<:finish)
               THEN 1 ELSE 0 END)>0
             ORDER BY overdue DESC, exceptions DESC, warehouse_name, worker
            """,args,(r,i)->new OperatorLoad(r.getString("warehouse_name"),r.getString("worker"),
                r.getLong("waiting_total"), r.getLong("working_total"), r.getLong("exceptions"),
                r.getLong("overdue"),r.getLong("at_risk"),r.getLong("finished"),r.getLong("on_time")));
        var warnings = new ArrayList<WarningView>();
        for (var worker:roster) {
            if (worker.exceptions()+worker.overdue()+worker.dueSoon()==0) continue;
            warnings.add(new WarningView(worker.overdue()>0 || worker.exceptions()>0?"HIGH":"MEDIUM",
                worker.warehouse()+" · "+worker.name(),
                "异常 "+worker.exceptions()+" 项，逾期未完 "+worker.overdue()+" 项，30 分钟内到期 "+worker.dueSoon()+" 项",
                worker.name()));
        }
        for (var item:stock) {
            if (item.expiredRows()>0) warnings.add(new WarningView("HIGH","过期库存",
                "仍有库存的过期台账 "+item.expiredRows()+" 行（"+item.unit()+"）","库存复核"));
        }
        long completed = roster.stream().mapToLong(OperatorLoad::closed).sum();
        long punctual = roster.stream().mapToLong(OperatorLoad::punctual).sum();
        long active = roster.stream().filter(x -> x.working()>0 && !x.name().equals("未分配")).count();
        var stats = new DashboardStats(Arrays.stream(incoming).sum(),Arrays.stream(outgoing).sum(),
            roster.stream().mapToLong(OperatorLoad::waiting).sum(),roster.stream().mapToLong(OperatorLoad::exceptions).sum(),
            stock.size()==1?stock.getFirst().available()+stock.getFirst().allocated():null,
            capacity[0]==0?null:(int)Math.round(100d*capacity[1]/capacity[0]),null,
            completed==0?null:Math.round(10000d*punctual/completed)/100d,active);
        return new DashboardView(stats,hourly,warnings,selected,now,global?"全部仓库":site,
            stock,roster,capacity[0],capacity[1]);
    }
}
