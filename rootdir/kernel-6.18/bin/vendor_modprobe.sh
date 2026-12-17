#! /vendor/bin/sh
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# 6.18: first stage init already loaded every module from the vendor
# ramdisk. vendor_dlkm holds copies of them, including ones Suvkernel ships
# without loading (sched-walt), so don't modprobe anything from there.
exit 0
