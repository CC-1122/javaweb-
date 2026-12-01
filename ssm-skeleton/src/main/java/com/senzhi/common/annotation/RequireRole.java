package com.senzhi.common.annotation;

import java.lang.annotation.*;

/**
 * 角色权限注解 —— 标记 Controller 方法需要哪些角色
 * 用法示例：
 *   @RequireRole({"ADMIN", "SUPER_ADMIN"})
 *   @RequireRole({"EXPERT"})
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    /** 允许的角色 code 列表（OR 关系） */
    String[] value() default {};

    /**
     * 数据范围：
     *   SELF     只看自己的
     *   ORG      看本单位的
     *   ALL      全系统（SUPER_ADMIN）
     */
    DataScope scope() default DataScope.ORG;

    enum DataScope { SELF, ORG, ALL }
}
