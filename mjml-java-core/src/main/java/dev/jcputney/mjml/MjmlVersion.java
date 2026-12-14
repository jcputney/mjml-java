
package dev.jcputney.mjml;

/** Selects the upstream MJML rendering rules independently of the Java library version. */
public enum MjmlVersion {
  /** Compatibility with the MJML 4 output used by mjml-java 1.x. */
  V4,
  /** MJML 5 rendering rules, the default since mjml-java 2.0. */
  V5
}
