#include <jni.h>
#include <android/log.h>
#include <vector>
#include <string>
#include <cstring>

#define LOG_TAG "EdgeProc"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

// OpenCV forward includes (optional if SDK provided)
#ifdef __has_include
#  if __has_include(<opencv2/core.hpp>)
#    include <opencv2/core.hpp>
#    include <opencv2/imgproc.hpp>
#    include <opencv2/imgcodecs.hpp>
#    define HAS_OPENCV 1
#  else
#    define HAS_OPENCV 0
#  endif
#else
#  define HAS_OPENCV 0
#endif

static std::string base64Encode(const std::vector<unsigned char>& data) {
    static const char table[] = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    std::string out;
    size_t i = 0;
    unsigned char a3[3];
    unsigned char a4[4];
    for (unsigned char c : data) {
        a3[i++] = c;
        if (i == 3) {
            a4[0] = (a3[0] & 0xfc) >> 2;
            a4[1] = ((a3[0] & 0x03) << 4) + ((a3[1] & 0xf0) >> 4);
            a4[2] = ((a3[1] & 0x0f) << 2) + ((a3[2] & 0xc0) >> 6);
            a4[3] = a3[2] & 0x3f;
            for (i = 0; i < 4; ++i) out.push_back(table[a4[i]]);
            i = 0;
        }
    }
    if (i) {
        for (size_t j = i; j < 3; ++j) a3[j] = '\0';
        a4[0] = (a3[0] & 0xfc) >> 2;
        a4[1] = ((a3[0] & 0x03) << 4) + ((a3[1] & 0xf0) >> 4);
        a4[2] = ((a3[1] & 0x0f) << 2) + ((a3[2] & 0xc0) >> 6);
        a4[3] = a3[2] & 0x3f;
        for (size_t j = 0; j < i + 1; ++j) out.push_back(table[a4[j]]);
        while (i++ < 3) out.push_back('=');
    }
    return out;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_flam_edgeviewer_NativeBridge_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    LOGI("JNI ready");
    return env->NewStringUTF("JNI up");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_flam_edgeviewer_NativeBridge_processFrameToBase64(
        JNIEnv* env,
        jobject /* this */,
        jobject yBuffer,
        jint width,
        jint height,
        jboolean applyCanny) {
#if HAS_OPENCV
    unsigned char* yData = reinterpret_cast<unsigned char*>(env->GetDirectBufferAddress(yBuffer));
    if (!yData) return env->NewStringUTF("");

    cv::Mat yMat(height, width, CV_8UC1, yData);
    cv::Mat processed;
    if (applyCanny) {
        cv::Canny(yMat, processed, 80.0, 160.0);
    } else {
        processed = yMat; // already grayscale from Y plane
    }
    std::vector<unsigned char> png;
    cv::imencode(".png", processed, png);
    std::string b64 = std::string("data:image/png;base64,") + base64Encode(png);
    return env->NewStringUTF(b64.c_str());
#else
    (void)yBuffer; (void)width; (void)height; (void)applyCanny;
    return env->NewStringUTF("");
#endif
}
