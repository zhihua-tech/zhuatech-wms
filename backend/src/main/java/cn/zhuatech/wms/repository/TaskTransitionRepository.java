/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
package cn.zhuatech.wms.repository;

import cn.zhuatech.wms.model.TaskTransition;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
public interface TaskTransitionRepository extends JpaRepository<TaskTransition, Long> {
    /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    List<TaskTransition> findTop100ByTaskIdOrderByTaskRevisionDesc(Long taskId);
}
