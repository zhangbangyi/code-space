package com.zby.common.annotation;

import java.lang.annotation.*;

/**
 * @author wuyanzhu
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {
    // 操作模块，如 "文章"
    String title() default "";

    // 操作描述，如 "发布文章"
    String value() default "";

    // 业务类型，如 "ARTICLE"
    String businessType() default "";
}
