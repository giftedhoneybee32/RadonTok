"""Compile Radon settings paths into binary Android VectorDrawable XML assets."""
import struct

from . import axml

# android.R.attr, in resource order. The APK loader resolves typed XML by these IDs.
ATTRS = dict(height=16843093, width=16843097, viewportWidth=16843778,
             viewportHeight=16843779, pathData=16843781, strokeColor=16843782,
             strokeWidth=16843783, strokeLineCap=16843787, strokeLineJoin=16843788)


def vector(data):
    pool = axml.StringPool(list(ATTRS), 0, b"", [])
    xml = axml.Axml(pool, list(ATTRS.values()), [])
    root = xml.make_element("vector")
    path = xml.make_element("path")

    def attr(node, name, kind, value):
        node.attributes.append(axml.Attribute(pool.index(axml.ANDROID_NS), pool.index(name),
                                              axml.NO_ENTRY, 8, 0, kind, value))

    def number(value):
        return struct.unpack("<I", struct.pack("<f", value))[0]

    for key in ("height", "width"):
        attr(root, key, 5, (24 << 8) | 1)  # 24dp
    for key in ("viewportWidth", "viewportHeight"):
        attr(root, key, 4, number(24))
    attr(path, "pathData", axml.TYPE_STRING, pool.index(data))
    attr(path, "strokeColor", 0x1c, 0xffffffff)
    attr(path, "strokeWidth", 4, number(1.75))
    attr(path, "strokeLineCap", 0x10, 1)
    attr(path, "strokeLineJoin", 0x10, 1)
    xml.nodes = [root, path, xml.close_element(path), xml.close_element(root)]
    return xml.build()


def icons(source):
    for line in source:
        name, path = line.strip().split(" ", 1)
        yield "assets/radontok/outline/" + name + ".xml", vector(path)
