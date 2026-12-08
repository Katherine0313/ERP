# ERP · 全栈企业资源管理系统

一套覆盖 **采购、销售、零售、仓储、生产、财务和系统管理** 的全栈 ERP 系统，由 **Java 后端和 Web 管理后台**组成，贯通基础资料、业务单据、库存成本、生产协同、财务结算与经营报表。

## 项目地址

GitHub：<https://github.com/Katherine0313/ERP.git>

项目演示地址：<https://erp.jiemids.com>

## 项目组成

<table>
<tr><th align="left" width="130">模块</th><th align="left">目录</th><th align="left">说明</th></tr>
<tr><td>Java 后端</td><td><code>erp-boot</code></td><td>Spring Boot 单体应用，提供 Web 管理后台业务接口</td></tr>
<tr><td>Web 管理后台</td><td><code>erp-web</code></td><td>Vue 3 + Ant Design Vue，覆盖采购、销售、零售、仓储、生产、财务、权限与经营报表</td></tr>
</table>

## 技术栈

<table>
<tr><th align="left" width="130">模块</th><th align="left">技术</th></tr>
<tr><td>Java 后端</td><td>Java、Spring Boot、MyBatis、MySQL、Redis、RabbitMQ</td></tr>
<tr><td>Web 管理后台</td><td>Vue 3 + Ant Design Vue</td></tr>
</table>

## 核心功能

<table>
<tr><th align="left" width="130">功能域</th><th align="left">核心能力</th></tr>
<tr><td>商品与基础资料</td><td>商品类目、SKU、多规格、多单位、多价格，以及客户、供应商、会员、仓库和结算账户等档案</td></tr>
<tr><td>采购与销售</td><td>请购、采购、销售及退货全流程，支持单据审核、反审核、执行状态跟踪、打印与导出</td></tr>
<tr><td>零售管理</td><td>零售开单与退货、库存查询与回补、经营趋势统计、单据打印及导出</td></tr>
<tr><td>仓储与成本</td><td>多仓库存、入出库、调拨、盘点、组装拆卸、库存预警与流水，采用移动加权成本并防止库存超扣</td></tr>
<tr><td>生产与 MRP</td><td>多级 BOM、生产工单、领退料、生产入库与委外加工，支持物料需求拆解及生产排期</td></tr>
<tr><td>财务管理</td><td>收支、收付款、转账、预收款、欠款管理及客户与供应商往来对账</td></tr>
<tr><td>报表中心</td><td>采购、销售、零售、库存、生产及财务报表，提供多维度经营分析</td></tr>
<tr><td>系统管理</td><td>JWT 认证、个人中心、部门员工、角色、菜单及按钮权限、动态路由、日志与系统配置</td></tr>
<tr><td>电商集成</td><td>API 与 RabbitMQ 订单同步、外部数据映射、失败重试、定时对账及售后退货</td></tr>
</table>

## 项目目录

```text
erp-workspace/
├── erp-boot/       Java 后端、数据库脚本与部署配置
└── erp-web/        Web 管理后台
```

## 联系方式

- QQ：3100326817
- 邮箱：3100326817@qq.com

## 本地运行

### 1. 准备开发环境

准备 JDK 17、Maven、MySQL、Redis，以及 Node.js 22.18.x 或 24.12+。

### 2. 初始化数据库

使用 Navicat 或 IDEA Database 执行 `erp-boot/doc/sql/erp_db_init.sql`，并按业务模块执行 `erp-boot/doc/sql/` 下的建表与变更脚本。

注意：初始化脚本仅包含数据库、应用账号和 `admin` 表，执行前需修改脚本中的应用账号密码占位符；完整业务表由后续模块脚本创建。

### 3. 启动 Java 后端

准备本地 `application-dev.yml` 或同名环境变量，配置 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 和 `JWT_SECRET`，然后启动：

```bash
cd erp-boot
mvn spring-boot:run
```

后端端口为 `8082`，接口文档地址为 <http://localhost:8082/swagger-ui.html>。

### 4. 启动 Web 管理后台

```bash
cd erp-web
npm install
npm run dev
```

开发服务端口为 `5175`，`/api`、商品图片及上传文件已代理到本地 `8082` 后端。

## 文档索引

<table>
<tr><th align="left" width="150">文档</th><th align="left">内容</th></tr>
<tr><td><a href="erp-boot/deploy/README.md">部署手册</a></td><td>Docker、Nginx、数据库初始化、发布与回滚</td></tr>
<tr><td><a href="erp-boot/doc/findings.md">架构发现与决策</a></td><td>业务域、系统分层、数据模型与核心业务规则</td></tr>
<tr><td><a href="erp-boot/doc/warehouse-phase3/spec.md">仓储模块设计</a></td><td>库存单据、库存变动与仓储业务设计</td></tr>
<tr><td><a href="erp-boot/doc/retail/phase2-spec.md">零售模块设计</a></td><td>零售开单、退货、库存与统计设计</td></tr>
<tr><td><a href="erp-boot/doc/sales-return/spec.md">销售退货设计</a></td><td>销售退货流程、业务规则与接口设计</td></tr>
</table>
