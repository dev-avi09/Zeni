# Keep runtime-visible annotations used by Room, Kotlinx Serialization and Compose.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# Room and kotlinx.serialization generate their implementations at compile time,
# but keeping model members avoids accidental removal of fields used by backup JSON.
-keep class com.zeni.app.domain.model.** { *; }
-keep class com.zeni.app.backup.** { *; }

# Consumer rules from AndroidX/Compose/Room are applied automatically.
-dontwarn org.jetbrains.annotations.**
