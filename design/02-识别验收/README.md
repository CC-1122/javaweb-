# 李恩晨 · 2 号识图与知音验收说明

## 分工和代码入口

姓名为李恩晨，学号待本人填写。个人模块包括识图、知音、识别历史和公共附件。观察保存复用 9 号的样本服务，复核和携附件提问使用 4 号的服务。两端共用 JSP，通过 Android 容器也可进入识别页。

| 实现 | 工程内位置 |
| --- | --- |
| 上传、试听、结果与历史 | [识别页面](../../ssm-skeleton/src/main/webapp/WEB-INF/views/identify/) 和 [结果展示](../../ssm-skeleton/src/main/webapp/static/js/identify-view.js) |
| 任务、重试、结果转观察与专家交接 | [IdentifyController](../../ssm-skeleton/src/main/java/com/senzhi/controller/IdentifyController.java) 和 [IdentifyServiceImpl](../../ssm-skeleton/src/main/java/com/senzhi/service/impl/IdentifyServiceImpl.java) |
| 附件上传和受控读取 | [FileController](../../ssm-skeleton/src/main/java/com/senzhi/controller/FileController.java)、[FileContentController](../../ssm-skeleton/src/main/java/com/senzhi/controller/FileContentController.java) 和 [附件 Mapper](../../ssm-skeleton/src/main/resources/mapper/BizFileMapper.xml) |
| 建表、初始化、旧库升级 | [建表](../../sql/schema.sql)、[初始演示数据](../../sql/init-data.sql)、[内置素材元数据](../../sql/09-sample-overview.sql)、[本模块增量脚本](../../sql/02-identify-upgrade.sql) |
| 跨组接口 | [接口清单第 5 节](../02-API接口清单.md) |

## 数据库与部署

新建演示库按项目 README 的顺序初始化。已有库在部署新 WAR 前，先在 MySQL 客户端选中实际业务库，再执行 02-identify-upgrade.sql。脚本给 identify_task 增加归档标记并保留毫秒级开始和结束时间，给 identify_result 增加观察编号，修正 biz_file 中 22 份内置 WAV 的路径和大小。旧记录仍可回看。升级前缺少明确来源的观察不自动回填到某个候选结果。

上传返回 fileId，创建任务得到 taskId，每条候选有独立 resultId。转观察返回 obsId，重复保存同一候选返回已有 obsId。携附件提问返回 qId，并把原文件关联到私密专家问题。提问人和受理专家可使用问题描述中的附件地址。请求专家复核时，机器结果和专家意见分别保存。

## 演示素材

本目录的四张 PNG 是为课程验收绘制的示意图，两份 WAV 是程序合成的单声道音调。它们用于验证 MOCK 流程和媒体播放，不作为实际物种鉴定或野外鸟声记录。演示时使用表内文件名。

| 入口 | 文件 | 核对结果 |
| --- | --- | --- |
| 植物识别 | plant.png | 首选银杏，可打开物种档案 |
| 动物识别 | animal.png | 首选喜鹊，保存候选分值 |
| 个体比对 | individual.png | 保存并显示 SZ-MOCK-001 |
| 无人机计数 | drone.png | 两个目标，两个归一化矩形框 |
| 声音辨识 | magpie.wav | 能试听，首选喜鹊，次选树麻雀 |
| 失败重试 | retry-once.wav | 首次模拟超时，在历史页重试同一任务后成功，错误提示清空 |

## 验收步骤与结果

1. 在识别页切换植物、声音和计数，选择文件后点“重新选择”。核对提示、预览和提交按钮状态。桌面测试保存了 [计数结果](桌面-计数结果.png)，移动宽度测试保存了 [390 px 声音候选](移动390-声音候选.png) 和 [360 px 任务切换](移动360-任务切换.png)。
2. 在本人历史筛选失败任务，重试后核对同一任务编号、两条候选、成功状态及错误清空。转观察两次，核对返回相同观察编号。归档后在“已归档”中回看原始媒体、耗时和观察编号。
3. 携附件提问，管理员分派，受理专家读取原附件并答复。用另一个专家账号核对同一私密附件返回 403。另选一个候选请求复核，查看原始分值和独立保存的专家结论。
4. 检查错误文件头、恰好 50 MiB 和超出 1 字节的上传，分别核对拒绝、成功和 HTTP 413 响应。

**实测环境**为 JDK 17、Tomcat 9、H2 的 MySQL 兼容模式和 Chrome。上述核心接口用初始化演示账号跑通。Chrome 验证了任务切换、音频可播放状态和计数结果。移动截图使用浏览器视口，Android 真机文件选择、扬声器试听及目标 MySQL 环境升级仍需在交付环境确认。

## 重跑接口验收

在仓库根目录使用装有 requests 的 Python 执行以下命令，将地址替换为独立测试应用。脚本会创建本次测试数据；带大小边界选项时，还会保存一份 50 MiB 的测试附件。

```powershell
python -X utf8 "design/02-识别验收/verify.py" http://localhost:8080/senzhi-platform --size-boundary
```
