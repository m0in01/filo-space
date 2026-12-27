-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.foliospace.data.FolioDatabase { *; }
-keep class com.foliospace.data.FolioDatabase_Impl { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
