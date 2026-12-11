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

识别结果保存实际模型名称，历史演示记录保留 `MOCK` 标记。知道问答只有命中数据库物种档案时才生成 `SPECIES` 引用，操作说明和范围提示明确标注为模板回答。

## 启动识别模型

在 Tomcat 所在机器为模型服务准备 Python 虚拟环境。在仓库根目录运行：

```shell
python -m pip install -r ssm-skeleton/models/requirements.txt
python ssm-skeleton/models/identify.py
```

服务监听本机 18765 端口，启动后保持运行。仅用 WAR 部署时，解压 WAR，在解压目录用同样的命令安装并运行 `WEB-INF/models` 内的文件。首次推理需要下载 BioCLIP、CLAP 和 YOLO11n 权重。离线部署可通过 `SENZHI_BIOCLIP_DIR`、`SENZHI_CLAP_DIR` 和 `SENZHI_YOLO_WEIGHTS` 指向本机权重。修改端口时给 Tomcat 和 Python 同时设置 `SENZHI_MODEL_PORT`。

图片索引位于 `static/media/reference-images.json`，读取同目录下 `reference-library/` 中按动物、植物、场景整理的图片副本。按学名与当前数据库的已审核物种关联。新增参考照时在 `species` 的 `ANIMAL` 或 `PLANT` 分组中登记到相应学名下，并重启推理服务。航拍样地照用作背景参考。每张动物参考照片有一个演示样本编号，不能据此判定不同照片中的动物一定是不同个体。原图按内容摘要匹配，其他照片通过局部特征比对。个体样例 `DEMO-PICA-01` 只指项目中登记的喜鹊示例照。可在索引的 `individuals` 中添加经确认的个体和照片，或用 `SENZHI_INDIVIDUAL_GALLERY` 指定额外目录，按“图鉴物种编号/个体编号/照片”组织。

声音辨识使用 CLAP 对图鉴内动物的声音描述评分。目标计数使用 YOLO11n，默认统计鸟，可通过 `SENZHI_COUNT_LABELS` 指定权重支持的英文类别，以逗号分隔。计数结果在 `identify_result.annot_json` 中保存 `count` 和 `boxes`，每个框的 `x, y, width, height` 分别是左上角位置和宽高，按原图宽高归一化到 0–1。个体比对用 YOLO 定位单只动物，再用 SIFT 和 RANSAC 核对局部特征，只返回疑似个体。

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
mysql -uroot -p123456 senzhi_platform < sql/11-extra-data.sql
mysql -uroot -p123456 senzhi_platform < sql/12-field-observation-upgrade.sql
```

- `schema.sql`：37 张表的完整结构（由当前本地库导出），含 `DROP TABLE`，只能对空库执行。
- `init-data.sql`：基础演示数据（用户、角色、物种、分类、单位、任务、社区、专家问答等），只在空库执行一次。
- `09-sample-overview.sql`：62 个演示文件、62 条样本、6 条样本观察关联；可重复执行，只清理并重建 1–62 号样本和 4–65 号文件。
- `12-field-observation-upgrade.sql`：8 号野外采集增量升级，观察表增加任务计划版本、定位原始坐标、补位原因与补位审批状态，并把演示观察补到 20 条（含 2 条手工补位待审批样例）；可重复执行。

- `11-extra-data.sql`：作业区分区（3 个作业区各 2 个分区）、个体比对与无人机计数两类识图样例、素材实际体积校正；可重复执行。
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
