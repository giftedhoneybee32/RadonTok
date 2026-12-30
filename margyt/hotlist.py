import bisect
import gzip
import os
import re
import struct
import zlib
from typing import Dict, Iterable, List, Set, Tuple

ENTRY = "assets/art-profile/baseline.prof"
LIST = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hot.txt.gz")
HOT, STARTUP, AFTER = 1, 2, 4
LINE = re.compile(rb"^([HSP]*)(\[*L[^;]+;)(?:->([^(+]+)(\([^+]*))?")
DEX = re.compile(r"^classes(\d*)\.dex$")


def parse(lines: Iterable[bytes]) -> Tuple[Set[bytes], Dict[bytes, Dict[bytes, int]]]:
    classes: Set[bytes] = set()
    methods: Dict[bytes, Dict[bytes, int]] = {}
    for line in lines:
        found = LINE.match(line.strip())
        if not found:
            continue
        flags, owner, name, shape = found.groups()
        if name is None:
            if not flags and not owner.startswith(b"["):
                classes.add(owner)
        elif b"H" in flags:
            kept = methods.setdefault(owner, {})
            bits = HOT | (STARTUP if b"S" in flags else 0) | (AFTER if b"P" in flags else 0)
            kept[name + shape] = kept.get(name + shape, 0) | bits
    return classes, methods


def write_list(sources: List[str], out: str = LIST) -> int:
    classes: Set[bytes] = set()
    methods: Dict[bytes, Dict[bytes, int]] = {}
    for path in sources:
        with (gzip.open if path.endswith(".gz") else open)(path, "rb") as handle:
            more, hot = parse(handle)
        classes |= more
        for owner, kept in hot.items():
            mine = methods.setdefault(owner, {})
            for name, bits in kept.items():
                mine[name] = mine.get(name, 0) | bits
    lines = sorted(classes)
    for owner in sorted(methods):
        for name in sorted(methods[owner]):
            bits = methods[owner][name]
            lines.append(b"H" + (b"S" if bits & STARTUP else b"") + (b"P" if bits & AFTER else b"") + owner + b"->" + name)
    with open(out, "wb") as raw, gzip.GzipFile(filename="", mode="wb", fileobj=raw, compresslevel=9, mtime=0) as handle:
        handle.write(b"\n".join(lines) + b"\n")
    return len(lines)


class Dex:
    def __init__(self, data: bytes):
        self.data = data
        head = struct.unpack_from("<12I", data, 56)
        self.strings, self.string_at, self.types, self.type_at, _, self.proto_at = head[:6]
        self.methods, self.method_at, self.classes, self.class_at = head[8:12]
        self.shapes: Dict[int, bytes] = {}

    def string(self, index: int) -> bytes:
        at = struct.unpack_from("<I", self.data, self.string_at + 4 * index)[0]
        while self.data[at] & 0x80:
            at += 1
        return self.data[at + 1:self.data.index(b"\0", at + 1)]

    def type(self, index: int) -> bytes:
        return self.string(struct.unpack_from("<I", self.data, self.type_at + 4 * index)[0])

    def defined(self) -> List[int]:
        return [struct.unpack_from("<I", self.data, self.class_at + 32 * i)[0] for i in range(self.classes)]

    def shape(self, index: int) -> bytes:
        known = self.shapes.get(index)
        if known is None:
            _, back, at = struct.unpack_from("<3I", self.data, self.proto_at + 12 * index)
            taken = struct.unpack_from("<%dH" % struct.unpack_from("<I", self.data, at)[0], self.data, at + 4) if at else ()
            known = self.shapes[index] = b"(" + b"".join(map(self.type, taken)) + b")" + self.type(back)
        return known

    def owners(self) -> List[int]:
        return [struct.unpack_from("<H", self.data, self.method_at + 8 * i)[0] for i in range(self.methods)]


def section(kind: int, body: bytes) -> Tuple[int, bytes, int]:
    return kind, zlib.compress(body, 9), len(body)


def profile(dexes: List[Tuple[str, bytes]], lines: Iterable[bytes]) -> Tuple[bytes, int, int, int]:
    classes, methods = parse(lines)
    wanted = classes | set(methods)
    total = sum(map(len, methods.values()))
    table, types, bodies = [], [], []
    seen: Set[bytes] = set()
    got_classes = got_methods = 0
    for name, data in dexes:
        dex = Dex(data)
        here = {}
        for index in dex.defined():
            title = dex.type(index)
            if title in wanted and title not in seen:
                here[index] = title
                seen.add(title)
        loaded = sorted(index for index, title in here.items() if title in classes)
        hot: Dict[int, int] = {}
        owners = dex.owners() if any(title in methods for title in here.values()) else []
        for index, title in here.items():
            asked = methods.get(title)
            if not asked:
                continue
            for at in range(bisect.bisect_left(owners, index), bisect.bisect_right(owners, index)):
                shape, word = struct.unpack_from("<HI", data, dex.method_at + 8 * at + 2)
                bits = asked.get(dex.string(word) + dex.shape(shape))
                if bits:
                    hot[at] = bits
        if not loaded and not hot:
            continue
        slot = len(table)
        key = b"base.apk" if name == "classes.dex" else b"base.apk!" + name.encode()
        table.append(struct.pack("<IIIH", zlib.crc32(data) & 0xffffffff, dex.types, dex.methods, len(key)) + key)
        if loaded:
            steps = [now - before for before, now in zip([0] + loaded, loaded)]
            types.append(struct.pack("<HH%dH" % len(steps), slot, len(steps), *steps))
        if hot:
            marks = bytearray((2 * dex.methods + 7) // 8)
            tail, before = [], 0
            for at in sorted(hot):
                for order, flag in enumerate((STARTUP, AFTER)):
                    if hot[at] & flag:
                        bit = order * dex.methods + at
                        marks[bit >> 3] |= 1 << (bit & 7)
                tail += [at - before, 0]
                before = at
            body = struct.pack("<H", HOT | STARTUP | AFTER) + bytes(marks) + struct.pack("<%dH" % len(tail), *tail)
            bodies.append(struct.pack("<HI", slot, len(body)) + body)
        got_classes += len(loaded)
        got_methods += len(hot)
    parts = [section(0, struct.pack("<H", len(table)) + b"".join(table)), section(2, b"".join(types)), section(3, b"".join(bodies))]
    at = 12 + 16 * len(parts)
    head = b"pro\x00015\x00" + struct.pack("<I", len(parts))
    for kind, packed, size in parts:
        head += struct.pack("<4I", kind, at, len(packed), size)
        at += len(packed)
    return head + b"".join(packed for _, packed, _ in parts), got_classes, got_methods, total


def for_apk(apk) -> Tuple[bytes, int, int, int]:
    names = sorted((name for name in apk.names() if DEX.match(name)), key=lambda name: int(DEX.match(name).group(1) or 1))
    with gzip.open(LIST, "rb") as handle:
        return profile([(name, apk.read(name)) for name in names], handle)
