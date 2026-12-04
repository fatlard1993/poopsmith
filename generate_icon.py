#!/usr/bin/env python3
"""Generate Poopsmith's mod menu icon: a cow leaning in from the edge of the
frame, eyes sliding sideways at the mod's own poop pile sat on the grass beside
it, flies buzzing round the pile and a stink wiggling up off it.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite. Deterministic:
re-running produces identical bytes. The cow and the grass are read straight
out of the vanilla Minecraft jar, the pile is the mod's own poop item texture,
and everything is scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""

import glob
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/poopsmith/icon.png")
TEXTURES = os.path.join(HERE, "src/main/resources/assets/poopsmith/textures")

CLEAR = (0, 0, 0, 0)
_JAR = None


def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                row.append((out[i], out[i], out[i], 255))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def scale(pixels, n):
    """Nearest neighbour only: these are pixel textures, never smooth them."""
    return [[px for px in row for _ in range(n)] for row in pixels for _ in range(n)]



def own(name):
    """Read one of the mod's own textures, textures/<name>."""
    with open(os.path.join(TEXTURES, name), "rb") as f:
        return decode_png(f.read())


def paste(canvas, sprite, left, top):
    for y, row in enumerate(sprite):
        for x, px in enumerate(row):
            if px[3] > 0 and 0 <= top + y < len(canvas) and 0 <= left + x < len(canvas[0]):
                canvas[top + y][left + x] = px


def rect(canvas, left, top, width, height, colour):
    for y in range(max(0, top), min(len(canvas), top + height)):
        for x in range(max(0, left), min(len(canvas[0]), left + width)):
            canvas[y][x] = colour


SKY = (0x78, 0xA7, 0xFF, 0xFF)
# A fly is the near-black speck the mod's own fly particles are, with a glint
# of wing either side so it is a fly and not a stray pixel.
FLY = (0x1A, 0x16, 0x14, 0xFF)
WING = (0xEE, 0xF4, 0xFF, 0xFF)
STINK = (0xB4, 0xD8, 0x3C, 0xFF)
HORN = (0xC9, 0xC9, 0xC9, 0xFF)
# One cycle of the stink's sway, in whole texels.
WAVE = (0, 1, 1, 0, -1, -1, 0, 1)
# Fixed, so the icon is byte for byte reproducible.
FLIES = ((64, 48), (118, 58), (118, 22), (62, 18))
GROUND = 96


def cow_head(cow):
    """The temperate cow's head, front on, 14x11 texels: its face and muzzle
    cut from the entity texture, horns and ears stood out to the sides the way
    the model carries them. The left eye's pupil is swapped to its inner side,
    so both eyes slide right, towards what it has just left there."""
    head = [[CLEAR] * 14 for _ in range(11)]
    for y in range(8):
        for x in range(8):
            head[3 + y][3 + x] = cow[6 + y][6 + x]
    head[6][3], head[6][4] = cow[9][7], cow[9][6]
    for y in range(3):
        for x in range(6):
            head[8 + y][4 + x] = cow[34 + y][2 + x]
    for col in (2, 11):
        head[0][col] = cow[2][22]
        for y in (1, 2, 3):
            head[y][col] = HORN
    for cols in ((0, 1, 2), (11, 12, 13)):
        for col in cols:
            head[4][col] = cow[7][1]
            head[5][col] = cow[8][2]
    return head


def fly(canvas, left, top):
    rect(canvas, left, top, 4, 4, FLY)
    rect(canvas, left - 2, top - 2, 2, 2, WING)
    rect(canvas, left + 4, top - 2, 2, 2, WING)


def stink(canvas, left, top, length, phase):
    for i in range(length):
        rect(canvas, left + 4 * WAVE[(i + phase) % len(WAVE)], top + i * 4, 4, 4, STINK)


def build_icon():
    """Grass under a daylight sky; a cow leaning in from the left edge with its
    shoulders off the frame, and the pile it is side-eyeing: the mod in one frame."""
    canvas = [[SKY] * 128 for _ in range(128)]
    side = scale(vanilla("block/grass_block_side.png"), 2)
    for y in range(GROUND, 128):
        for x in range(128):
            canvas[y][x] = side[(y - GROUND) % 32][x % 32]

    cow = vanilla("entity/cow/cow_temperate.png")
    shoulders = [[cow[14 + y][18 + x] for x in range(10)] for y in range(12)]
    paste(canvas, scale(shoulders, 4), 0, 60)
    paste(canvas, scale(cow_head(cow), 4), -4, 24)

    paste(canvas, scale(own("item/poop.png"), 4), 60, 40)
    stink(canvas, 80, 14, 8, 0)
    stink(canvas, 104, 18, 7, 4)
    for left, top in FLIES:
        fly(canvas, left, top)
    return canvas


if __name__ == "__main__":
    icon = build_icon()
    assert len(icon) == 128 and len(icon[0]) == 128, "mod menu icons are 128x128"
    write_png(OUT, icon)
