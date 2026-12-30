# Add project specific ProGuard rules here.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Kotlinx Serialization
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class vn.edu.uit.nearby.data.remote.model.**$$serializer { *; }
-keepclassmembers class vn.edu.uit.nearby.data.remote.model.** {
    *** Companion;
}
-keepclasseswithmembers class vn.edu.uit.nearby.data.remote.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class vn.edu.uit.nearby.core.network.**$$serializer { *; }
-keepclassmembers class vn.edu.uit.nearby.core.network.** {
    *** Companion;
}
-keepclasseswithmembers class vn.edu.uit.nearby.core.network.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class vn.edu.uit.nearby.ui.navigation.**$$serializer { *; }
-keepclassmembers class vn.edu.uit.nearby.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class vn.edu.uit.nearby.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

