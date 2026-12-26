package io.papermc.paper.configuration.docs;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a setting or section whose comment is always shown in the exported documentation as a callout,
 * rather than only on demand.
 *
 * <p>Only affects the {@link ConfigDocsExporter export}</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DocsCallout {

    Severity value() default Severity.DEFAULT;

    enum Severity {
        DEFAULT,
        WARNING,
        DANGER
    }
}
