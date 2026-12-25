# ZhuaTech WMS｜知华科技仓储管理系统社区源码版


## 导入核算台账并核对覆盖范围

入口：登录 /operations.html，打开「台账导入与校验」。本项目字段：记录编号、待上架托盘数、单托体积m³、单托重量kg、剩余可用容积m³、剩余承重kg。

1. 下载空白模板或填写示例。保存为 UTF-8 CSV，首行为表头，可重新排序。编号和数值务必按文本保存，日期用 YYYY-MM-DD，枚举用字段格式中列出的编码。最多 100 条，1 MiB。现有结果 CSV 与导入模板用途不同。
2. 仅追加会拒绝已有编号；按编号更新并新增会保留未提到的明细；替换全部可能移出旧记录。编号忽略大小写。点击「校验并预览」，核对新增、更新、相同与移出，查看调整前后值。有错误时可下载错误清单，修正原文件后再选取，整批不改动原表。
3. 涉及覆盖时先勾选确认。导入后执行核算；如已设基线可继续对照两期。仍在同一会话、未改变录入或核对日期时可撤销最近一次导入。切换账号、结束本次核算或刷新会清除预览和撤销缓存。

文件解析在当前浏览器完成，只有主动执行核算才向当前服务提交业务字段。此操作不向业务数据库写单，不执行审批或过账。导出文件需自行妥善保管。实现：[ledger-import.js](frontend/public/ledger-import.js)。

## 仓内任务交接与进度追踪

**升级注意：** 备份 MySQL，停止旧版任务写入，再依次应用 Flyway 到 V2__task_history.sql，同步升级前端。旧单版本从 0 开始，不补造历史。创建和变更记录操作账号、时间、状态、数量、执行人与备注。PATCH 现在要求提交列表返回的版本号。

- 主管：任务调度 → 新建任务 → 选择仓内操作员。改派需说明原因，不能同时更改进度。同仓在职人员重名时，应先修正执行人信息。
- 操作员：移动工作台 → 扫码查找任务。扫码枪按键盘方式输入，支持任务号、SKU、库位或批号，也可手工录入，不调用摄像头。领取后按累计完成量报工，异常及恢复要填写原因，足量后才能完工。任务完工不代替库存过账。
- 管理报表：按预约日汇总单据当前已收数、截单日汇总当前已拣数，不代表实际过账时间。准时率按当日完成任务与截止时间计算。当前库存、待办和超时不随日期回溯。筛选后导出 CSV 时，执行人表按筛选输出，库存与时段表按有权查看的仓库汇总。

调用 GET /api/wms/tasks/mine 查看个人任务，GET /api/wms/tasks/{id}/history 查看最近 100 条变更。PATCH /api/wms/tasks/{id} 示例：{"status":"IN_PROGRESS","completedQty":3,"expectedRevision":1,"remark":"首批完成"}。版本冲突返回 409，请刷新后核对。POST /api/wms/tasks 新建时可附带 Idempotency-Key（32 个小写十六进制字符），同一请求重试复用编号，不同内容不可复用。前端在同一新建窗口重试复用编号；旧客户端未提供请求编号时不去重。

开发验证：后端 mvn test；前端 node --test test/task-queue.test.mjs 和 npm run build。离线展示模式不写入业务库，不读取实时履历和报表。

## 整托上架体积与承重双限核对 · 两期差异复核

**共用电脑交接：** 点击「结束本次核算」清除本页凭据、输入、基线和结果。接口返回 401 或 403 时也会清除。此操作不退出原业务系统；交接前请另行退出原系统并妥善处理已下载文件。

登录 [专项业务核算](/operations.html)，核算后点击「设为基线」，调整本期明细或日期，重新核算并点击「对照两期」。同一编号忽略大小写，按结论定位恶化、改善及持续异常，展开指标即可核对需求容积m³、需求承重kg、容积缺口m³、承重缺口kg。支持按变化类型筛选、导出带原值和新值的 CSV。缺失不等于整改完成，改善也可能仍待复核。

登录后 POST `/api/operations-review/movement`，提交 `{"baseline":原核算输入,"current":本期核算输入}`（两份均使用 evaluate 的请求格式，整体 256 KiB 及原解析预算）。服务端独立重算，不接受外部指定结论；无审批或业务写入。页面基线只在本次会话中暂存，重新加载后清除。

**追溯录入变化：** 对照两期时，可按编号、核算变化、录入变化联合筛选。录入对照按编号匹配，数值按十进制比较，1.00 与 1 视为相同。核对日期单列，新增和缺失不推算输入差值。CSV 按当前筛选分别列出输入和输出，差值为本期减基线。指标未变化不代表原始输入相同。

## 本次升级：整托上架体积与承重双限核对

以整托数量及单托体积、重量核对库位剩余容积和承重，逐项输出缺口；不自动分配库位或控制设备。

新增已认证的结构化录入工作台（`/operations.html`），支持批量核算、逐条结果依据、分级复核和CSV/完整JSON导出。结果由真实后端算法计算，不是预置演示数字。所有数值精确传递，不调用外部模型。

这是**只读核算**：不写库、不审批、不自动执行财务、签署、销毁或设备控制。输入条件满足不是执行授权。[算法、输入边界与接口说明](docs/OPERATIONS-REVIEW.md)。
## 本次升级：库存预留与批次效期预检

支持 UTF-8 CSV 文件/粘贴预检、物理行定位、批次重复业务键检查、模板下载和安全 CSV 导出。

- 预留数量不能超过在库数量。
- 效期提醒。

入口：`/preflight.html`（沿用现有后端认证）。预检不写库、不执行审批，也不替代主数据存在性、库存/余额锁定及正式入库事务校验。[规则、接口与边界说明](docs/BATCH-PREFLIGHT.md)。

[简体中文](README.md) | [English](README.en.md)

## 企业级增强：出库波次编排

新增按优先级、承运商截单时间、温区、危化属性和仓内容量的确定性选单，详见[企业级出库波次编排](docs/ENTERPRISE_OUTBOUND_WAVE_PLANNING.md)。

## 企业级增强：循环盘点执行治理

新增冻结盲盘、批次序列追溯、超差复盘、职责分离、幂等过账、证据和解冻闭环，详见[循环盘点执行治理](docs/ENTERPRISE_CYCLE_COUNT_EXECUTION.md)。

## 企业级增强：出库发运放行治理

新增库存锁定、拣选、装箱复核、承运计划、危险品文件、冷链准备、异常和截单时间联合门禁，详见 [出库放行治理](docs/ENTERPRISE_SHIPMENT_RELEASE.md)。

## 企业级增强：库存差异调整过账

新增盘点关闭、独立复盘、批次序列追溯、质量状态、库存权属、负库存、价值权限、成本影响、财务/业务批准、职责分离和审计证据门禁，详见[库存差异调整治理](docs/ENTERPRISE_INVENTORY_ADJUSTMENT.md)。

> 一套面向仓库现场与管理人员的前后端分离 WMS。把预约收货、上架、库存、波次、拣选、补货、盘点、复核和发运连接成可执行、可追踪的仓储作业链。

[知华科技](https://www.zhuatech.cn/)（上海如静知华信息科技有限公司）提供企业信息化、WMS/ERP/OMS 系统建设、私有化部署与深度定制开发服务。

![Java 21](https://img.shields.io/badge/Java-21-3f5b53) ![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.0-176b58) ![Vue 3](https://img.shields.io/badge/Vue-3-2d8a6e) ![MySQL 8](https://img.shields.io/badge/MySQL-8.4-385f78) ![License](https://img.shields.io/badge/license-non--commercial-b36a1e)

> [!IMPORTANT]
> 本工程仅允许个人、非商业性的学习、研究与技术交流。企业内部使用、生产部署、SaaS、实施交付、外包、咨询、集成或其他任何直接及间接商业使用，均须事先取得上海如静知华信息科技有限公司的书面授权。本项目为 source-available 社区源码项目，不是 OSI 认可的开源软件。完整条款见 [LICENSE](LICENSE)。

## 两个工作面，一套库存事实

仓库主管在管理端看吞吐、库存和人员负荷，现场人员在手机或手持终端领取任务、扫描库位并回报数量。二者通过同一套 REST API 与 MySQL 数据模型协作。

| 仓库作业端（H5） | 后台管理端（PC） |
| --- | --- |
| 班次工作台、任务领取、扫码、作业进度、个人统计 | 运营总览、入库、出库波次、库存、任务调度、仓库建模、绩效报表 |
| 面向收货员、上架员、拣货员、盘点员 | 面向仓库主管、调度员、库存管理员、经营分析人员 |

### 动态库位推荐

`POST /api/wms/insights/slotting` 根据 SKU 日均拣选行数、体积、重量、当前行走距离以及危险品/易碎属性，推荐快速拣选区、标准区、大件区或受控区，同时给出迁移优先级和预计行走距离降幅。危险品与承重规则优先于动销等级，避免只按销量排库位带来的安全问题。

### 后台管理端

![知华科技 WMS 后台运营总览](docs/images/admin-dashboard.png)

管理端使用克制的工业型界面：信息密度优先，重点数据、异常和截止时间在同一视线内完成判断。

| 入库与库存 | 仓库建模 |
| --- | --- |
| ![知华科技 WMS 库存中心](docs/images/admin-inventory.png) | ![知华科技 WMS 仓库建模](docs/images/admin-warehouse.png) |
| 按 SKU、批次、质量状态、库区和库位查询库存 | 查看库区环境、库容占用、库位数量和运行状态 |

### 仓库作业端

| 班次工作台 | 我的任务 | 扫码作业 |
| --- | --- | --- |
| ![WMS 作业端工作台](docs/images/mobile-workbench.png) | ![WMS 作业端任务列表](docs/images/mobile-tasks.png) | ![WMS 作业端扫描页](docs/images/mobile-scan.png) |
| 班次目标、优先任务和常用动作 | 任务路线、数量、时限与领取状态 | 识别库位码、商品码和容器码 |

## 仓库的一天如何流转

```text
供应商预约 → 到仓排队 → 月台收货 → 质量检验 → 推荐上架
                                             ↓
订单下发  ← 发运交接 ← 集货复核 ← 波次拣选 ← 库存分配
                       ↑              ↑
                   异常处理       缺货触发补货
                                      ↓
                            循环盘点 → 差异复核
```

第一版已经实现以下业务骨架：

- 入库：预约单、供应商、月台、收货数量、质检状态和操作员。
- 出库：波次释放、订单/SKU 聚合、拣选进度、承运商与截单时间。
- 波次放行校验：综合拣选完成率、异常任务、截单倒计时与月台就绪状态，给出可放行、风险或阻断结论及处理动作。
- 库存：SKU、商品、仓库、库区、库位、批次、质量状态、可用/分配/待上架数量。
- 作业：收货、上架、拣货、补货、盘点、复核打包六类任务，含优先级、执行人、路线、进度和异常。
- 仓库：收货区、拣选区、存储区、恒温区、退货区的库容和环境建模。
- 分析：实时吞吐、账实准确率、准时率、人员效率、库区占用与运营预警。
- 权限：管理员、主管、作业员、只读分析员四类角色，JWT 鉴权。

## 技术轮廓

```text
Vue 3 + Vite + Pinia
  ├─ /work/*   仓库作业端（H5 / PDA）
  └─ /admin/*  后台管理端（PC）
            │ REST / JSON
            ▼
Spring Boot 4 + Spring Security + JPA + Flyway
            │
            ▼
MySQL 8.4（wms_ 表前缀）
```

后端 Java 根包为 `cn.zhuatech.wms`。主要实体为 `WarehouseTask`、`InventoryBalance`、`InboundReceipt`、`OutboundWave`、`WarehouseZone` 和 `UserAccount`。架构取舍见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)，接口见 [docs/API.md](docs/API.md)。

## 5 分钟运行

### Docker Compose

要求 Docker 与 Docker Compose 可用：

```bash
cp .env.example .env
docker compose up --build -d
```

浏览器打开 `http://localhost:8088`。停止服务使用：

```bash
docker compose down
```

### 只看前端演示

前端内置与真实业务结构一致的演示数据，不依赖后端：

```bash
cd frontend
npm install
npm run dev:demo
```

登录页可切换“仓库作业端”和“后台管理端”。演示模式可直接进入，默认账号如下：

| 角色 | 用户名 | 密码 | 默认入口 |
| --- | --- | --- | --- |
| 系统管理员 | `admin` | `ZhuaTech@2026` | `/admin/dashboard` |
| 仓库主管 | `supervisor` | `Demo@2026` | `/admin/dashboard` |
| 现场作业员 | `operator` | `Demo@2026` | `/work/home` |
| 只读分析员 | `viewer` | `Demo@2026` | `/admin/reports` |

这些账号和数据仅用于本地学习。任何经授权的联网部署都必须修改数据库密码、账号密码和 `JWT_SECRET`。

### 本地开发

```bash
# 后端，需要 JDK 21、Maven 3.9 与 MySQL 8
cd backend
mvn spring-boot:run

# 前端，另开终端
cd frontend
npm install
npm run dev
```

配置项均可通过环境变量覆盖，示例见 [.env.example](.env.example)。数据库结构由 `backend/src/main/resources/db/migration` 下的 Flyway 脚本维护。

## 工程目录

```text
zhuatech-wms/
├── backend/                 Java 21 / Spring Boot API
│   └── src/main/java/cn/zhuatech/wms
├── frontend/                Vue 3 双端前端
│   └── src/views/
│       ├── admin/           PC 管理端
│       └── mobile/          H5/PDA 作业端
├── docs/                    架构、API 与实机截图
├── deploy/                  部署注意事项
├── compose.yaml             MySQL + API + Nginx 一键编排
└── LICENSE                  非商业社区源码许可
```

## 当前边界

这是可运行的第一版业务样板，不应在未获授权、未完成安全加固的情况下直接承载生产仓库。自动分配算法、电子标签/DPS、AGV/输送线、打印服务、称重设备、多仓多货主、计费结算、消息队列、审计中心和高可用方案属于后续扩展范围。

欢迎个人学习者通过 Issue 提交可复现的问题，贡献前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)、[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) 与 [SECURITY.md](SECURITY.md)。

## 商业授权与深度定制

知华科技可提供仓储业务蓝图、WMS/ERP/OMS 对接、扫码/PDA 应用、仓库自动化设备集成、数据迁移、私有化部署、性能治理及长期技术支持。

- 官网：[https://www.zhuatech.cn/](https://www.zhuatech.cn/)
- 公司：上海如静知华信息科技有限公司
- 咨询：访问官网，或扫描以下任一微信二维码

<table>
  <tr>
    <td align="center"><img src="docs/images/zhuatech-wechat-consulting.png" width="230" alt="知华科技微信咨询二维码一" /><br/>微信咨询一</td>
    <td align="center"><img src="docs/images/zhuatech-wechat-consulting-2.png" width="230" alt="知华科技微信咨询二维码二" /><br/>微信咨询二</td>
  </tr>
</table>

---

Copyright © 2026 上海如静知华信息科技有限公司（Shanghai Rujing Zhihua Information Technology Co., Ltd.）

**搜索关键词：** 知华科技 WMS、ZhuaTech WMS、Java WMS、Spring Boot 仓储管理系统、Vue WMS、H5 仓库作业、PDA 拣货系统、MySQL WMS、库存管理源码、入库管理系统、出库波次、仓库扫码系统、WMS 私有化部署、WMS 二次开发、上海 WMS 定制开发、仓库数字化。

## 拣选面动态补货

新增 `POST /api/wms/replenishment-plan`。输入拣选面现存量、安全库存、预计需求、储备库存和补货提前期，即可得到需求量、建议补货量、缺口标记、紧急程度和目标完成分钟数。紧急任务会明确要求锁定作业人员，库存不足则自动给出通知库存控制员的动作。

这项能力同时服务后台计划员与仓库作业端，集成测试覆盖了 90 分钟提前期下的加急补货场景。

## 循环盘点计划

`POST /api/wms/insights/cycle-count` 按 ABC 分类、账实差异、出入库频次、距上次盘点天数和库存价值生成盘点风险分，并给出立即、七日或月度盘点时限，帮助库存管理员把有限盘点能力放在高风险 SKU 上。

## AI 仓库用工与波次预测

新增 `POST /api/wms/ai/labor-forecast`，结合订单、订单行、急单占比、平均拣选时间、自动化率、班次时长和可用人员，预测所需工时、人数缺口及跨区支援动作。默认本地计算即可使用；配置 DeepSeek/OpenAI 兼容模型后，可生成更完整的波次、人力与拣选路径优化建议。

检索关键词：AI WMS、智能仓储系统、仓库用工预测、智能波次、AI 拣选优化、DeepSeek WMS、仓储管理系统源码、知华科技 WMS。

## FEFO 批次与保质期分配

新增 `POST /api/enterprise/wms/fefo-lot-allocation`，按货主、质量放行状态、批次状态、剩余保质期、可用库存和最大拆批数进行 FEFO 分配。接口自动优先临期合格批次，排除冻结、隔离、过期、跨货主和保质期不足库存，并返回逐批分配量、缺口及拒绝原因，可直接服务食品、医药和批次管控仓库的出库预分配。

## 月台预约与运力治理

新增 `POST /api/enterprise/wms/dock-appointment`，根据托盘量和月台吞吐率计算作业时长，并统一检查时段容量、承运商、单证、危险品、冷链与入园安保。详见 [月台预约与运力治理](docs/ENTERPRISE_DOCK_APPOINTMENT.md)。
