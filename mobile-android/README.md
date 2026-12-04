# 森知 Android 移动容器

这是一个原生 Android WebView 工程，不是桌面页面截图。移动页面与桌面端共用同一个 Java 后端、数据库、物种 ID、任务状态和 HttpSession 会话。

## 已实现

- 原生 Activity 与 WebView 容器，支持返回键、页面进度和旋转状态恢复。
- HTML5 Geolocation 与 Android 定位权限联动；拒绝定位后仍可在页面手工输入。
- 系统文档选择器上传图像与音频，使用持久化只读 URI 权限。
- 响应式首页四入口、底部导航、触屏表单、卡片列表和移动工作区。
- 复用服务端权限与文件校验，业务数据不写入浏览器本地存储。

## 构建与运行

1. 安装 Android Studio（含 Android SDK 35 和 JDK 17）。
2. 先启动 MySQL 与森知 Web 应用（Tomcat）。
3. 使用 Android Studio 打开本目录，等待 Gradle 同步后运行 `app`。
4. Android 模拟器通过 `10.0.2.2` 访问宿主机；App 默认先访问 IDEA 当前的 `http://10.0.2.2:8080/senzhi_platform/`，404 时回退到 `http://10.0.2.2:8080/senzhi-platform/`。
5. 真机联调时，用命令行覆盖 `SENZHI_BASE_URL`，并确保手机与电脑处于同一网络、系统防火墙允许 Tomcat 端口：

   ```powershell
   .\gradlew.bat assembleDebug -PSENZHI_BASE_URL=http://192.168.1.20:8080/senzhi_platform/
   ```

   App 默认优先访问当前 IDEA 的 `/senzhi_platform/`，如果返回 404 会自动尝试标准 Maven WAR 的 `/senzhi-platform/`。统一 Web 上下文后，用 `-PSENZHI_BASE_URL=http://10.0.2.2:8080/senzhi-platform/` 覆盖即可。

6. 在任务详情或识图转观察中点击“获取当前 GPS”，授予定位权限。

当前网络配置允许课程本机 HTTP 联调。正式发布必须移除 `network_security_config.xml` 中的 `cleartextTrafficPermitted`，改用 HTTPS，并开启发布构建的代码混淆检查。
