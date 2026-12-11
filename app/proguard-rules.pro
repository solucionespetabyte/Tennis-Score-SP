# Preserve line numbers for Play Console deobfuscation via bundled R8 mapping.txt
# while hiding original source filenames.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room reflects on the generated RoomDatabase implementation at runtime.
-keep class com.example.data.local.TennisDatabase_Impl {
    <init>();
}

# Strip verbose/debug/info logging in release DEX while retaining warnings and errors.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
