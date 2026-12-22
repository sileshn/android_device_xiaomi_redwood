#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# dtbo.img from Suvkernel's redwood-6.18-devicetrees: redwood's overlay,
# preprocessed and compiled as its bringup/build-dt.sh does

REDWOOD_DT_SRC := $(TARGET_KERNEL_SOURCE)/../redwood-6.18-devicetrees
REDWOOD_DTBO_OUT := $(TARGET_OUT_INTERMEDIATES)/REDWOOD_DTBO_OBJ
REDWOOD_DTBO_DEPS := $(shell find $(REDWOOD_DT_SRC)/qcom $(REDWOOD_DT_SRC)/bindings -type f 2>/dev/null)
REDWOOD_MKDTBOIMG := $(HOST_OUT_EXECUTABLES)/mkdtboimg$(HOST_EXECUTABLE_SUFFIX)

$(BOARD_PREBUILT_DTBOIMAGE): $(DTC) $(REDWOOD_MKDTBOIMG) $(REDWOOD_DTBO_DEPS)
	@echo "Building dtbo.img from $(REDWOOD_DT_SRC)"
	$(hide) rm -rf $(REDWOOD_DTBO_OUT)
	$(hide) mkdir -p $(REDWOOD_DTBO_OUT) $(dir $@)
	$(hide) $(TARGET_KERNEL_CLANG_PATH)/bin/clang -E -nostdinc -undef -D__DTS__ \
		-x assembler-with-cpp -P \
		-I $(REDWOOD_DT_SRC)/qcom -I $(REDWOOD_DT_SRC)/bindings -I $(REDWOOD_DT_SRC)/include -I $(REDWOOD_DT_SRC) \
		-I $(TARGET_KERNEL_SOURCE)/include \
		-I $(TARGET_KERNEL_SOURCE)/arch/arm64/boot/dts \
		-I $(TARGET_KERNEL_SOURCE)/scripts/dtc/include-prefixes \
		-o $(REDWOOD_DTBO_OUT)/redwood-overlay.pp \
		$(REDWOOD_DT_SRC)/qcom/redwood-overlay.dtso
	$(hide) $(DTC) -@ -q -I dts -O dtb -o $(REDWOOD_DTBO_OUT)/redwood-overlay.dtbo \
		$(REDWOOD_DTBO_OUT)/redwood-overlay.pp
	$(hide) $(REDWOOD_MKDTBOIMG) create $@ --page_size=$(BOARD_KERNEL_PAGESIZE) \
		$(REDWOOD_DTBO_OUT)/redwood-overlay.dtbo
