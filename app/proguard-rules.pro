# Keep Gson model fields used for project settings.
-keep class com.androidide.core.** { *; }
-keep class com.androidide.project.** { *; }

# Sora editor requires keeping its native/annotation-driven components.
-keep class io.github.rosemoe.sora.** { *; }
