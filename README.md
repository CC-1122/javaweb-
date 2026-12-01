# 森知 — 野生动植物识别与知识服务平台

> Java Web 课程项目 · 传统 SSM（Spring + Spring MVC + MyBatis）· 零 Spring Boot

## 功能模块

| 模块 | 说明 |
|---|---|
| 🔐 认证授权 | 登录 / 注册 / BCrypt 密码加密 / 角色权限拦截 |
| 🌿 物种识别 | 物种库管理 / 智能识别任务 / 识别结果核验 |
| 📋 任务管理 | 识别任务 / 野外调查任务 / 无人机飞行记录 |
| 🏢 组织管理 | 组织机构 / 成员 / 专家档案 |
| 🌐 社区论坛 | 发帖 / 评论 / 点赞 / 举报 |
| 💬 专家问答 | 专家提问 / 回复 / 工作台 |
| 🗺️ 区域管理 | 工作区域 / 子区域 / 调查点 |
| 📚 知识库 | 知识实体 / 知识关系 / 分类树（Taxonomy） |
| 📁 文件管理 | 图片 / 音频 / 文档上传 |
| 📊 数据概览 | 首页统计 / 通知中心 / 收藏夹 |

## 技术栈

| 分类 | 技术 | 版本 |
|---|---|---|
| 语言 | Java | **8**（`<release>8</release>`，用 Java 9+ API 会编译报错） |
| 构建 | Maven | 3.8+ |
| Web | Spring MVC | 5.3.31 |
| IoC / AOP | Spring Context + Aspects | 5.3.31 |
| ORM | MyBatis + mybatis-spring | 3.5.13 / 2.1.1 |
| 分页 | PageHelper | 5.3.2 |
| 数据库 | MySQL | 8.0 |
| 连接池 | Druid | 1.2.21 |
| JSON | Jackson | 2.15.3 |
| 密码加密 | spring-security-crypto (BCrypt) | 5.8.8 |
| 日志 | SLF4J + Logback | 1.7.36 / 1.2.13 |
| 部署 | Apache Tomcat | 9.0+（独立运行，非嵌入式） |

## 项目结构

```
javaweb-/                          ← Git 仓库根目录
├── .gitignore
├── deploy.ps1                     ← 一键部署脚本（拉代码→构建→上传→重启）
├── setup-ssh.ps1                  ← SSH 免密登录初始化
├── sql/
│   ├── schema.sql                 ← 完整建表脚本
│   ├── schema-mysql57.sql         ← MySQL 5.7 兼容版（推荐本地开发用）
│   └── init-data.sql              ← 演示种子数据
├── design/
│   ├── 01-角色权限矩阵与分工.sql
│   ├── 02-API接口清单.md
│   └── 森知平台-系统设计文档.docx
└── ssm-skeleton/                  ← Java Web 工程根
    ├── pom.xml                    ← ⚠️ 编译约束 Java 8，见 <release>
    └── src/
        ├── main/
        │   ├── java/com/senzhi/
        │   │   ├── common/        ← 通用组件（过滤器、拦截器、异常处理）
        │   │   ├── controller/    ← 14 个 Controller（REST + 页面路由）
        │   │   ├── entity/        ← 32 个 Entity（36 张表）
        │   │   ├── mapper/        ← 32 个 Mapper 接口
        │   │   ├── service/       ← 13 个 Service 接口 + impl/
        │   │   └── config/        ← 无！Spring XML 配置在 resources
        │   ├── resources/
        │   │   ├── db.properties              ← 数据库连接（⚠️ 密码已提交）
        │   │   ├── mybatis-config.xml
        │   │   ├── spring/
        │   │   │   ├── spring-context.xml     ← IoC + 数据源 + MyBatis
        │   │   │   └── spring-mvc.xml         ← Controller + JSP + Jackson
        │   │   └── mapper/                    ← 32 个 MyBatis XML
        │   └── webapp/
        │       ├── WEB-INF/
        │       │   ├── web.xml                ← Tomcat 入口
        │       │   └── views/                 ← 25 个 JSP 页面
        │       └── index.jsp
```

## 快速开始（本地开发）

### 环境要求
- JDK 8（**不是** 11/17/21）
- Maven 3.8+
- MySQL 8.0（可选，没装的看下面"连远程开发库"）

### 1. Clone
```powershell
git clone https://github.com/CC-1122/javaweb-.git
cd javaweb-
```

### 2. 初始化数据库（选一种）

**方案 A：本地装了 MySQL**
```bash
# 建库 + 建表 + 演示数据
mysql -uroot -p123456 -e "CREATE DATABASE senzhi_platform DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p123456 senzhi_platform < sql/schema-mysql57.sql
mysql -uroot -p123456 senzhi_platform < sql/init-data.sql
```
密码默认 `123456`，跟 `ssm-skeleton/src/main/resources/db.properties` 保持一致。

**方案 B：不装 MySQL，直接连远程库**

临时改 `db.properties` 的 `jdbc.url` 指向服务器：
```properties
jdbc.url=jdbc:mysql://47.114.123.218:3306/senzhi_platform?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
```
⚠️ **改完不要提交**，防止别人 pull 后连不上。建议跑：
```powershell
git update-index --skip-worktree ssm-skeleton/src/main/resources/db.properties
```
以后想改回来：`git update-index --no-skip-worktree <文件>`

### 3. 构建 + 本地运行
```powershell
cd ssm-skeleton
mvn clean package -DskipTests
```
生成的 war 在 `target/senzhi-platform.war`，手动丢到 Tomcat 9 的 `webapps/` 目录启动即可。

默认登录账号：**superadmin / 123456**

---

## 部署上线（一键脚本）

### 前置：配置 SSH 免密

第一次使用跑：
```powershell
.\setup-ssh.ps1
```
脚本会显示你的公钥 → 复制发给队长 → 队长在服务器执行：
```bash
echo '你的公钥整行粘贴这里' >> /root/.ssh/authorized_keys
```

### 一键部署
```powershell
# 标准流程：拉最新 → 构建 → 上传 → 清理 → 重启 → 健康检查 → 自动打开浏览器
.\deploy.ps1

# 指定分支部署
.\deploy.ps1 -Branch feature/xxx

# 跳过构建（已构建过时）
.\deploy.ps1 -SkipBuild

# 紧急只重启
.\deploy.ps1 -RestartOnly
```

部署脚本做了什么：
```
git pull → mvn clean package -DskipTests → scp war → 删旧 webapps/senzhi-platform + work/ → systemctl restart → 等 25s → curl /page/login → 浏览器打开
```

---

## 协作规范

### Commit 规范（中文 message）
```
feat: 新增物种详情页的收藏功能
fix: 修复登录后跳转到 404 的问题
docs: 更新 README 部署说明
refactor: 把 AuthFilter 里的硬编码路径提到配置
```

### 分支策略
学生项目简单点，**所有人直接往 main 推**，或者：
```
main          ← 稳定版，所有人从这里开新分支
feature/xxx   ← 每人一个功能分支，改完合并回 main
bugfix/xxx    ← 修 bug 的临时分支
```
推分支：`git push origin feature/你的名字-功能` → GitHub 网页点 Pull Request → Merge。

### 多人部署约定
> 同一时间只能有一个人部署。部署前在群里说一声，部署完再说一声。

### 数据库变更铁规矩
> ❌ **绝对不允许**直接在服务器 MySQL 手动改表结构  
> ✅ **必须**：改了表 → 写 SQL 脚本进 `sql/` 目录 → 提交 push → **手动**在服务器执行：
```bash
ssh root@47.114.123.218 "mysql -uroot -p123456 senzhi_platform < sql/你的脚本.sql"
```

### Java 版本铁规矩
pom.xml 配了 `<release>8</release>`，以下 API **禁止使用**：
- `var`（局部变量类型推断）→ 写具体类型
- `Map.of()` / `List.of()` / `Set.of()` → 用 `new HashMap<>()` / `Collections.emptyList()`
- `String.isBlank()` → 用 `StringUtils.isBlank()`（commons-lang3 已有）
- `String.strip()` → 用 `.trim()`

### 公共账号密码铁规矩
> ❌ 绝对不允许修改 `superadmin` 的密码  
> ✅ 每个人注册自己的账号，管理员分配角色

### 临时改的文件不要提交
| 场景 | 命令 |
|---|---|
| 临时改 db.properties 连远程库 | `git update-index --skip-worktree ssm-skeleton/src/main/resources/db.properties` |
| 以后要改回来 | `git update-index --no-skip-worktree ssm-skeleton/src/main/resources/db.properties` |

---

## 服务器信息（只读给全员）

| 项 | 值 |
|---|---|
| 上线地址 | http://47.114.123.218:8080/senzhi-platform/page/login |
| 默认账号 | superadmin / 123456 |
| SSH（需免密）| `ssh root@47.114.123.218` |
| Tomcat 启动脚本 | `systemctl start/stop/restart senzhi-tomcat` |
| MySQL | `systemctl start/stop/restart mysql` |
| DB 连接 | `mysql -uroot -p123456 senzhi_platform` |
| Tomcat 日志 | `tail -f /opt/apache-tomcat-9.0.124/logs/localhost.2026-12-01.log` |
| DB 数据目录 | `/var/lib/mysql/senzhi_platform/` |

---

## 常见问题

### Q1：deploy.ps1 报"上传失败"
SSH 免密没配好。先跑 `.\setup-ssh.ps1`，把公钥发给队长加到服务器。

### Q2：部署后浏览器还是旧页面
Tomcat 缓存 + 浏览器缓存双管齐下：
1. 浏览器 `Ctrl + F5` 强制刷新
2. 还不行？`.\deploy.ps1 -RestartOnly` 清 work 目录重启

### Q3：Maven 报 `UnsupportedClassVersionError` / `NumberFormatException`
看具体报错，以下是已知坑：
| 报错 | 原因 | 解决 |
|---|---|---|
| `LogbackServiceProvider class file 55.0` | logback 1.5+ 是 Java 11 编译的 | pom 里 logback 固定 1.2.13 |
| `factory-bean attribute not allowed` | mybatis-spring 2.1.0+ 才支持 | 删掉这个属性 |
| `Unsupported character encoding 'utf8mb4'` | JDBC 不认 utf8mb4 字符串 | 改 `characterEncoding=UTF-8` |
| `Map.of() NoSuchMethodError` | Java 8 不支持 | 改成 `new HashMap<>()` |

### Q4：想重置 superadmin 密码
```bash
# 123456 的 BCrypt hash: $2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy
ssh root@47.114.123.218 "mysql -uroot -p123456 senzhi_platform -e \"UPDATE sys_user SET password='\$2a\$10\$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy' WHERE username='superadmin'\""
```

### Q5：紧急回滚
没做自动备份，最快方式：部署前手动存一下旧 war：
```powershell
scp target\senzhi-platform.war root@47.114.123.218:/opt/backup/senzhi-platform-$(Get-Date -Format 'yyyyMMdd-HHmm').war
```

---

## 统计

- 代码文件：**613**
- Controller：**14** · Service：**13** · Mapper+XML：**32** · Entity：**32**
- JSP 页面：**25**
- 数据库表：**36**
