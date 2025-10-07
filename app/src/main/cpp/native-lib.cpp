#include <jni.h>
#include <android/log.h>
#include <vector>
#include <string>
#include <cstring>

#define LOG_TAG "EdgeProc"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

#ifdef __has_include
#  if __has_include(<opencv2/core.hpp>)
#    include <opencv2/core.hpp>
#    include <opencv2/imgproc.hpp>
#    define HAS_OPENCV 1
#  else
#    define HAS_OPENCV 0
#  endif
#else
#  define HAS_OPENCV 0
#endif

extern "C" JNIEXPORT void JNICALL
Java_com_flam_edgeviewer_NativeBridge_processFrameToRgbaInto(
        JNIEnv* env,
        jobject /* this */,
        jobject yBuffer,
        jint width,
        jint height,
        jboolean applyCanny,
        jobject outRgba) {
    unsigned char* yData = reinterpret_cast<unsigned char*>(env->GetDirectBufferAddress(yBuffer));
    unsigned char* outData = reinterpret_cast<unsigned char*>(env->GetDirectBufferAddress(outRgba));
    if (!yData || !outData) return;
#if HAS_OPENCV
    cv::Mat yMat(height, width, CV_8UC1, yData);
    cv::Mat gray;
    if (applyCanny) {
        cv::Canny(yMat, gray, 80.0, 160.0);
    } else {
        gray = yMat;
    }
    cv::Mat rgba;
    cv::cvtColor(gray, rgba, cv::COLOR_GRAY2RGBA);
    std::memcpy(outData, rgba.data, static_cast<size_t>(width) * static_cast<size_t>(height) * 4);
#else
    // Fallback: expand Y to RGBA
    size_t n = static_cast<size_t>(width) * static_cast<size_t>(height);
    for (size_t i = 0; i < n; ++i) {
        unsigned char v = yData[i];
        outData[4*i+0] = v;
        outData[4*i+1] = v;
        outData[4*i+2] = v;
        outData[4*i+3] = 255;
    }
#endif
}
