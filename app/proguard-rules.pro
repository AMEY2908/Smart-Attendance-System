# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# Gson binds the API payloads by their wire names.
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class com.example.smartattendance.data.network.**Dto { *; }
-keep class com.example.smartattendance.data.network.**Request { *; }
-keep class com.example.smartattendance.data.network.**Response { *; }
-keep interface com.example.smartattendance.data.network.ApiService { *; }

# Phase 7 request/response types use Gson wire names, including snake_case keys.
-keep class com.example.smartattendance.data.network.* { *; }
