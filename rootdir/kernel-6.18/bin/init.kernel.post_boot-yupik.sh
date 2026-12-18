#! /vendor/bin/sh
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# 6.18: the 5.4 script's settings that still exist here. 6.18 runs CASS
# and Suvkernel's schedutil, not WALT, core_ctl and Qualcomm's schedutil,
# and scales the memory buses with bus_dcvs instead of devfreq, so the
# rest of the 5.4 script has nothing to write to.

function configure_zram_parameters() {
	# Zram disk: 75% of RAM, in MB to avoid 32 bit overflow
	let zRamSizeMB="$MemTotal * 3 / 4 / 1024"

	echo lz4 > /sys/block/zram0/comp_algorithm

	if [ -f /sys/block/zram0/disksize ]; then
		echo "${zRamSizeMB}M" > /sys/block/zram0/disksize
		mkswap /dev/block/zram0
		swapon /dev/block/zram0 -p 32758
	fi
}

function configure_memory_parameters() {
	MemTotalStr=`cat /proc/meminfo | grep MemTotal`
	MemTotal=${MemTotalStr:16:8}

	configure_zram_parameters

	# Swap harder on the 6GB variant
	if [ $MemTotal -le 6291456 ]; then
		echo 180 > /proc/sys/vm/swappiness
	else
		echo 60 > /proc/sys/vm/swappiness
	fi

	# Nothing sets extra_free_kbytes, so keep a sane watermark gap
	# for kswapd to wake up early enough
	echo 60 > /proc/sys/vm/watermark_scale_factor

	if [ $MemTotal -le 8388608 ]; then
		echo 0 > /proc/sys/vm/watermark_boost_factor
	fi
}

# cpuset parameters
echo 0-1 > /dev/cpuset/background/cpus
echo 0-3 > /dev/cpuset/restricted/cpus
echo 0-2 > /dev/cpuset/system-background/cpus
echo 0-6 > /dev/cpuset/foreground/cpus

# schedutil: ramp up after 0.5 ms, come down slower the bigger the
# cluster, as on 5.4. min_freq as on 5.4.
policy=/sys/devices/system/cpu/cpufreq
for p in "0 20000 300000" "4 10000 691200" "7 5000 806400"; do
	set -- $p
	echo schedutil > $policy/policy$1/scaling_governor
	echo 500 > $policy/policy$1/schedutil/up_rate_limit_us
	echo $2 > $policy/policy$1/schedutil/down_rate_limit_us
	echo $3 > $policy/policy$1/scaling_min_freq
done

# bus_dcvs: the bandwidth monitors' tuning from the 5.4 script. The
# frequency tables and zones come from the device tree and stay as they are.
bus_dcvs=/sys/devices/system/cpu/bus_dcvs
for bwmon in $bus_dcvs/LLCC/*bwmon* $bus_dcvs/DDR/*bwmon*; do
	[ -d $bwmon ] || continue
	echo 4 > $bwmon/sample_ms
	echo 68 > $bwmon/io_percent
	echo 20 > $bwmon/hist_memory
	echo 0 > $bwmon/hyst_length
	echo 80 > $bwmon/down_thres
	echo 0 > $bwmon/guard_band_mbps
	echo 250 > $bwmon/up_scale
	echo 1600 > $bwmon/idle_mbps
done
for bwmon in $bus_dcvs/L3/*bwmon*; do
	[ -d $bwmon ] || continue
	echo 4 > $bwmon/sample_ms
	echo 10 > $bwmon/io_percent
	echo 20 > $bwmon/hist_memory
	echo 10 > $bwmon/hyst_length
	echo 0 > $bwmon/down_thres
	echo 0 > $bwmon/guard_band_mbps
	echo 0 > $bwmon/up_scale
	echo 1600 > $bwmon/idle_mbps
done

# Use s2idle as the default suspend mode
echo s2idle > /sys/power/mem_sleep

configure_memory_parameters

setprop vendor.post_boot.parsed 1
