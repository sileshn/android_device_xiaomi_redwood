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

## Kernels

This tree builds the ROM with one of two kernels. Export `REDWOOD_KERNEL`
before `lunch`/`breakfast` to pick one. Unset or empty means 5.4.

```sh
export REDWOOD_KERNEL=6.18   # or 5.4
breakfast redwood
mka bacon
```

The zip is named after its kernel: `lineage-24.0-<date>-UNOFFICIAL-<5.4|6.18>-redwood.zip`.
Use a separate `OUT_DIR` for each kernel, or clean `out` when switching.

Kernel  | 5.4 (default) | 6.18
-------:|:--------------|:-----
Source  | `kernel/xiaomi/redwood` | `kernel/xiaomi/redwood-6.18` ([Suvkernel](https://github.com/Suvkernel), Linux 6.18 GKI with the CLO lahaina vendor drivers)
Config  | `lahaina-qgki_defconfig` + `xiaomi_QGKI.config` + `redwood_QGKI.config` | `gki_defconfig vendor/redwood.config`
Toolchain | clang r563880c | clang r596125 + Rust (`CONFIG_RUST`, Rust Binder)
Modules | built in-tree | `kernel/xiaomi/redwood-6.18-modules`, built by `kernel/suvkernel-modules`, listed in the kernel's `redwood/modules.list` and `modules.load`
DTB / DTBO | from the kernel | `prebuilts/dtb`, `dtbo.img` from `kernel/xiaomi/redwood-6.18-devicetrees` (`kernel/dtbo.mk`)
Kernel headers | from the kernel | the 5.4 UAPI in `kernel-headers`, so the 5.4 userspace and blobs work unchanged
Init | `rootdir/kernel-5.4` | `rootdir/kernel-6.18`
Root | KernelSU + SUSFS | KernelSU + SUSFS

Both kernels share the rest of the tree: the stock blobs, the sm8350 HALs, the
legacy (non-AudioReach) audio and sepolicy. For 6.18 the tree also:
- labels the 6.18 sysfs and wakeup nodes and allows the netlink checks its
  `vendor_netmgrd` and tethering offload need
- drives the touch polling rate and the LLCC/DDR boosts through their 6.18 nodes
- falls back to lz4 for zram, 6.18 has no lz4kd
- drops the `ro.bpf.kver_override` that 5.4 needs

## Device picture

![Poco X5 Pro 5G/Redmi Note 12 Pro Speed](https://fdn2.gsmarena.com/vv/bigpic/xiaomi-poco-x5-pro-5g.jpg "Poco X5 Pro 5G/Redmi Note 12 Pro Speed")
