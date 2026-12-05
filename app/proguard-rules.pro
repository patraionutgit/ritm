# kotlinx.serialization: keep the generated serializers of our @Serializable classes (the habits JSON file).
-keepclassmembers @kotlinx.serialization.Serializable class app.ritm.habits.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.ritm.habits.**$$serializer { *; }
