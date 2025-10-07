#include <jni.h>
#include <android/log.h>
#include <vector>

#define LOG_TAG "EdgeProc"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" JNIEXPORT jstring JNICALL
Java_com_flam_edgeviewer_NativeBridge_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    LOGI("JNI ready");
    return env->NewStringUTF("JNI up");
}

extern "C" JNIEXPORT void JNICALL
Java_com_flam_edgeviewer_NativeBridge_processFrame(
        JNIEnv* env,
        jobject /* this */,
        jobject yBuffer,
        jint width,
        jint height) {
    // Placeholder: will add OpenCV processing later
    (void)env; (void)yBuffer; (void)width; (void)height;
}
