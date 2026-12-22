package io.hatchlane.http.domainrouting;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Restricts a Spring MVC handler to a fixed host pattern or an optional dynamic resolver. */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface HttpHostMapping {
    String value() default "";

    /** Resolve the host on each request using a {@link DynamicHostResolver} bean. */
    boolean dynamic() default false;
}
