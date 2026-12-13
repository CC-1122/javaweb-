package com.senzhi.common.web;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.io.InputStream;
import java.util.Properties;

/** application 作用域中的非敏感公共配置。 */
/**
 * application 作用域中的非敏感公共配置。
 *
 * <p>解决的问题：平台名称、默认分页大小、上传上限、地图瓦片地址这类“全局只读常量”，
 * 若写死在 JSP 或各个 Controller 里就改一处要动一片；放进 ServletContext 后
 * 全站（含 JSP 的 EL 表达式）都能直接读取。</p>
 *
 * <p>链路位置：Web 应用启动时由 Servlet 容器回调 contextInitialized，
 * 早于任何一次请求；之后的 Filter / Interceptor / Controller / 原生 Servlet 均可读取，
 * 关闭或重部署时回调 contextDestroyed。</p>
 *
 * <p>配置来源：web.xml 的 &lt;listener&gt; 声明（不声明则不生效）；
 * 地图相关配置读取 classpath 下的 map.properties，缺失时使用空默认值不阻塞启动。
 * 注意这里只放<b>非敏感</b>信息，数据库密码之类不得写入 ServletContext。</p>
 *
 * @author 森知团队
 */
public class PlatformContextListener implements ServletContextListener {

    /**
     * 应用启动回调：把平台常量与地图瓦片配置写入 application 作用域。
     *
     * <p>步骤：① 写入平台名称、默认分页大小、上传大小上限；
     * ② 从 classpath 读取 map.properties 并按 key 写入地图相关属性。
     * map.properties 不存在或读取失败只记容器日志、写空串，不影响应用启动。</p>
     *
     * @param event 容器事件，用于取出 ServletContext
     */
    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        context.setAttribute("PLATFORM_NAME", "森知平台");
        context.setAttribute("DEFAULT_PAGE_SIZE", 10);
        context.setAttribute("UPLOAD_MAX_MB", 50);

        Properties mapProps = new Properties();
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("map.properties")) {
            if (input != null) {
                mapProps.load(input);
            }
        } catch (Exception e) {
            context.log("读取 map.properties 失败，地图将使用默认配置", e);
        }

        context.setAttribute("MAP_TILE_URL",
                mapProps.getProperty("map.tile.url", ""));
        context.setAttribute("MAP_TILE_SUBDOMAINS",
                mapProps.getProperty("map.tile.subdomains", ""));
        context.setAttribute("MAP_TILE_MIN_ZOOM",
                mapProps.getProperty("map.tile.minZoom", ""));
        context.setAttribute("MAP_TILE_MAX_ZOOM",
                mapProps.getProperty("map.tile.maxZoom", ""));
        context.setAttribute("MAP_TILE_ATTRIBUTION",
                mapProps.getProperty("map.tile.attribution", ""));
        context.setAttribute("MAP_COORD_SYSTEM",
                mapProps.getProperty("map.coord.system", ""));
        context.setAttribute("MAP_TILE_DETECT_RETINA",
                mapProps.getProperty("map.tile.detectRetina", ""));
    }

    /**
     * 应用关闭回调。写入的都是字符串常量，无需释放资源，留空实现即可。
     *
     * @param event 容器事件
     */
    @Override
    public void contextDestroyed(ServletContextEvent event) {
    }
}
