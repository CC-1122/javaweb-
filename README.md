# 森知野生动植物识别与知识服务平台

Java Web 课程设计项目。桌面 Web、移动 H5 和 Android 容器共用同一个 SSM 后端与 MySQL 数据库，业务数据不依赖浏览器本地存储。

## 核心功能

- 公开前台：首页四入口、物种分类树、物种档案、媒体样本、知识图谱、公开社区与公开专家问答。
- 识图知音：植物、动物、个体比对、无人机计数、声音辨识；真实上传记录、统一任务状态、历史详情、失败重试和重新识别。
- 观察与复核：识别转观察、WGS84 坐标与 GPS 精度、媒体样本关联、专家独立复核结论和站内通知。
- 知道问答：历史会话、基于真实物种档案的回答、有效引用、模板模式说明和转交专家。
- 野外协作：单位与项目数据隔离、作业区地图边界、版本、计划点位、GPS 到达核验、现场观察、验收与 CSV 导出。
- 后台管理：账号角色、超级管理员保护、样本与文件、内容审核、操作日志、带筛选的统计图表和交互地图。
- 移动端：响应式底部导航、分类抽屉、触屏表单，以及 `mobile-android/` 原生 WebView 容器。

所有智能识别结果均明确标注为 `MOCK`。知道问答只有命中数据库物种档案时才生成 `SPECIES` 引用，操作说明和范围提示明确标注为模板回答。

## 技术栈

| 分类 | 实现 |
|---|---|
| 后端 | Java 8 语言级别、Spring 5.3、Spring MVC、MyBatis、声明式事务、AOP 操作日志 |
| Web | JSP、JSTL、JavaBean、原生 JavaScript、本地 Bootstrap、Lucide、ECharts、Leaflet |
| 数据库 | MySQL 5.7/8.0、PreparedStatement、PageHelper |
| 安全 | BCrypt、HttpSession、会话更换、服务端角色与数据归属校验、文件签名检查、跨站写请求校验 |
| 课程基础 | `/practice/observation` 独立 Servlet + JDBC 示例、Cookie 保存非敏感显示密度偏好 |
| 部署 | Maven WAR、Tomcat 9、Android WebView 容器 |

## 目录

```text
javaweb-/
├── ssm-skeleton/             # SSM Web 工程
├── mobile-android/           # 原生 Android 移动容器
├── sql/                      # 建表、演示数据与升级脚本
├── design/                   # 设计资料与验证截图
└── README.md
```

## 初始化数据库

新建数据库（按顺序执行；`schema.sql` 自带 CREATE DATABASE，不需要先手工建库）：

```bash
mysql -uroot -p123456 < sql/schema.sql
mysql -uroot -p123456 senzhi_platform < sql/init-data.sql
mysql -uroot -p123456 senzhi_platform < sql/09-sample-overview.sql
mysql -uroot -p123456 senzhi_platform < sql/10-demo-fill.sql
mysql -uroot -p123456 senzhi_platform < sql/11-extra-data.sql
mysql -uroot -p123456 senzhi_platform < sql/13-catalog-taxonomy.sql
mysql -uroot -p123456 senzhi_platform < sql/14-catalog-covers.sql
mysql -uroot -p123456 senzhi_platform < sql/15-catalog-sample-labels.sql
```

- `schema.sql`：完整表结构，含 `DROP TABLE`，只能对空库执行。
- `init-data.sql`：基础演示数据（用户、角色、物种、分类、单位、任务、社区、专家问答等），只在空库执行一次。
- `09-sample-overview.sql`：初始化演示媒体、样本与样本观察关联。脚本会重建样本观察关联，适用于隔离的演示库。
- `10-demo-fill.sql` 补齐验收库的分类、物种与知识关系，导入后有 30 种有效物种（动物 17、植物 13）和 20 条审核通过的知识关系。脚本会重建固定编号的演示记录，请在新建的验收库执行。
- `11-extra-data.sql`：作业区分区（3 个作业区各 2 个分区）、个体比对与无人机计数两类识图样例、素材实际体积校正；可重复执行。
- `sql/13-catalog-taxonomy.sql`：校正银杏、喜鹊的分类路径，可重复执行，保留物种编号。
- `14-catalog-covers.sql` 给缺图的演示物种补充封面。根据物种编号与学名核对，保留已有封面和图片文件。
- `15-catalog-sample-labels.sql` 将四条物种误标的固定演示图片样本设为待审，保留原文件、样本和关联。公开档案展示已审核的内置图像与音频。
- 已有库接入图鉴维护时，按顺序执行 `sql/12-catalog-revision.sql`、`sql/13-catalog-taxonomy.sql`、`sql/14-catalog-covers.sql` 和 `sql/15-catalog-sample-labels.sql`。这些增量脚本可重复执行。若数据库早于社区配图版本，单独检查 `community_post.image_file_id`，缺列时执行一次 `sql/community-image.sql`。
- 演示图片与鸟鸣的来源见 `ssm-skeleton/src/main/resources/static/media/SOURCES.md`。

如需给旧版 javaweb-1 库做增量升级，可从 git 历史取回已删除的脚本：

```bash
git log --oneline -- sql/11-deploy-upgrade.sql
git checkout <commit> -- sql/11-deploy-upgrade.sql
```

数据库口令按课程要求为 `123456`。实际部署时应通过本地 `db.properties` 或环境配置更换，不要将真实口令写入前端或操作日志。

## 构建与运行 Web

环境：JDK 8 至 17、Maven 3.8+、Tomcat 9、MySQL。

```powershell
cd ssm-skeleton
mvn clean package
```

将 `target/senzhi-platform.war` 放入 Tomcat 9 的 `webapps/`，启动后访问：

```text
http://localhost:8080/senzhi-platform/
```

上传文件默认保存到当前系统用户的 `senzhi/uploads/`，通过 `/api/file/{fileId}/content` 鉴权读取，不直接公开上传目录。

## 演示账号

所有课程演示账号密码均为 `123456`：

| 身份 | 账号 |
|---|---|
| 超级管理员 | `superadmin` |
| 系统管理员 | `admin` |
| 专家 | `expert1`、`expert2` |
| A 单位管理者 | `orgmgr_a` |
| A 单位作业人员 | `worker_a1`、`worker_a2` |
| B 单位管理者 | `orgmgr_b` |
| B 单位作业人员 | `worker_b1` |
| 注册用户 | `user1`、`user2` |

这些账号仅用于本地课程演示，不能用于真实服务。

## 测试

```powershell
cd ssm-skeleton
mvn test
```

单元测试覆盖合法/非法坐标、未闭合与自交多边形、零面积和圆形边界。`design/verification/` 保存桌面与 390px、360px 手机视口的实际浏览器验证截图。

## Android 容器

使用 Android Studio 打开 `mobile-android/`。模拟器默认访问宿主机 `10.0.2.2:8080`；App 默认先访问 IDEA 的 `/senzhi_platform/`，404 时回退到 `/senzhi-platform/`。真机联调时用 `-PSENZHI_BASE_URL=...` 覆盖后端地址。

容器已处理 HTML5 定位与 Android 权限、系统媒体选择器、Session Cookie 和返回导航。详细步骤见 `mobile-android/README.md`。正式发布需改用 HTTPS 并关闭开发环境的明文 HTTP 支持。
