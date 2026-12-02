# JNI entry points live on LlamaNative; keep its names for RegisterNatives/JNI lookup.
-keep class io.github.naumanbutt2002.offlineassistant.llm.internal.LlamaNative { *; }
# Native code calls onProgress through JNI (GetMethodID), which R8 cannot see.
-keep interface io.github.naumanbutt2002.offlineassistant.llm.internal.LoadProgressListener { void onProgress(float); }
-keepclassmembers class * implements io.github.naumanbutt2002.offlineassistant.llm.internal.LoadProgressListener { void onProgress(float); }
