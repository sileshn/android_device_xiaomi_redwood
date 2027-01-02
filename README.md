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

## Recovery

Redwood has no recovery partition, its recovery is in `vendor_boot`. Export
`REDWOOD_RECOVERY` to choose the one the ROM has there, so it's in the zip and
stays after each update:

`REDWOOD_RECOVERY`  | Recovery
:-------------------|:-------------------------
`lineage` (default) | The ROM's own
`twrp`              | TWRP
`skyward`           | Skyward

```sh
. build/envsetup.sh
export REDWOOD_RECOVERY=skyward
breakfast redwood
mka bacon
```

For TWRP and Skyward, `build/make` needs this commit, which stock LineageOS
doesn't have:
[core: Let a board replace the recovery files in vendor_boot](https://github.com/sileshn/android_build/commit/635cd27c559652b097691a8c3411711087c483c1)

Both are prebuilt in `prebuilts`, so their source isn't needed. `SOURCE` in each
folder tells what it was built from.

With either, anyone who has the phone and a cable gets a root shell over adb
while it's in recovery.

### Disclaimer

**You use TWRP and Skyward at your own risk.** Flashing a recovery, and what you
do in it, can go wrong. Among other things it can lead to:

- a phone that doesn't boot, boots over and over or only starts in fastboot
- the loss of everything on internal storage, for example by wiping data or a
  failed decryption
- backups that are incomplete or can't be restored

I'm not responsible for bricked phones, lost data or any other damage that comes
from using them. They come without any warranty.

Before you start:

- copy everything you can't lose to another device; a backup on the phone itself
  is not enough
- keep the `vendor_boot.img` of a build with the ROM's own recovery at hand. It
  has to be the same build, flashing it from fastboot brings that recovery back

### TWRP and Skyward

<table>
<tr>
<th width="50%">TWRP</th>
<th width="50%">Skyward</th>
</tr>
<tr>
<td align="center"><img src="https://raw.githubusercontent.com/sileshn/android_device_xiaomi_redwood-twrp/twrp-16.0/images/twrp.gif" alt="The pages of TWRP on redwood" width="270"></td>
<td align="center"><img src="https://raw.githubusercontent.com/sileshn/skyward/redwood/assets/redwood.gif" alt="The pages of Skyward on redwood" width="270"></td>
</tr>
<tr>
<td valign="top">

Built from
[TWRP-Test](https://github.com/TWRP-Test/platform_manifest_twrp_aosp)'s
`twrp-16.0`, whose new interface calls itself YARP.

- Works with the 5.4 and the 6.18 kernel
- Backups go to `Backups` on internal storage instead of `TWRP`, which apps look
  for as a sign of root
- `adb reboot sideload` and `adb reboot sideload-auto-reboot` go straight to the
  sideload

Source: [device tree](https://github.com/sileshn/android_device_xiaomi_redwood-twrp)

</td>
<td valign="top">

[Skyward](https://github.com/kirklin/skyward) is a recovery written in Rust. Its
port to redwood is **experimental but stable**.

- Works: decryption, touch, Wi-Fi, vibration, adb, and installing a ROM from the
  phone and by sideload
- Not tried yet: backup and restore, USB drives, file transfer and the 5.4 kernel
- adb can be turned off in its settings
- Please report problems with it here, not to Skyward's own project

Source: [redwood's port](https://github.com/sileshn/skyward)

</td>
</tr>
</table>

### Updating TWRP

Only when TWRP's source or its device tree changes. Sync and build TWRP as the
README of its device tree tells, in `../twrp` next to this source and in a shell
of its own. Then, in this source:

```sh
device/xiaomi/redwood/prebuilts/twrp/update.sh # [<TWRP source>] if it's elsewhere
```

Build the ROM, check that TWRP starts and decrypts, and commit `prebuilts/twrp`.
To put TWRP into the `vendor_boot.img` of a ROM that's already built, see the
README of its device tree.

### Updating Skyward

The prebuilt Skyward is only updated for a new
[release](https://github.com/kirklin/skyward/releases) of Skyward or for a bug
fix, not for each commit there. Its page in Settings can't update it on redwood:
it's part of `vendor_boot`, so it comes with the ROM.

1. In the `redwood` branch of
   [its source](https://github.com/sileshn/skyward), in `../skyward` next to this
   source, merge the release and run the tests. For a single fix, use
   `git cherry-pick -x <commit>` instead of the merge:

   ```sh
   git remote add upstream https://github.com/kirklin/skyward # only once
   git fetch upstream --tags
   git merge <tag of the release>
   cargo test --locked --workspace
   ```

2. Build it into this tree. The script needs rustup, cargo-ndk and the Android
   NDK, see "Building" in Skyward's README. It refuses a source with changes that
   aren't committed:

   ```sh
   device/xiaomi/redwood/prebuilts/skyward/update.sh # [<Skyward source>] if it's elsewhere
   ```

3. Build the ROM with `REDWOOD_RECOVERY=skyward` and flash only its
   `vendor_boot.img`, to the slot of a phone that runs the same build. Check that
   Skyward starts, decrypts, reacts to touch and wakes its screen, and that Wi-Fi
   and sideload work.

4. Push Skyward's `redwood` branch and commit `prebuilts/skyward`. `SOURCE` in it
   names the source it was built from, which has to be public.
