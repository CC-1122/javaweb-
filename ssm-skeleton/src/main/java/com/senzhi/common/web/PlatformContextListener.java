package com.senzhi.common.web;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.io.InputStream;
import java.util.Properties;

/** application 作用域中的非敏感公共配置。 */
public class PlatformContextListener implements ServletContextListener {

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

    @Override
    public void contextDestroyed(ServletContextEvent event) {
    }
}
