# kotlinx.serialization (type-safe navigation routes and export)
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class ** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.onepercent.app.**$$serializer { *; }
-keepclassmembers class com.onepercent.app.** { *** Companion; }

# Firestore maps documents by reflection on these models
-keep class com.onepercent.app.data.remote.model.** { *; }
