package com.scholarreviewagent.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 业务方法标识注解
 *
 * <p>仅用于标识 Controller 直接调用的服务实现方法，不承担任何运行时行为</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.SOURCE)
public @interface BusinessMethod {
}
