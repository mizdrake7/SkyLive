-keepattributes SourceFile,LineNumberTable

# Preserve custom View constructors & enums accessed dynamically or across configuration changes
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

-keepclassmembers enum com.skylive.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-dontwarn android.window.OnBackInvokedCallback
-dontwarn android.window.OnBackInvokedDispatcher
