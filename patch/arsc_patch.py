#!/usr/bin/env python3
"""Patch exactly one string value in an Android resources.arsc, in place.

Only the global value string pool is rebuilt; every other chunk keeps its
bytes. The pool grows/shrinks by delta, so the table and package chunk sizes
are adjusted. Nothing else in the file changes.
"""
import struct
import sys
import zipfile

RES_STRING_POOL_TYPE = 0x0001
RES_TABLE_TYPE = 0x0002
RES_TABLE_PACKAGE_TYPE = 0x0200
RES_TABLE_TYPE_TYPE = 0x0201
FLAG_COMPLEX = 0x0001


def parse_pool(buf, off):
    typ, hsize, size = struct.unpack_from('<HHI', buf, off)
    assert typ == RES_STRING_POOL_TYPE, hex(typ)
    count, style_count, flags, strings_start, styles_start = struct.unpack_from('<IIIII', buf, off + 8)
    offsets = list(struct.unpack_from('<%dI' % count, buf, off + hsize))
    strings = []
    for o in offsets:
        p = off + strings_start + o
        if flags & 0x100:  # UTF-8
            n = buf[p]
            if n & 0x80:
                p += 2
            else:
                p += 1
            n = buf[p]
            if n & 0x80:
                ln = ((n & 0x7F) << 8) | buf[p + 1]
                p += 2
            else:
                ln = n
                p += 1
            strings.append(buf[p:p + ln].decode('utf-8', 'replace'))
        else:  # UTF-16
            n = struct.unpack_from('<H', buf, p)[0]
            p += 2
            if n & 0x8000:
                n = ((n & 0x7FFF) << 16) | struct.unpack_from('<H', buf, p)[0]
                p += 2
            strings.append(buf[p:p + n * 2].decode('utf-16-le', 'replace'))
    return dict(off=off, hsize=hsize, size=size, count=count, style_count=style_count,
                flags=flags, strings_start=strings_start, styles_start=styles_start,
                offsets=offsets, strings=strings, end=off + size)


def build_pool(pool, new_strings):
    """Rebuild a UTF-8 pool chunk with the given string list."""
    assert pool['flags'] & 0x100, 'only UTF-8 pools supported'
    data = bytearray()
    offsets = []
    for s in new_strings:
        b = s.encode('utf-8')
        offsets.append(len(data))
        u16 = len(s.encode('utf-16-le')) // 2
        if u16 > 0x7F:
            data += bytes([(u16 >> 8) | 0x80, u16 & 0xFF])
        else:
            data.append(u16)
        if len(b) > 0x7F:
            data += bytes([(len(b) >> 8) | 0x80, len(b) & 0xFF])
        else:
            data.append(len(b))
        data += b
        data.append(0)
    while len(data) % 4:
        data.append(0)
    hsize = pool['hsize']
    strings_start = hsize + 4 * len(new_strings)  # style_count is 0 for these pools
    size = strings_start + len(data)
    out = bytearray()
    out += struct.pack('<HHI', RES_STRING_POOL_TYPE, hsize, size)
    out += struct.pack('<IIIII', len(new_strings), 0, pool['flags'], strings_start, 0)
    out += struct.pack('<%dI' % len(new_strings), *offsets)
    out += data
    assert len(out) == size
    return bytes(out)


def find_app_name_value_index(buf, pkg_off):
    typ, hsize, size = struct.unpack_from('<HHI', buf, pkg_off)
    assert typ == RES_TABLE_PACKAGE_TYPE
    type_strings_off, last_pub_type, key_strings_off, last_pub_key = struct.unpack_from('<IIII', buf, pkg_off + 268)
    tp = parse_pool(buf, pkg_off + type_strings_off)
    kp = parse_pool(buf, pkg_off + key_strings_off)
    key_names = kp['strings']
    key_idx = key_names.index('app_name')
    off = pkg_off + hsize
    pkg_end = pkg_off + size
    while off < pkg_end:
        t, hs, cs = struct.unpack_from('<HHI', buf, off)
        if t == RES_TABLE_TYPE_TYPE:
            entry_count, entries_start = struct.unpack_from('<II', buf, off + 12)
            if True:
                for i in range(entry_count):
                    eo = struct.unpack_from('<I', buf, off + hs + 4 * i)[0]
                    if eo == 0xFFFFFFFF:
                        continue
                    e = off + entries_start + eo
                    esize, eflags, ekey = struct.unpack_from('<HHI', buf, e)
                    if ekey != key_idx:
                        continue
                    assert not (eflags & FLAG_COMPLEX)
                    vtype = buf[e + esize + 3]
                    vdata = struct.unpack_from('<I', buf, e + esize + 4)[0]
                    assert vtype == 0x03, 'app_name is not a string value'
                    return vdata
        off += cs
    raise SystemExit('app_name entry not found')


def patch(arsc, new_value):
    typ, hsize, tsize = struct.unpack_from('<HHI', arsc, 0)
    assert typ == RES_TABLE_TYPE and hsize == 12
    pool_off = 12
    pool = parse_pool(arsc, pool_off)
    pkg_off = pool['end']
    idx = find_app_name_value_index(arsc, pkg_off)
    old_value = pool['strings'][idx]
    strings = list(pool['strings'])
    strings[idx] = new_value
    new_pool = build_pool(pool, strings)
    delta = len(new_pool) - pool['size']

    # package chunk follows the pool
    pkg = bytearray(arsc[pkg_off:])  # inserted bytes sit before the package, so its size is unchanged

    head = bytearray(arsc[:12])
    struct.pack_into('<I', head, 4, len(arsc) + delta)  # table size

    out = bytes(head) + new_pool + bytes(pkg)
    assert len(out) == len(arsc) + delta
    return out, old_value, idx


def main():
    src, dst = sys.argv[1], sys.argv[2]
    new_value = sys.argv[3]
    with zipfile.ZipFile(src) as z:
        arsc = z.read('resources.arsc')
        patched, old, idx = patch(arsc, new_value)
        print('pool index', idx, repr(old), '->', repr(new_value), 'delta', len(patched) - len(arsc))
        with zipfile.ZipFile(dst, 'w') as out:
            for info in z.infolist():
                data = patched if info.filename == 'resources.arsc' else z.read(info.filename)
                zi = zipfile.ZipInfo(info.filename, date_time=info.date_time)
                zi.compress_type = info.compress_type
                zi.external_attr = info.external_attr
                zi.internal_attr = info.internal_attr
                zi.create_system = info.create_system
                out.writestr(zi, data)
    print('wrote', dst)


if __name__ == '__main__':
    main()
