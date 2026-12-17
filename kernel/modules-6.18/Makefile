#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# Builds Suvkernel's out-of-tree vendor modules (redwood-6.18-modules) and
# sched-walt against the kernel vendor/lineage just built, with Suvkernel's
# own bringup scripts, as its build.sh does. vendor/lineage runs this as an
# external module (TARGET_KERNEL_EXT_MODULES) after the in-tree modules are
# built and installed: first with no target, then with modules_install.
#
# modules_install leaves exactly the modules in redwood/modules.list in
# INSTALL_MOD_PATH: a vendor module replaces an in-tree one of the same
# name, as in build.sh, and in-tree modules Suvkernel doesn't ship go.

SHELL := /bin/bash

# From vendor/lineage's command line: KERNEL_SRC, O, INSTALL_MOD_PATH and
# INSTALL_MOD_STRIP. Its toolchain variables (ARCH, LLVM, PAHOLE,
# LIBCLANG_PATH, HOSTCFLAGS, LEX, YACC...) reach the builds below through
# the environment.
SUV_KERNEL := $(abspath $(KERNEL_SRC))
SUV_KOUT := $(abspath $(O))
SUV_MODULES := $(abspath $(SUV_KERNEL)/../redwood-6.18-modules)
SUV_LIST := $(SUV_KERNEL)/redwood/modules.list
SUV_R := $(abspath $(SUV_KOUT)/../MODULES_6.18_OBJ)
SUV_JOBS := $(shell getconf _NPROCESSORS_ONLN)
SUV_CLANG := $(patsubst %/,%,$(dir $(shell command -v clang)))

# Drop this make's own flags, so the kernel builds below don't inherit its
# M=, O= or jobserver
SUV_ENV := env -u MAKEFLAGS -u MFLAGS -u MAKELEVEL -u MAKEOVERRIDES -u GNUMAKEFLAGS

# The bringup scripts want $R/redwood-6.18-kernel, $R/redwood-6.18-modules
# and the kernel build in $R/out, and build in $R/vb
SUV_SCRIPT := $(SUV_ENV) R=$(SUV_R) CLANG=$(SUV_CLANG) JOBS=$(SUV_JOBS) bash

SUV_KMAKE := $(SUV_ENV) make -C $(SUV_KERNEL) ARCH=arm64 LLVM=1 LLVM_IAS=1 \
	LOCALVERSION= -j$(SUV_JOBS)

.PHONY: all modules modules_install

all: modules

modules:
	@grep -q '^CONFIG_RUST=y' $(SUV_KOUT)/.config || { \
		echo "ERROR: Kconfig turned CONFIG_RUST off: no ashmem and no Rust Binder." >&2; \
		echo "Check the Rust prebuilts and bindgen with: make O=$(SUV_KOUT) LLVM=1 rustavailable" >&2; \
		exit 1; }
	@test -d $(SUV_MODULES)/bringup || { \
		echo "ERROR: redwood-6.18-modules is missing, expected at $(SUV_MODULES)" >&2; \
		exit 1; }
	rm -rf $(SUV_R)
	mkdir -p $(SUV_R)/vb
	ln -sfn $(SUV_KERNEL) $(SUV_R)/redwood-6.18-kernel
	ln -sfn $(SUV_MODULES) $(SUV_R)/redwood-6.18-modules
	ln -sfn $(SUV_KOUT) $(SUV_R)/out
	set -e; for s in vendor618 data618 wlan618 misc618 redwood618; do \
		echo "redwood 6.18: build-$$s.sh"; \
		$(SUV_SCRIPT) $(SUV_MODULES)/bringup/build-$$s.sh; \
	done
	@# sched-walt builds against a copy of the kernel config with SCHED_WALT=m
	mkdir -p $(SUV_R)/out-walt $(SUV_R)/vb/walt
	cp $(SUV_KOUT)/.config $(SUV_R)/out-walt/.config
	$(SUV_KERNEL)/scripts/config --file $(SUV_R)/out-walt/.config -m SCHED_WALT
	ln -sfn $(SUV_KOUT)/vmlinux $(SUV_R)/out-walt/vmlinux
	( $(SUV_KMAKE) O=$(SUV_R)/out-walt olddefconfig && \
	  $(SUV_KMAKE) O=$(SUV_R)/out-walt modules_prepare ) > $(SUV_R)/walt.log 2>&1 || \
		{ cat $(SUV_R)/walt.log >&2; exit 1; }
	cp $(SUV_KERNEL)/kernel/sched/walt/* $(SUV_R)/vb/walt/
	sed -i 's|^ccflags-y += -I$$(src)$$|ccflags-y += -I$$(src) -I$$(srctree)|' $(SUV_R)/vb/walt/Makefile
	$(SUV_KMAKE) O=$(SUV_R)/out-walt M=$(SUV_R)/vb/walt \
		KBUILD_EXTRA_SYMBOLS=$(SUV_KOUT)/Module.symvers modules >> $(SUV_R)/walt.log 2>&1 || \
		{ cat $(SUV_R)/walt.log >&2; exit 1; }
	@# The scripts carry on past a failed tree: check every shipped module
	@# exists, in-tree or from the vendor builds
	@missing=""; \
	for f in $$(cat $(SUV_LIST)); do \
		[ -n "$$(find $(SUV_R)/vb $(SUV_KOUT) -name $$f -print -quit)" ] || missing="$$missing $$f"; \
	done; \
	if [ -n "$$missing" ]; then \
		echo "ERROR: redwood 6.18 modules were not built:$$missing" >&2; \
		echo "Look for errors in $(SUV_R)/vb/*.log and $(SUV_R)/vb/rw/*.log" >&2; \
		exit 1; \
	fi

modules_install:
	set -e; \
	krel=$$(cat $(SUV_KOUT)/include/config/kernel.release); \
	d=$(INSTALL_MOD_PATH)/lib/modules/$$krel; \
	declare -A ko; \
	while IFS= read -r p; do ko[$${p##*/}]=$$p; done < <(find $(SUV_R)/vb -name '*.ko'); \
	mkdir -p $$d/extra; \
	for f in $$(cat $(SUV_LIST)); do \
		[ -n "$${ko[$$f]:-}" ] || continue; \
		find $$d -name $$f -type f -delete; \
		if [ -n "$(INSTALL_MOD_STRIP)" ]; then \
			llvm-strip --strip-debug -o $$d/extra/$$f $${ko[$$f]}; \
		else \
			cp $${ko[$$f]} $$d/extra/$$f; \
		fi; \
	done; \
	find $$d -name '*.ko' -type f | while IFS= read -r p; do \
		grep -qxF "$${p##*/}" $(SUV_LIST) || rm -f "$$p"; \
	done; \
	n=$$(find $$d -name '*.ko' -type f | wc -l); \
	want=$$(grep -c . $(SUV_LIST)); \
	if [ "$$n" != "$$want" ]; then \
		echo "ERROR: $$n modules installed, modules.list has $$want. Missing:" >&2; \
		comm -13 <(find $$d -name '*.ko' -type f -printf '%f\n' | sort) <(sort $(SUV_LIST)) >&2; \
		exit 1; \
	fi; \
	echo "redwood 6.18: $$n modules installed"
