# Firebase, kotlinx.serialization 1.9, SQLDelight 2.1 và Jetpack Compose đã đóng gói sẵn
# consumer ProGuard rules bên trong AAR/JAR. Giữ file này tối giản theo YAGNI và chỉ bổ sung
# khi smoke test bản release phát hiện thiếu rule thực tế.

# Giữ số dòng và tên file rút gọn để Firebase Crashlytics giải mã stack trace (cùng mapping.txt).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
