# Keep Room & Ink native bindings
-keep class androidx.ink.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
