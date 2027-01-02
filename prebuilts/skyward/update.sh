#!/bin/bash
#
# SPDX-License-Identifier: Apache-2.0
#
# Builds Skyward and takes it into this folder, with where it's from.
#
# Usage: update.sh [<Skyward source>]    default: skyward, next to this source
#
# Needs what Skyward's README names for a build: rustup, cargo-ndk and an Android
# NDK. Commit the result here afterwards.

set -e
cd "$(dirname "$(readlink -f "$0")")"
top=$(readlink -f ../../../../..)
src=$(readlink -f "${1:-$top/../skyward}") || { echo "No Skyward source in ${1:-$top/../skyward}" >&2; exit 1; }
if [ ! -f "$src/devices/redwood.toml" ]; then
    echo "$src has no devices/redwood.toml, it's not redwood's Skyward" >&2
    exit 1
fi
if [ -n "$(git -C "$src" status --porcelain)" ]; then
    echo "$src has changes that aren't committed, SOURCE couldn't tell what this is" >&2
    exit 1
fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
here=$PWD
cd "$src"
cargo ndk -t arm64-v8a --platform 30 build --locked --release -p skyward -p skyward-icu
RUSTFLAGS="-C target-feature=+crt-static" cargo ndk -t arm64-v8a --platform 30 build --locked \
    --release -p skyward-system-init --target-dir target/system-init
cargo build --locked --release -p skyward-pack
built=target/aarch64-linux-android/release
target/release/skyward-pack files \
    --binary "$built/skyward" \
    --system-init target/system-init/aarch64-linux-android/release/system-init \
    --icu "$built/libicu.so" \
    --config devices/redwood.toml \
    --font resources/fonts/MiSansVF.ttf \
    --mono resources/fonts/KirkMono-Regular.ttf \
    --mono-license resources/fonts/KirkMono-OFL.txt \
    --out "$tmp/cpio"
cd "$here"

# xz, as git keeps every version of it
xz -9e -T1 --lzma2=preset=9e,dict=96MiB -c "$tmp/cpio" > "$tmp/xz"
cat "$tmp/xz" > skyward.cpio.xz

version=$(sed -n 's/^version = "\(.*\)"/\1/p' "$src/Cargo.toml" | head -n1)
# The tree, as signing a commit afterwards changes the commit's hash but not this
cat > SOURCE << EOF
skyward.cpio.xz, built $(date -u '+%Y-%m-%d %H:%M UTC') from:

Skyward      https://github.com/sileshn/skyward, redwood
             $version, git tree $(git -C "$src" rev-parse 'HEAD^{tree}')

The commit with that tree: git log --format='%H %T' | grep <tree>
Skyward is under the AGPL-3.0, its source is what the link above leads to.
EOF

echo "Updated from $src ($(du -h skyward.cpio.xz | cut -f1)):"
sed 1,2d SOURCE
