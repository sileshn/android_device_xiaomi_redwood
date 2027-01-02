#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

DEVICE_PATH := device/xiaomi/redwood

BOARD_VENDOR := xiaomi

# A/B
AB_OTA_PARTITIONS += \
    boot \
    dtbo \
    odm \
    product \
    system \
    system_ext \
    vbmeta \
    vbmeta_system \
    vendor \
    vendor_dlkm \
    vendor_boot

# Architecture
TARGET_ARCH := arm64
TARGET_ARCH_VARIANT := armv8-2a-dotprod
TARGET_CPU_ABI := arm64-v8a
TARGET_CPU_VARIANT := cortex-a76

TARGET_2ND_ARCH := arm
TARGET_2ND_ARCH_VARIANT := armv8-2a
TARGET_2ND_CPU_ABI := armeabi-v7a
TARGET_2ND_CPU_ABI2 := armeabi
TARGET_2ND_CPU_VARIANT := cortex-a76

# ART
ART_BUILD_TARGET_NDEBUG := true
ART_BUILD_TARGET_DEBUG := false
ART_BUILD_HOST_NDEBUG := true
ART_BUILD_HOST_DEBUG := false

# Assert
TARGET_OTA_ASSERT_DEVICE := redwood|redwoodin

# Audio
AUDIO_FEATURE_ENABLED_DLKM := true
AUDIO_FEATURE_ENABLED_EXTENDED_COMPRESS_FORMAT := true
AUDIO_FEATURE_ENABLED_GEF_SUPPORT := true
AUDIO_FEATURE_ENABLED_GKI := true
AUDIO_FEATURE_ENABLED_INSTANCE_ID := true
AUDIO_FEATURE_ENABLED_PROXY_DEVICE := true
AUDIO_FEATURE_ENABLED_SSR := true
AUDIO_FEATURE_ENABLED_SVA_MULTI_STAGE := true
BOARD_SUPPORTS_OPENSOURCE_STHAL := true
BOARD_SUPPORTS_SOUND_TRIGGER := true
BOARD_USES_ALSA_AUDIO := true

# Bluetooth
BOARD_BLUETOOTH_BDROID_BUILDCFG_INCLUDE_DIR := $(DEVICE_PATH)/bluetooth/include

# Board
TARGET_BOOTLOADER_BOARD_NAME := redwood

# Bootloader
TARGET_NO_BOOTLOADER := true

# Display
TARGET_SCREEN_DENSITY ?= 440

# Filesystem
TARGET_FS_CONFIG_GEN := $(DEVICE_PATH)/configs/config.fs

# GPS
BOARD_VENDOR_QCOM_GPS_LOC_API_HARDWARE := default

# HIDL
DEVICE_MATRIX_FILE += hardware/qcom-caf/common/compatibility_matrix.xml

DEVICE_FRAMEWORK_COMPATIBILITY_MATRIX_FILE += \
    $(DEVICE_PATH)/hidl/framework_compatibility_matrix.xml \
    hardware/qcom-caf/common/vendor_framework_compatibility_matrix.xml \
    hardware/xiaomi/vintf/xiaomi_framework_compatibility_matrix.xml

DEVICE_MANIFEST_FILE += \
    $(DEVICE_PATH)/hidl/manifest_lahaina.xml \
    $(DEVICE_PATH)/hidl/manifest_xiaomi.xml \
    $(if $(TARGET_NFC_SUPPORTED_SKUS),$(DEVICE_PATH)/hidl/manifest_no_nfc.xml,)

ifneq ($(TARGET_NFC_SUPPORTED_SKUS),)
ODM_MANIFEST_SKUS += $(TARGET_NFC_SUPPORTED_SKUS)
$(foreach nfc_sku, $(call to-upper, $(TARGET_NFC_SUPPORTED_SKUS)), \
    $(eval ODM_MANIFEST_$(nfc_sku)_FILES += $(DEVICE_PATH)/hidl/manifest_nfc.xml))
endif

# HWUI
HWUI_COMPILE_FOR_PERF := true

# Kernel
BOARD_KERNEL_BASE := 0x00000000
BOARD_KERNEL_IMAGE_NAME := Image
BOARD_KERNEL_PAGESIZE := 4096
BOARD_KERNEL_SEPARATED_DTBO := true

BOARD_BOOT_HEADER_VERSION := 3
BOARD_INCLUDE_DTB_IN_BOOTIMG := true
BOARD_MKBOOTIMG_ARGS += --header_version $(BOARD_BOOT_HEADER_VERSION)

# Kernel to build: 5.4 (the msm-5.4 tree, default) or 6.18 (Suvkernel).
# Export REDWOOD_KERNEL before lunch to pick one.
ifeq ($(strip $(REDWOOD_KERNEL)),)
REDWOOD_KERNEL := 5.4
endif
ifeq ($(filter 5.4 6.18,$(REDWOOD_KERNEL)),)
$(error REDWOOD_KERNEL must be 5.4 or 6.18, not "$(REDWOOD_KERNEL)")
endif

# Built-in root (KernelSU, SUSFS, NoMount, and VPNHide on 5.4): on unless
# TARGET_USES_ROOT_KERNELSU=false is exported before lunch.
ifeq ($(strip $(TARGET_USES_ROOT_KERNELSU)),)
TARGET_USES_ROOT_KERNELSU := true
endif
ifeq ($(filter true false,$(TARGET_USES_ROOT_KERNELSU)),)
$(error TARGET_USES_ROOT_KERNELSU must be true or false, not "$(TARGET_USES_ROOT_KERNELSU)")
endif
ifeq ($(TARGET_USES_ROOT_KERNELSU),true)
REDWOOD_ROOT_CONFIG := root
else
REDWOOD_ROOT_CONFIG := noroot
endif

BOARD_KERNEL_CMDLINE += \
    androidboot.hardware=qcom \
    androidboot.init_fatal_reboot_target=recovery \
    androidboot.usbcontroller=a600000.dwc3 \
    cgroup.memory=nokmem,nosocket \
    iptable_raw.raw_before_defrag=1 \
    ip6table_raw.raw_before_defrag=1 \
    kpti=off \
    service_locator.enable=1

ifeq ($(REDWOOD_KERNEL),5.4)
TARGET_KERNEL_ADDITIONAL_FLAGS := TARGET_PRODUCT=$(PRODUCT_DEVICE)
TARGET_KERNEL_CLANG_VERSION := r563880c
TARGET_KERNEL_SOURCE := kernel/xiaomi/redwood
TARGET_KERNEL_CONFIG := vendor/lahaina-qgki_defconfig vendor/debugfs.config vendor/xiaomi_QGKI.config
TARGET_KERNEL_CONFIG += vendor/redwood_QGKI.config
TARGET_KERNEL_CONFIG += vendor/redwood_$(REDWOOD_ROOT_CONFIG)_QGKI.config

BOARD_KERNEL_CMDLINE += \
    loop.max_part=7 \
    pcie_ports=compat \
    swiotlb=noforce

# Kernel modules
BOOT_KERNEL_MODULES := \
    focaltech_touch.ko \
    goodix_core.ko \
    xiaomi_touch.ko

BOARD_VENDOR_RAMDISK_RECOVERY_KERNEL_MODULES_LOAD := $(BOOT_KERNEL_MODULES)
else
# Suvkernel: Linux 6.18 (ACK android17-6.18) with Qualcomm's lahaina
# platform. Clang r596125 is what android17-6.18 is built with, and Rust has
# to be there when the kernel is configured: without it Kconfig drops
# CONFIG_RUST, and ashmem and the Rust Binder go with it.
TARGET_KERNEL_SOURCE := kernel/xiaomi/redwood-6.18
TARGET_KERNEL_CONFIG := gki_defconfig vendor/redwood.config
TARGET_KERNEL_CONFIG += vendor/redwood-$(REDWOOD_ROOT_CONFIG).config
TARGET_KERNEL_CLANG_VERSION := r596125
# The libclang of r596125 (LLVM 22) makes bindgen emit forward declared
# structs as opaque records, so vendor/lineage probes for another one on every
# build and picks r584948b's. Use that one directly; if it's missing, the
# probe still runs.
REDWOOD_KERNEL_LIBCLANG := prebuilts/clang/host/linux-x86/clang-r584948b/lib
ifneq ($(wildcard $(REDWOOD_KERNEL_LIBCLANG)/libclang.so*),)
TARGET_KERNEL_LIBCLANG_PATH := $(abspath $(REDWOOD_KERNEL_LIBCLANG))
endif
TARGET_KERNEL_CLANG_AUTOFDO_PROFILE := none
TARGET_KERNEL_NO_GCC := true
TARGET_KERNEL_ADDITIONAL_FLAGS := LOCALVERSION=

# The vendor userspace was built against the 5.4 UAPI, so the HALs built
# here keep using its headers rather than the 6.18 ones
TARGET_KERNEL_HEADERS_SOURCE := $(DEVICE_PATH)/kernel-headers

# Suvkernel's out-of-tree vendor modules (vendored under vendor/modules in the
# 6.18 kernel repo), built by its own bringup scripts
TARGET_KERNEL_EXT_MODULE_ROOT := $(DEVICE_PATH)/kernel
TARGET_KERNEL_EXT_MODULES := modules-6.18

# The SoC dtb is the one the Suvkernel prebuilts ship; redwood's overlay is
# built from vendor/devicetrees in the 6.18 kernel repo
BOARD_PREBUILT_DTBIMAGE_DIR := $(DEVICE_PATH)/prebuilts/dtb
BOARD_CUSTOM_DTBOIMG_MK := $(DEVICE_PATH)/kernel/dtbo.mk

# The kernel's own bootargs (yupik.dtsi) already set swiotlb=0,
# loop.max_part=7 and pcie_ports=compat
BOARD_KERNEL_CMDLINE += \
    androidboot.memcg=1 \
    msm_rtb.filter=0x237

# 6.18 turns unused clocks and power domains off before the display driver
# takes over the bootloader's splash, which kills the panel
BOARD_KERNEL_CMDLINE += clk_ignore_unused pd_ignore_unused

# The kernel ships the Rust Binder module; keep the SMMU in strict mode
BOARD_KERNEL_CMDLINE += binder.impl=rust iommu.strict=1

# Give deferred probes 30 s after the last driver registers, then sync the
# suppliers whose consumers never get a driver here (the unused eMMC host,
# the FM radio). Otherwise the interconnects keep their boot-time votes and
# the SoC never reaches AOSS, CX or DDR sleep.
BOARD_KERNEL_CMDLINE += deferred_probe_timeout=30 fw_devlink.sync_state=timeout

# 6.18 checks netlink messages against allowxperm rules the vendor policy
# doesn't have; fall back to nlmsg_read/nlmsg_write for those
BOARD_KERNEL_CMDLINE += redwood.nlmsg_legacy

# Turn a soft or hard CPU lockup into a panic, and a panic into a reboot
# after 5 seconds, instead of a frozen phone that needs the power key
BOARD_KERNEL_CMDLINE += softlockup_panic=1 nmi_watchdog=panic panic=5

# Kernel modules: every module Suvkernel ships goes in the vendor ramdisk,
# and first stage init loads them in its order
BOOT_KERNEL_MODULES := $(strip $(shell cat $(TARGET_KERNEL_SOURCE)/redwood/modules.list))
BOARD_VENDOR_RAMDISK_KERNEL_MODULES_LOAD := $(strip $(shell cat $(TARGET_KERNEL_SOURCE)/redwood/modules.load))
BOARD_RAMDISK_USE_LZ4 := true
endif

# Partitions
BOARD_FLASH_BLOCK_SIZE := 262144 # (BOARD_KERNEL_PAGESIZE * 64)
BOARD_BOOTIMAGE_PARTITION_SIZE := 201326592
BOARD_DTBOIMG_PARTITION_SIZE := 25165824
BOARD_SUPER_PARTITION_SIZE := 9126805504
BOARD_USERDATAIMAGE_PARTITION_SIZE := 113254576128
BOARD_VENDOR_BOOTIMAGE_PARTITION_SIZE := 100663296
BOARD_USES_METADATA_PARTITION := true

BOARD_SUPER_PARTITION_GROUPS := qti_dynamic_partitions
BOARD_QTI_DYNAMIC_PARTITIONS_PARTITION_LIST := odm product system system_ext vendor vendor_dlkm
BOARD_QTI_DYNAMIC_PARTITIONS_SIZE := 9122611200 # BOARD_SUPER_PARTITION_SIZE - 4MB

BOARD_ODMIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_VENDOR_DLKMIMAGE_FILE_SYSTEM_TYPE := ext4

-include vendor/lineage/config/BoardConfigReservedSize.mk
BOARD_SYSTEM_EXTIMAGE_PARTITION_RESERVED_SIZE := 104857600
BOARD_VENDORIMAGE_PARTITION_RESERVED_SIZE := 104857600

TARGET_COPY_OUT_PRODUCT := product
TARGET_COPY_OUT_ODM := odm
TARGET_COPY_OUT_SYSTEM_EXT := system_ext
TARGET_COPY_OUT_VENDOR := vendor
TARGET_COPY_OUT_VENDOR_DLKM := vendor_dlkm

# Platform
TARGET_BOARD_PLATFORM := lahaina

# Properties
TARGET_ODM_PROP += $(DEVICE_PATH)/configs/props/odm.prop
TARGET_PRODUCT_PROP += $(DEVICE_PATH)/configs/props/product.prop
TARGET_SYSTEM_PROP += $(DEVICE_PATH)/configs/props/system.prop
TARGET_SYSTEM_EXT_PROP += $(DEVICE_PATH)/configs/props/system_ext.prop
TARGET_VENDOR_PROP += $(DEVICE_PATH)/configs/props/vendor.prop

# QCOM
BOARD_USES_QCOM_HARDWARE := true

# Recovery
BOARD_MOVE_RECOVERY_RESOURCES_TO_VENDOR_BOOT := true
TARGET_RECOVERY_FSTAB := $(DEVICE_PATH)/rootdir/etc/fstab.qcom
TARGET_RECOVERY_PIXEL_FORMAT := RGBX_8888

# The recovery in vendor_boot: lineage, the ROM's own, unless
# REDWOOD_RECOVERY=twrp or skyward is exported before lunch. Those two are
# prebuilt, see update.sh in prebuilts/twrp and prebuilts/skyward.
REDWOOD_RECOVERY := $(strip $(REDWOOD_RECOVERY))
ifeq ($(REDWOOD_RECOVERY),)
REDWOOD_RECOVERY := lineage
endif
ifeq ($(filter lineage twrp skyward,$(REDWOOD_RECOVERY)),)
$(error REDWOOD_RECOVERY must be lineage, twrp or skyward, not "$(REDWOOD_RECOVERY)")
endif
ifneq ($(REDWOOD_RECOVERY),lineage)
ifeq ($(shell grep -c BOARD_VENDOR_BOOT_RECOVERY_COMMAND build/make/core/Makefile),0)
$(error REDWOOD_RECOVERY=$(REDWOOD_RECOVERY) needs a commit in build/make, see the README)
endif
REDWOOD_RECOVERY_PATH := $(DEVICE_PATH)/prebuilts/$(REDWOOD_RECOVERY)
BOARD_VENDOR_BOOT_RECOVERY_COMMAND := XZ=prebuilts/build-tools/path/linux-x86/xz \
    prebuilts/build-tools/path/linux-x86/python3
endif
ifeq ($(REDWOOD_RECOVERY),twrp)
BOARD_VENDOR_BOOT_RECOVERY_COMMAND += $(REDWOOD_RECOVERY_PATH)/mktwrp.py \
    --ramdisk $(REDWOOD_RECOVERY_PATH)/vendor_ramdisk.cpio.xz --stage
BOARD_VENDOR_BOOT_RECOVERY_DEPS := $(REDWOOD_RECOVERY_PATH)/mktwrp.py \
    $(REDWOOD_RECOVERY_PATH)/vendor_ramdisk.cpio.xz
endif
ifeq ($(REDWOOD_RECOVERY),skyward)
BOARD_VENDOR_BOOT_RECOVERY_COMMAND += $(REDWOOD_RECOVERY_PATH)/mkskyward.py \
    --files $(REDWOOD_RECOVERY_PATH)/skyward.cpio.xz
BOARD_VENDOR_BOOT_RECOVERY_DEPS := $(REDWOOD_RECOVERY_PATH)/mkskyward.py \
    $(REDWOOD_RECOVERY_PATH)/skyward.cpio.xz
endif

TARGET_USERIMAGES_USE_EXT4 := true
TARGET_USERIMAGES_USE_F2FS := true

# RIL
ENABLE_VENDOR_RIL_SERVICE := true

# Security patch level
BOOT_SECURITY_PATCH := $(PLATFORM_SECURITY_PATCH)
VENDOR_SECURITY_PATCH := $(BOOT_SECURITY_PATCH)

# Sepolicy
include device/lineage/sepolicy/libion/sepolicy.mk
include device/lineage/sepolicy/libperfmgr/sepolicy.mk
include device/qcom/sepolicy_vndr/SEPolicy.mk
include hardware/xiaomi/sepolicy/qti/SEPolicy.mk

SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += $(DEVICE_PATH)/sepolicy/private
SYSTEM_EXT_PUBLIC_SEPOLICY_DIRS += $(DEVICE_PATH)/sepolicy/public
BOARD_VENDOR_SEPOLICY_DIRS += $(DEVICE_PATH)/sepolicy/vendor

ifneq ($(wildcard system/sepolicy/private/platform_app_36.te),)
BOARD_SEPOLICY_M4DEFS += miui_camera_platform_domain=platform_app_36
else
BOARD_SEPOLICY_M4DEFS += miui_camera_platform_domain=platform_app
endif

# SurfaceFlinger
TARGET_USE_AOSP_SURFACEFLINGER := true

# Verified Boot
BOARD_AVB_ENABLE := true
BOARD_AVB_MAKE_VBMETA_IMAGE_ARGS += --flags 3
BOARD_AVB_VBMETA_SYSTEM := system system_ext product
BOARD_AVB_VBMETA_SYSTEM_KEY_PATH := external/avb/test/data/testkey_rsa4096.pem
BOARD_AVB_VBMETA_SYSTEM_ALGORITHM := SHA256_RSA4096
BOARD_AVB_VBMETA_SYSTEM_ROLLBACK_INDEX := $(PLATFORM_SECURITY_PATCH_TIMESTAMP)
BOARD_AVB_VBMETA_SYSTEM_ROLLBACK_INDEX_LOCATION := 1
BOARD_MOVE_GSI_AVB_KEYS_TO_VENDOR_BOOT := true

# WiFi
BOARD_WLAN_DEVICE := qcwcn
BOARD_HOSTAPD_DRIVER := NL80211
BOARD_HOSTAPD_PRIVATE_LIB := lib_driver_cmd_$(BOARD_WLAN_DEVICE)
BOARD_WPA_SUPPLICANT_DRIVER := NL80211
BOARD_WPA_SUPPLICANT_PRIVATE_LIB := lib_driver_cmd_$(BOARD_WLAN_DEVICE)
BOARD_WPA_SUPPLICANT_PRIVATE_LIB_EVENT := "ON"
CONFIG_ACS := true
# (1 STA + 1 AP) or (1 STA + 1 of (P2P or NAN)) or (2 AP) or (2 STA)
WIFI_HAL_INTERFACE_COMBINATIONS := {{{STA}, 1}, {{AP}, 1}}, {{{STA}, 1}, {{P2P, NAN}, 1}}, {{{AP}, 2}}, {{{STA}, 2}}
WIFI_DRIVER_DEFAULT := wlan
WIFI_DRIVER_STATE_CTRL_PARAM := "/dev/wlan"
WIFI_DRIVER_STATE_OFF := "OFF"
WIFI_DRIVER_STATE_ON := "ON"
WIFI_FEATURE_HOSTAPD_11AX := true
WIFI_HIDL_UNIFIED_SUPPLICANT_SERVICE_RC_ENTRY := true
WPA_SUPPLICANT_VERSION := VER_0_8_X

# Include proprietary files
include vendor/xiaomi/redwood/BoardConfigVendor.mk

# Include MindTheGapps
-include vendor/gapps/arm64/BoardConfigVendor.mk
