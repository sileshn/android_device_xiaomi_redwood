#! /vendor/bin/sh
#=============================================================================
# Copyright (c) 2019-2020 Qualcomm Technologies, Inc.
# All Rights Reserved.
# Confidential and Proprietary - Qualcomm Technologies, Inc.
#=============================================================================

MODULES_PATH="/vendor/lib/modules/"
MODPROBE="/vendor/bin/modprobe"
MODULES=`${MODPROBE} -d ${MODULES_PATH} -l`

# Load every module in the background, except the WLAN ones
# (cnss2 is loaded in early-fs, qca_cld3_wlan is loaded separately).
for MODULE in ${MODULES}; do
    case "${MODULE}" in
        cnss2|qca_cld3_wlan)
            ;;
        *)
            ${MODPROBE} -a -b -d ${MODULES_PATH} ${MODULE} &
            ;;
    esac
done

# Wait until all the modprobes are finished
wait
