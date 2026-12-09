-keep public class com.pp.gossiphub.MainActivity { *; }
-keep public class com.pp.gossiphub.OverlayService { *; }
-keep public class com.pp.gossiphub.GenericFileProvider { *; }
-keep,allowobfuscation class com.pp.gossiphub.RootMemWorker
-keepclassmembers class com.pp.gossiphub.RootMemWorker {
    public static void main(java.lang.String[]);
}
-allowaccessmodification
-repackageclasses 'p'
-dontwarn **
