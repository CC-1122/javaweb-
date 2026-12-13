package com.senzhi.common.annotation;

import java.lang.annotation.*;

/**
 * 角色权限注解 —— 标记 Controller 方法需要哪些角色
 * 用法示例：
 *   @RequireRole({"ADMIN", "SUPER_ADMIN"})
 *   @RequireRole({"EXPERT"})
 *
 * <p>解决的问题：把“哪个接口允许哪些角色访问”从 Controller 里散落的 if 判断
 * 收敛成一处声明式元数据，避免每个方法重复写权限判断代码。</p>
 *
 * <p>链路位置：请求 → WebSecurityFilter → AuthFilter → DispatcherServlet
 * → AuthInterceptor#preHandle（读取本注解）→ Controller 方法。
 * 注解本身不会生效，必须由 AuthInterceptor 反射读取后才有权限语义；
 * 若 AuthInterceptor 未注册（spring-mvc.xml 未配置），本注解等于无效标注。</p>
 *
 * <p>配置来源：纯代码注解，不读取 web.xml / spring-mvc.xml；
 * value() 中的角色码对应数据库 sys_role.role_code，由 AuthInterceptor 实时查询比对。</p>
 *
 * @author 森知团队
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    /** 允许的角色 code 列表（OR 关系） */
    /**
     * 允许访问的角色 code 列表，多个角色之间是 OR 关系（命中任意一个即放行）。
     *
     * <p>留空表示“只要求登录”，不限制具体角色；AuthInterceptor 遇到空数组时
     * 不做角色匹配，登录用户直接通过。</p>
     *
     * @return 角色 code 数组，例如 {"ADMIN", "EXPERT"}；默认空数组
     */
    String[] value() default {};

    /**
     * 数据范围：
     *   SELF     只看自己的
     *   ORG      看本单位的
     *   ALL      全系统（SUPER_ADMIN）
     *
     * <p>由业务层（Service/Mapper）在拼接查询条件时使用，AuthInterceptor 只负责
     * 角色校验，不做数据范围过滤。</p>
     *
     * @return 当前接口期望的数据可见范围，默认 ORG（本单位）
     */
    DataScope scope() default DataScope.ORG;

    /**
     * 数据可见范围枚举。
     *
     * <p>SELF 仅本人数据；ORG 本单位数据；ALL 全系统数据（通常对应 SUPER_ADMIN）。
     * 作为 scope() 的取值类型，供业务层决定 SQL 的 where 条件范围。</p>
     */
    enum DataScope { SELF, ORG, ALL }
}
