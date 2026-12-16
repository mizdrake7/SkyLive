# SkyLive R8 Minification & Shrink Keep Rules (Android SDK pure-Java)
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep class com.skylive.app.MainActivity { *; }
-keep class com.skylive.app.LocationHelper { *; }
-keep class com.skylive.app.SkyDialogs { *; }
-keep class com.skylive.app.SkyViewHelpers { *; }
-keep class com.skylive.app.tabs.** { *; }
-keep class com.skylive.app.model.** { *; }
-keep class com.skylive.app.data.** { *; }
-keep class com.skylive.app.ui.** { *; }

# Preserve custom View constructors & enums accessed dynamically or across configuration changes
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-dontwarn android.window.OnBackInvokedCallback
-dontwarn android.window.OnBackInvokedDispatcher
