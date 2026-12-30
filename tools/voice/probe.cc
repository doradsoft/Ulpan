// Android's native bridge can only execute the translated ABIs in an app process.
#include <jni.h>
#define main compare_main
#include "compare.cc"
#undef main

extern "C" JNIEXPORT jint JNICALL
Java_games_ulpan_voiceprobe_Probe_compare(JNIEnv* env, jclass, jstring lib, jstring model,
                                         jstring fixtures, jstring output, jstring count) {
    jstring params[] = {lib, model, fixtures, output, count};
    char name[] = "compare";
    char* argv[7] = {name};
    for (int i = 0; i < 5; ++i) {
        argv[i + 1] = const_cast<char*>(env->GetStringUTFChars(params[i], nullptr));
    }
    int rc = compare_main(6, argv);
    for (int i = 0; i < 5; ++i) env->ReleaseStringUTFChars(params[i], argv[i + 1]);
    return rc;
}
