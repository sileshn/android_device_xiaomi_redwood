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

// redwood: audio-only store, limited to formats AOSP has no decoder for.

#define LOG_TAG "C2FFMPEGComponentStore"

#include "C2FFMPEGCommon.h"
#include "C2FFMPEGAudioDecodeComponent.h"
#include "C2FFMPEGAudioDecodeInterface.h"

#include "C2FFMPEGComponentStore.h"

namespace android {

// AAC, MP3, FLAC, Vorbis and Opus stay on the c2.android.* software decoders.
static const C2FFMPEGComponentInfo kFFMPEGAudioComponents[] = {
    { "c2.ffmpeg.ac3.decoder"     , MEDIA_MIMETYPE_AUDIO_AC3         , AV_CODEC_ID_AC3    },
    { "c2.ffmpeg.eac3.decoder"    , MEDIA_MIMETYPE_AUDIO_EAC3        , AV_CODEC_ID_EAC3   },
    // Dolby Atmos (JOC) streams: FFmpeg decodes the E-AC-3 core, the objects are dropped.
    { "c2.ffmpeg.eac3-joc.decoder", MEDIA_MIMETYPE_AUDIO_EAC3_JOC    , AV_CODEC_ID_EAC3   },
    // TrueHD: AOSP's MIME type, and the one Media3 based players ask for.
    { "c2.ffmpeg.truehd.decoder"  , MEDIA_MIMETYPE_AUDIO_DOLBY_TRUEHD, AV_CODEC_ID_TRUEHD },
    { "c2.ffmpeg.true-hd.decoder" , "audio/true-hd"                  , AV_CODEC_ID_TRUEHD },
    { "c2.ffmpeg.alac.decoder"    , MEDIA_MIMETYPE_AUDIO_ALAC        , AV_CODEC_ID_ALAC   },
    { "c2.ffmpeg.dts.decoder"     , MEDIA_MIMETYPE_AUDIO_DTS         , AV_CODEC_ID_DTS    },
    { "c2.ffmpeg.dts-hd.decoder"  , MEDIA_MIMETYPE_AUDIO_DTS_HD      , AV_CODEC_ID_DTS    },
};

static const size_t kNumAudioComponents =
    (sizeof(kFFMPEGAudioComponents) / sizeof(kFFMPEGAudioComponents[0]));

// None of these MIME types has another decoder on the device, so the rank only
// needs to be valid. 0x200 is the default rank of the c2.android.* software codecs.
static constexpr uint32_t kRank = 0x200;

C2FFMPEGComponentStore::C2FFMPEGComponentStore()
    : mReflectorHelper(std::make_shared<C2ReflectorHelper>()),
      mInterface(mReflectorHelper) {
}

C2FFMPEGComponentStore::~C2FFMPEGComponentStore() = default;

C2String C2FFMPEGComponentStore::getName() const {
    return "ffmpeg";
}

static const C2FFMPEGComponentInfo* findComponent(const C2String& name) {
    for (size_t i = 0; i < kNumAudioComponents; i++) {
        if (name == kFFMPEGAudioComponents[i].name) {
            return &kFFMPEGAudioComponents[i];
        }
    }
    return nullptr;
}

c2_status_t C2FFMPEGComponentStore::createComponent(
        C2String name,
        std::shared_ptr<C2Component>* const component) {
    ALOGD("createComponent: %s", name.c_str());
    const C2FFMPEGComponentInfo* info = findComponent(name);
    if (!info) {
        return C2_NOT_FOUND;
    }
    component->reset();
    *component = std::shared_ptr<C2Component>(
            new C2FFMPEGAudioDecodeComponent(
                    info, std::make_shared<C2FFMPEGAudioDecodeInterface>(info, mReflectorHelper)));
    return C2_OK;
}

c2_status_t C2FFMPEGComponentStore::createInterface(
        C2String name,
        std::shared_ptr<C2ComponentInterface>* const interface) {
    ALOGD("createInterface: %s", name.c_str());
    const C2FFMPEGComponentInfo* info = findComponent(name);
    if (!info) {
        ALOGE("createInterface: unknown component = %s", name.c_str());
        return C2_NOT_FOUND;
    }
    interface->reset();
    *interface = std::shared_ptr<C2ComponentInterface>(
            new SimpleInterface<C2FFMPEGAudioDecodeInterface>(
                    info->name, 0, std::make_shared<C2FFMPEGAudioDecodeInterface>(info, mReflectorHelper)));
    return C2_OK;
}

std::vector<std::shared_ptr<const C2Component::Traits>>
        C2FFMPEGComponentStore::listComponents() {
    std::vector<std::shared_ptr<const C2Component::Traits>> ret;
    for (size_t i = 0; i < kNumAudioComponents; i++) {
        auto traits = std::make_shared<C2Component::Traits>();
        traits->name = kFFMPEGAudioComponents[i].name;
        traits->domain = C2Component::DOMAIN_AUDIO;
        traits->kind = C2Component::KIND_DECODER;
        traits->mediaType = kFFMPEGAudioComponents[i].mediaType;
        traits->rank = kRank;
        ret.push_back(traits);
    }
    return ret;
}

c2_status_t C2FFMPEGComponentStore::copyBuffer(
        std::shared_ptr<C2GraphicBuffer> /* src */,
        std::shared_ptr<C2GraphicBuffer> /* dst */) {
    return C2_OMITTED;
}

c2_status_t C2FFMPEGComponentStore::query_sm(
        const std::vector<C2Param*>& stackParams,
        const std::vector<C2Param::Index>& heapParamIndices,
        std::vector<std::unique_ptr<C2Param>>* const heapParams) const {
    return mInterface.query(stackParams, heapParamIndices, C2_MAY_BLOCK, heapParams);
}

c2_status_t C2FFMPEGComponentStore::config_sm(
        const std::vector<C2Param*>& params,
        std::vector<std::unique_ptr<C2SettingResult>>* const failures) {
    return mInterface.config(params, C2_MAY_BLOCK, failures);
}

std::shared_ptr<C2ParamReflector> C2FFMPEGComponentStore::getParamReflector() const {
    return mReflectorHelper;
}

c2_status_t C2FFMPEGComponentStore::querySupportedParams_nb(
        std::vector<std::shared_ptr<C2ParamDescriptor>>* const params) const {
    return mInterface.querySupportedParams(params);
}

c2_status_t C2FFMPEGComponentStore::querySupportedValues_sm(
        std::vector<C2FieldSupportedValuesQuery>& fields) const {
    return mInterface.querySupportedValues(fields, C2_MAY_BLOCK);
}

} // namespace android
