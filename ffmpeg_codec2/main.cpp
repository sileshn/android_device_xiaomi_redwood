/*
 * Copyright (C) 2022 Michael Goffioul <michael.goffioul@gmail.com>
 * Copyright (C) 2025 KonstaKANG
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// redwood: HIDL service, based on ffmpeg_codec2's main-hidl.cpp. The framework
// uses either the HIDL or the AIDL Codec2 stores, and the QTI codecs here are
// HIDL, so this store has to be HIDL too to be seen at all.

#define LOG_TAG "android.hardware.media.c2@1.2-service-ffmpeg"

#include "C2FFMPEGComponentStore.h"

#include <android-base/logging.h>
#include <binder/ProcessState.h>
#include <codec2/hidl/1.2/ComponentStore.h>
#include <hidl/HidlTransportSupport.h>
#include <minijail.h>

using namespace ::android;
using namespace ::android::hardware::media::c2::V1_2;

// AOSP's default Codec2 service policy (prebuilt_etc
// "android.hardware.media.c2-default-seccomp_policy" in frameworks/av).
static constexpr char kBaseSeccompPolicyPath[] =
        "/vendor/etc/seccomp_policy/android.hardware.media.c2-default-seccomp_policy";

// Extra syscalls FFmpeg needs, from ffmpeg_codec2.
static constexpr char kExtSeccompPolicyPath[] =
        "/vendor/etc/seccomp_policy/android.hardware.media.c2-ffmpeg-extended-seccomp_policy";

// Must match the instance in the VINTF fragment and the framework compatibility matrix.
static constexpr char kServiceName[] = "ffmpeg";

int main() {
    LOG(DEBUG) << "android.hardware.media.c2@1.2-service-ffmpeg starting...";

    // Set up minijail to limit system calls.
    signal(SIGPIPE, SIG_IGN);
    SetUpMinijail(kBaseSeccompPolicyPath, kExtSeccompPolicyPath);

    ProcessState::self()->startThreadPool();
    // Extra threads may be needed to handle a stacked IPC sequence that
    // contains alternating binder and hwbinder calls. (See b/35283480.)
    hardware::configureRpcThreadpool(8, true /* callerWillJoin */);

    sp<IComponentStore> store =
            new utils::ComponentStore(std::make_shared<C2FFMPEGComponentStore>());
    if (store == nullptr) {
        LOG(ERROR) << "Cannot create Codec2's IComponentStore service.";
    } else if (store->registerAsService(kServiceName) != OK) {
        LOG(ERROR) << "Cannot register Codec2's IComponentStore service"
                      " with instance name \"" << kServiceName << "\".";
    } else {
        LOG(DEBUG) << "Codec2's IComponentStore service registered. "
                      "Instance name: \"" << kServiceName << "\".";
    }

    hardware::joinRpcThreadpool();
    return 0;
}
