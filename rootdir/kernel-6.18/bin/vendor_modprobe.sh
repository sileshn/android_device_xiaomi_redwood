#! /vendor/bin/sh
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# 6.18: first stage init already loaded every module from the vendor
# ramdisk. vendor_dlkm only holds copies of them, so don't modprobe
# anything from there.
exit 0
