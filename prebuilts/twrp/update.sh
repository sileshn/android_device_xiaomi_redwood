#!/bin/bash
#
# SPDX-License-Identifier: Apache-2.0
#
# Takes a new TWRP build into this folder: its ramdisk, mktwrp.py and where it's from.
#
# Usage: update.sh [<TWRP source>]    default: twrp, next to this source
#
# Build TWRP there first (m vendorramdisk), and commit the result here afterwards.

set -e
cd "$(dirname "$(readlink -f "$0")")"
top=$(readlink -f ../../../../..)
src=$(readlink -f "${1:-$top/../twrp}") || { echo "No TWRP source in ${1:-$top/../twrp}" >&2; exit 1; }
tree=$src/device/xiaomi/redwood
ramdisk=$src/out/target/product/redwood/vendor_ramdisk.img
lz4=$top/prebuilts/kernel-build-tools/linux-x86/bin/lz4
[ -x "$lz4" ] || lz4=lz4

if [ ! -f "$ramdisk" ]; then
    echo "No TWRP build in $src, run m vendorramdisk there" >&2
    exit 1
fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"$lz4" -d -c "$ramdisk" > "$tmp/cpio"
# A ramdisk that isn't TWRP's would leave the ROM without a working recovery
for file in system/bin/twrp system/bin/recovery system/bin/redwood_decrypt.sh; do
    cpio -t --quiet < "$tmp/cpio" 2> /dev/null | grep -qx "$file" ||
        { echo "$ramdisk has no $file, it's not redwood's TWRP" >&2; exit 1; }
done

# xz, as git keeps every version of it. About half the size of the lz4 that TWRP's build makes.
xz -9e -T1 --lzma2=preset=9e,dict=96MiB -c "$tmp/cpio" > "$tmp/xz"
cat "$tmp/xz" > vendor_ramdisk.cpio.xz
cat "$tree/tools/mktwrp.py" > mktwrp.py

# The recovery's own commit, without the patches of the device tree on top
recovery=$(git -C "$src/bootable/recovery" rev-parse -q --verify refs/remotes/m/twrp-16.0 ||
    git -C "$src/bootable/recovery" rev-parse HEAD)
# The newest one that's pushed: signing a commit afterwards changes its hash
unpushed=$(git -C "$tree" rev-list --count HEAD --not --remotes)
device_tree=$(git -C "$tree" rev-parse "HEAD~$unpushed")
cat > SOURCE << EOF
vendor_ramdisk.cpio.xz and mktwrp.py, built $(date -u -r "$ramdisk" '+%Y-%m-%d %H:%M UTC') from:

TWRP         https://github.com/TWRP-Test/platform_manifest_twrp_aosp, twrp-16.0
             bootable/recovery $recovery
Device tree  https://github.com/sileshn/android_device_xiaomi_redwood-twrp, twrp-16.0
             $device_tree
EOF

echo "Updated from $src ($(du -h vendor_ramdisk.cpio.xz | cut -f1)):"
sed 1,2d SOURCE
