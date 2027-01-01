Unified Device configuration for Poco X5 Pro 5G - Redmi Note 12 Pro Speed
=========================================================================

The Poco X5 Pro 5G/Redmi Note 12 Pro Speed (codenamed _"redwood"_) is a mid-range smartphone from Xiaomi.

It was released in February 2023.

## Device specifications

Basic   | Spec Sheet
-------:|:-------------------------
CPU     | Kryo 670, Up to 2.4 GHz, Octa-core CPU
Chipset | Qualcomm Snapdragon 778G 5G (SM7325-2-AB)
GPU     | Adreno 642L
Memory  | 6/8 GB, LPDDR4X
Storage | 128/256 GB, UFS 2.2
Shipped Android Version | 12
Battery | Non-removable 5000 mAh
Display | 2400 x 1080 pixels, 6.67 inches
Camera  | 108 MP main, 8 MP ultra-wide angle, 2 MP telemacro, 16 MP front

## Dependencies

`lineage.dependencies` takes these from GitLab (`gitlab.com/sileshn`);
ffmpeg still comes from LineageOS:

Path | Repository | Branch
:----|:-----------|:------
`kernel/xiaomi/redwood` | `android_kernel_xiaomi_redwood` | `lineage-24`
`kernel/xiaomi/redwood-6.18` | `android_kernel_xiaomi_redwood-6.18` (includes vendored `vendor/modules` and `vendor/devicetrees`) | `lineage-24`
`hardware/xiaomi` | `android_hardware_xiaomi` | `lineage-24.0`
`external/ffmpeg` | LineageOS `android_external_ffmpeg` | default

The manifest needs a remote named `sileshn` for them:

```xml
<remote name="sileshn" fetch="https://gitlab.com/sileshn" revision="lineage-24" />
```

## Kernels

This tree builds the ROM with one of two kernels. Export `REDWOOD_KERNEL`
before `lunch`/`breakfast` to pick one. Unset or empty means 5.4.

### Requirements

- `kernel/xiaomi/redwood-6.18` synced (even for 5.4 builds); it includes the
  vendored `vendor/modules` and `vendor/devicetrees` trees (see `lineage.dependencies`).
- Four `vendor/lineage` commits that stock LineageOS doesn't have:
  - "kernel: Allow a separate kernel headers source" (`TARGET_KERNEL_HEADERS_SOURCE`),
    so 6.18 builds export the 5.4 UAPI headers from `kernel-headers`
  - "kernel: Treat every relative out dir as relative to the build top", so the
    kernel gets an absolute `O=` for out dirs other than `out` (e.g. `out-6.18`)
  - "kernel: Fix siso incremental rebuild loop and stamp slowdowns", so
    incremental builds don't loop or stall scanning untracked files
  - "kernel: Track external module sources in .android_source_stamp", so edits
    to `TARGET_KERNEL_EXT_MODULES` trigger the kernel step automatically
- For 6.18: `prebuilts/clang/host/linux-x86/clang-r596125`, `prebuilts/rust-toolchain`
  and bindgen in `prebuilts/clang-tools`. 5.4 needs `clang-r563880c`.

### Building

```sh
. build/envsetup.sh

# 5.4, in the default out/
export REDWOOD_KERNEL=5.4
breakfast redwood
mka bacon

# 6.18, in its own out dir
export REDWOOD_KERNEL=6.18
export OUT_DIR=out-6.18
breakfast redwood
mka bacon
```

- Give each kernel its own out dir, or clean when switching. A shared one
  rebuilds the kernel every time and can leave the other kernel's modules behind.
- Keep `OUT_DIR` relative to the tree. Siso reads its config from the out dir
  relative to the tree root, so an absolute `OUT_DIR` fails the soong bootstrap
  with `failed to load @config//main.star`.
- Keep `OUT_DIR` the same between builds, and never rename or symlink an out
  dir: that fails the same way. Clear `soong/`, `siso_config` and `.siso_*` in
  it if that happens.

The zip is named after its kernel: `lineage-24.0-<date>-UNOFFICIAL-<5.4|6.18>-redwood.zip`.

### Differences

Kernel  | 5.4 (default) | 6.18
-------:|:--------------|:-----
Source  | `kernel/xiaomi/redwood` | `kernel/xiaomi/redwood-6.18` ([Suvkernel](https://github.com/Suvkernel), Linux 6.18 GKI with the CLO lahaina vendor drivers)
Config  | `lahaina-qgki_defconfig` + `xiaomi_QGKI.config` + `redwood_QGKI.config` + `redwood_[no]root_QGKI.config` | `gki_defconfig vendor/redwood.config vendor/redwood-[no]root.config`
Toolchain | clang r563880c | clang r596125 + Rust (`CONFIG_RUST`, Rust Binder)
Modules | built in-tree | `kernel/xiaomi/redwood-6.18/vendor/modules`, built by `kernel/modules-6.18`, listed in the kernel's `redwood/modules.list` and `modules.load`
DTB / DTBO | from the kernel | `prebuilts/dtb`, `dtbo.img` from `kernel/xiaomi/redwood-6.18/vendor/devicetrees` (`kernel/dtbo.mk`)
Kernel headers | from the kernel | the 5.4 UAPI in `kernel-headers`, so the 5.4 userspace and blobs work unchanged
Init | `rootdir/kernel-5.4` | `rootdir/kernel-6.18`
Root (`TARGET_USES_ROOT_KERNELSU`) | KernelSU + SUSFS + NoMount + VPNHide | KernelSU + SUSFS + NoMount

Both kernels share the rest of the tree: the stock blobs, the sm8350 HALs, the
legacy (non-AudioReach) audio and sepolicy. For 6.18 the tree also:
- labels the 6.18 sysfs and wakeup nodes and allows the netlink checks its
  `vendor_netmgrd` and tethering offload need
- drives the touch polling rate and the LLCC/DDR boosts through their 6.18 nodes
- falls back to lz4 for zram, 6.18 has no lz4kd
- drops the `ro.bpf.kver_override` that 5.4 needs

## Root

Both kernels ship with KernelSU, SUSFS and NoMount built in (and VPNHide on
5.4), so the ROM is rooted out of the box. To build without them, export
`TARGET_USES_ROOT_KERNELSU=false` before `breakfast`; the kernel is then
configured with `redwood_noroot_QGKI.config` (5.4) or `redwood-noroot.config`
(6.18) instead of the root fragment.

With root built in:

- Don't patch or flash the boot image, and don't flash Magisk, APatch, another
  KernelSU build or a root-providing kernel over it. That replaces the built-in
  KernelSU, and an unsupported kernel can stop the ROM from booting.
- Just install a KernelSU manager app (e.g. the official KernelSU manager,
  KernelSU Next, KowSU or MidoriSU) to grant root and manage modules.

## TWRP

The ROM's own recovery is built by default. TWRP can go into `vendor_boot`
instead, so it's in the zip and stays after each update. It has a source tree of
its own, by default next to this one in `../twrp`.

### Sync

`repo` has to be installed, and git needs your name and email for the patches.

```sh
mkdir ../twrp && cd ../twrp
repo init --depth=1 -u https://github.com/TWRP-Test/platform_manifest_twrp_aosp.git -b twrp-16.0
repo sync -c -j$(nproc) --no-clone-bundle --no-tags

git clone -b twrp-16.0 https://github.com/sileshn/android_device_xiaomi_redwood-twrp device/xiaomi/redwood

# After each repo sync, which drops them
device/xiaomi/redwood/patches/apply.sh
```

### Build TWRP

In a new shell, so nothing of the ROM's build environment (`OUT_DIR`) is left:

```sh
cd ../twrp
. build/envsetup.sh
lunch twrp_redwood-bp2a-eng
m vendorramdisk
```

This makes `out/target/product/redwood/vendor_ramdisk.img`. Build it again only
when the TWRP source or its device tree changes, not for each ROM build.

### Build the ROM with it

Back in the ROM's source:

```sh
. build/envsetup.sh
export TARGET_USES_TWRP=true
breakfast redwood
mka bacon
```

- Export `TWRP_SRC` with the full path if the TWRP source isn't in `../twrp`.
- `build/make` needs this commit, which stock LineageOS doesn't have:
  [core: Let a board replace the recovery files in vendor_boot](https://github.com/sileshn/android_build/commit/635cd27c559652b097691a8c3411711087c483c1)

To put TWRP into the `vendor_boot.img` of a ROM that's already built, see the
README of the [TWRP device tree](https://github.com/sileshn/android_device_xiaomi_redwood-twrp).
