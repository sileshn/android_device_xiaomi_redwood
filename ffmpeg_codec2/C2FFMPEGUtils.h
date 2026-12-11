/*
 * SPDX-FileCopyrightText: 2017 The Android-x86 Open Source Project
 * SPDX-FileCopyrightText: 2026 Silesh K Nair
 * SPDX-License-Identifier: Apache-2.0
 */

// Trimmed-down ffmpeg_utils from ffmpeg_codec2: audio decoding only, so no
// libavformat or libswscale.

#ifndef C2_FFMPEG_UTILS_H
#define C2_FFMPEG_UTILS_H

#include <utils/Errors.h>

extern "C" {
#include "libavcodec/avcodec.h"
#include "libavutil/channel_layout.h"
#include "libavutil/opt.h"
#include "libavutil/samplefmt.h"
#include "libswresample/swresample.h"
}

namespace android {

// Reference counted: the first call routes FFmpeg's log output to logcat.
status_t initFFmpeg();
void deInitFFmpeg();

}  // namespace android

#endif  // C2_FFMPEG_UTILS_H
