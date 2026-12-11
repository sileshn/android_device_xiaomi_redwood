/*
 * SPDX-FileCopyrightText: 2017 The Android-x86 Open Source Project
 * SPDX-FileCopyrightText: 2026 Silesh K Nair
 * SPDX-License-Identifier: Apache-2.0
 */

#define LOG_TAG "C2FFMPEGUtils"

#include <log/log.h>
#include <cstring>
#include <mutex>

#include "C2FFMPEGUtils.h"

namespace android {

static std::mutex sInitMutex;
static int sRefCount = 0;

static void logCallback(void* ptr, int level, const char* fmt, va_list vl) {
    if (level > av_log_get_level()) {
        return;
    }

    static thread_local int printPrefix = 1;
    char line[1024];
    av_log_format_line(ptr, level, fmt, vl, line, sizeof(line), &printPrefix);

    // FFmpeg messages end with '\n', logcat adds its own.
    size_t len = strlen(line);
    if (len > 0 && line[len - 1] == '\n') {
        line[len - 1] = '\0';
    }
    if (line[0] == '\0') {
        return;
    }

    if (level <= AV_LOG_ERROR) {
        ALOGE("%s", line);
    } else if (level <= AV_LOG_WARNING) {
        ALOGW("%s", line);
    } else {
        ALOGI("%s", line);
    }
}

status_t initFFmpeg() {
    std::lock_guard<std::mutex> lock(sInitMutex);
    if (sRefCount++ == 0) {
        av_log_set_level(AV_LOG_WARNING);
        av_log_set_callback(logCallback);
        ALOGI("FFmpeg initialized: %s", av_version_info());
    }
    return OK;
}

void deInitFFmpeg() {
    std::lock_guard<std::mutex> lock(sInitMutex);
    if (sRefCount > 0) {
        sRefCount--;
    }
}

}  // namespace android
