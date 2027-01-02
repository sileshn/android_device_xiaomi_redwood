#!/usr/bin/env python3
#
# SPDX-License-Identifier: Apache-2.0
#
"""Make the recovery files of a redwood ROM build into Skyward's.

Skyward runs on the ROM's own recovery: its init, adbd, SELinux policy and
libraries stay as the build made them. skyward.cpio.xz is laid over them, and
what depends on the ROM is changed here, as skyward-pack does to an image.
"""

import argparse
import os
import shutil
import stat
import subprocess
import sys

CPIO = b'070701'
INIT_RC = 'system/etc/init/hw/init.rc'
# Left alone where the ROM's recovery has them
KEEP = ('system/etc/task_profiles.json', 'system/lib64/libicu.so')
# Skyward sets these from the installed system. Keymaster binds the encryption
# keys to them, and the recovery's can be older.
DROP_PROPS = (
    'ro.build.version.release',
    'ro.build.version.security_patch',
    'ro.vendor.build.security_patch',
)
# adbd with root and without authorization, and no version check on a zip:
# Skyward compares that with the installed system itself
ADD_PROPS = (
    'ro.secure=0',
    'ro.adb.secure=0',
    'ro.debuggable=1',
    'ro.ota.allow_downgrade=true',
)


def die(message):
    sys.exit(f'mkskyward: {message}')


def run_xz(path):
    # Not Python's lzma: the Python that Android builds with doesn't have it
    xz = os.environ.get('XZ') or shutil.which('xz')
    if not xz:
        die('no xz found, install it or set XZ to its path')
    result = subprocess.run([xz, '-d', '-c', path], capture_output=True)
    if result.returncode:
        die(f'xz failed: {result.stderr.decode().strip()}')
    return result.stdout


def align(value):
    return (value + 3) & ~3


def read_cpio(data):
    """Yield (path, mode, content) of a newc archive."""
    pos = 0
    while True:
        if data[pos:pos + 6] != CPIO:
            die(f'bad cpio header at offset {pos}')
        fields = [int(data[pos + 6 + i * 8:pos + 14 + i * 8], 16)
                  for i in range(13)]
        name_end = pos + 110 + fields[11]
        name = data[pos + 110:name_end - 1].decode()
        if name == 'TRAILER!!!':
            return
        start = align(name_end)
        end = start + fields[6]
        if end > len(data):
            die(f'truncated cpio archive at {name}')
        yield name, fields[1], data[start:end]
        pos = align(end)


def lay_over(entries, root):
    for name, mode, content in entries:
        path = os.path.join(root, name)
        if stat.S_ISDIR(mode):
            os.makedirs(path, exist_ok=True)
            continue
        if os.path.lexists(path):
            if name in KEEP:
                continue
            os.remove(path)
        if stat.S_ISLNK(mode):
            os.symlink(content.decode(), path)
        elif stat.S_ISREG(mode):
            with open(path, 'wb') as file:
                file.write(content)
            os.chmod(path, stat.S_IMODE(mode) | 0o600)
        else:
            die(f'{name} is neither a file, a directory nor a link')


def adbd_in_recovery(text):
    """Keep adbd in the recovery's SELinux domain, which is permissive. In user
    builds the su domain it would move to may do nothing at all."""
    out = []
    inside = labelled = False
    for line in text.splitlines():
        if line.strip() and not line[0].isspace():
            inside = line.startswith('service adbd ')
        if inside and line.startswith('service '):
            line = ' '.join(word for word in line.split(' ')
                            if not word.startswith('--root_seclabel='))
        elif inside and line.strip().startswith('seclabel '):
            line = '    seclabel u:r:recovery:s0'
            labelled = True
        out.append(line)
    if not labelled:
        die(f'{INIT_RC} gives adbd no label to change')
    return '\n'.join(out) + '\n'


def skyward_props(text):
    lines = [line for line in text.splitlines()
             if line.split('=', 1)[0] not in DROP_PROPS]
    return '\n'.join([*lines, '', '# Set by mkskyward.py', *ADD_PROPS]) + '\n'


def edit(path, change):
    with open(path, encoding='utf-8') as file:
        text = change(file.read())
    mode = stat.S_IMODE(os.stat(path).st_mode)
    # Written anew, never into what the copy may be a link to
    os.remove(path)
    with open(path, 'w', encoding='utf-8') as file:
        file.write(text)
    os.chmod(path, mode | 0o600)


def main():
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--files', metavar='FILE', required=True,
                        help='skyward.cpio.xz')
    parser.add_argument('out', help='the empty directory to fill')
    parser.add_argument('rom', help="the ROM build's recovery/root")
    args = parser.parse_args()

    for needed in ('prop.default', 'system/bin/recovery', INIT_RC):
        if not os.path.isfile(os.path.join(args.rom, needed)):
            die(f'{args.rom} has no {needed}, it is not a built recovery')
    if os.path.lexists(os.path.join(args.rom, 'system/bin/twrp')):
        die(f"{args.rom} is TWRP's, Skyward goes into the ROM's own recovery")
    if os.path.lexists(args.out) and os.listdir(args.out):
        die(f'{args.out} is not empty')

    shutil.copytree(args.rom, args.out, symlinks=True, dirs_exist_ok=True)
    lay_over(read_cpio(run_xz(args.files)), args.out)
    edit(os.path.join(args.out, INIT_RC), adbd_in_recovery)
    edit(os.path.join(args.out, 'prop.default'), skyward_props)


if __name__ == '__main__':
    main()
