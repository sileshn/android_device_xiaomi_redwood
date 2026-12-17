# The 5.4 UAPI headers the redwood vendor userspace was built against,
# installed for vendor/lineage's generated_kernel_headers
# (TARGET_KERNEL_HEADERS_SOURCE) in place of the 6.18 kernel's own
VERSION = 5
PATCHLEVEL = 4

headers_install:
	@mkdir -p $(O)/usr/include
	@cp -a $(CURDIR)/. $(O)/usr/include/
	@rm -f $(O)/usr/include/Makefile

all:
	@true
