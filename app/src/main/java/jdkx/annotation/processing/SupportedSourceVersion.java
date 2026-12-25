package jdkx.annotation.processing;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import jdkx.lang.model.SourceVersion;

/**
 * Compatibility annotation for the ported {@code jdkx.lang.model} visitors.
 */
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface SupportedSourceVersion {
  SourceVersion value();
}
