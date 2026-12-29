# Liquid Glass optical shader

Source: https://github.com/QWEA0/Liquid-Glass-Android
Revision: 16afe4d8b5d08a370d3f8c50b08d7f5c6eb5da4d
File: liquidglass/src/main/java/com/example/liquidglass/GlassLensRenderer.kt
License: MIT (full upstream notice in LICENSE).

GlassShader.java adapts LENS_AGSL to a Java string. GlassOptics supplies uniforms
and a shared, bounded backdrop for MargyT's existing Android Views. The original
Kotlin library, Compose, native libraries and Android resources are not bundled.

## Android tab lens

The Android tab lens also uses [Liquid Glass on Android Views v2.0.10](https://github.com/JosephMontfort/Liquid-Glass-on-Android-Views/tree/a44972cf649dd8fae7fb819afcaa088405b20399), released under the same MIT license in LICENSE. Both upstream projects provide the same copyright notice.

TabLens.java adapts the AGSL from GlassLensRenderer.kt to the tab strip's premultiplied content and velocity-dependent shape. GlassMotion.java ports the analytical spring from LiquidDampedSpringPhysics.kt and adapts the stretching and compression from LiquidGlassTabBar.kt. MargyT retains its own tab views and input handling.
