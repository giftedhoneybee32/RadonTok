"""RadonTok adaptive vectors and PNG assets. Run python -m margyt.artwork."""
from functools import lru_cache
from pathlib import Path
import re

if __package__:
    from . import png
else:
    import png  # Direct invocation from the margyt directory.

GRAPHITE = 0xFF0F172A
CYAN = 0xFF38BDF8
MINT = GRAPHITE  # Resource slot used by icon.replace_everywhere.
VIEWPORT = 108
MASTER_PNG = "icon_out/play/ic_launcher-512.png"
DEFAULT_RASTER = ""

# Keep existing component identifiers stable, including legacy aliases.
STYLES = {
    'grafiti': ('Electric', '0F172A', '67E8F9'),
    'shine': ('Solar', '0F172A', 'FBBF24'),
    'tiktok': ('Coral', '0F172A', 'FB7185'),
    'materialyou': ('Sage', '0F172A', 'A7F3D0'),
    'material3': ('Iris', '0F172A', 'DDD6FE'),
    'doodle': ('Paper', '0F172A', 'F8FAFC'),
    'glitch': ('Neon', '0F172A', 'A3E635'),
    'google': ('Sky', '0F172A', '0369A1'),
    'dotted': ('Slate', '0F172A', 'F1F5F9'),
    'terminal': ('Terminal', '0F172A', '34D399'),
    'yaai': ('Lemon', '0F172A', 'FDE047'),
    'deltamargyt': ('Indigo', '0F172A', 'A5B4FC'),
    'mteam': ('Ocean', '0F172A', '22D3EE'),
    'deled': ('Pearl', '0F172A', 'FFFFFF'),
    'margytcraft': ('Forest', '0F172A', 'CCFBF1'),
    'tigr': ('Amber', '0F172A', 'FB923C'),
    'govno': ('Clay', '0F172A', 'FDBA74'),
    'glamour': ('Rose', '0F172A', 'F9A8D4'),
    'tilcayo': ('Sand', '0F172A', 'FEF3C7'),
    'margyrialyou': ('Mint', '0F172A', '5EEAD4'),
    'margyrial3': ('Violet', '0F172A', 'C4B5FD'),
    'classic': ('RadonTok', '0F172A', '38BDF8'),
    'vicecity': ('Dusk', '0F172A', 'F0ABFC'),
    'party': ('Frost', '0F172A', 'BAE6FD'),
    'meitok': ('Ice', '0F172A', 'D6F8FF'),
    'margyblox': ('Cherry', '0F172A', 'FF9BAC'),
    'backrooms': ('Honey', '0F172A', 'FFD374'),
    'okoshko': ('Azure', '0F172A', '38BFF8'),
}


@lru_cache(None)
def _source():
    image = png.decode((Path(__file__).resolve().parents[1] / 'assets/radontok/icon.png').read_bytes())
    if (image.width, image.height) != (2048, 2048):
        raise ValueError('Expected the 2048 px RadonTok master')
    # Extract ink coverage from green, suppressing JPEG noise on the navy background.
    levels = bytes(max(0, min(255, round((v - 32) * 255 / 154))) for v in range(256))
    ink = image.pixels[1::4].translate(levels)
    # Move the isolated atomic number into the safe circle without scaling the type.
    rows = [bytearray(2048) for _ in range(2048)]
    for y in range(100, 370):
        rows[y + 283][534:894] = ink[y*2048+80:y*2048+440]
    for y in range(740, 1410):
        rows[y][660:1400] = ink[y*2048+660:y*2048+1400]
    return rows


@lru_cache(None)
def _ink(size, adaptive):
    # Centre the three lines together. Android displays 72 of 108 adaptive dp.
    span = 2310 if adaptive else 1540
    cx, cy = 967, 902
    bounds = [round((i / size - .5) * span) for i in range(size+1)]
    rows = _source()
    mask = bytearray(size*size)
    for y, (top, bottom) in enumerate(zip(bounds, bounds[1:])):
        if bottom < -500 or top > 500:
            continue
        band = rows[cy+top:cy+bottom]
        for x, (left, right) in enumerate(zip(bounds, bounds[1:])):
            if right < -420 or left > 420:
                continue
            total = sum(sum(row[cx+left:cx+right]) for row in band)
            mask[y*size+x] = round(total / ((bottom-top)*(right-left)))
    return bytes(mask)


def _vector():
    # Android vector fallback uses the same adaptive mask at xxxhdpi.
    mask = _ink(432, True)
    runs = []
    for y in range(432):
        for run in re.finditer(rb'[\x80-\xff]+', mask[y*432:(y+1)*432]):
            runs.append(f'M{run.start()/4:g},{y/4:g}h{(run.end()-run.start())/4:g}v.25H{run.start()/4:g}Z')
    return ''.join(runs)


BACKGROUND = [(GRAPHITE, 'M0,0 h108 v108 h-108 z')]
GLYPH = [(CYAN, _vector())]
COMBINED = BACKGROUND + GLYPH


def render(size, bg="0F172A", fg="38BDF8", *, layer="full", round_icon=False):
    back, front = bytes.fromhex(bg), bytes.fromhex(fg)
    if layer == "background":
        pixels = (back + bytes([255])) * size**2
    else:
        mask = _ink(size, layer != "full")
        if layer == "foreground":
            palette = [front + bytes([i]) for i in range(256)]
        else:
            palette = [bytes(round(a+(b-a)*i/255) for a,b in zip(back, front)) + bytes([255])
                       for i in range(256)]
        pixels = bytearray().join(palette[i] for i in mask)
    return png.encode(png.Image(size, size, pixels))


def generate(root):
    out = root / "icon_out"
    launcher = root / "icons/launcher"
    launcher.mkdir(parents=True, exist_ok=True)
    (out / "play").mkdir(parents=True, exist_ok=True)
    for density, size in zip(("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"), (48,72,96,144,192)):
        folder = out / ("mipmap-" + density)
        folder.mkdir(exist_ok=True)
        for layer in ("background", "foreground"):
            (folder / f"ic_launcher_{layer}.png").write_bytes(render(size*9//4, layer=layer))
        (folder / "ic_launcher.png").write_bytes(render(size))
        (folder / "ic_launcher_round.png").write_bytes(render(size, round_icon=True))
    (root / MASTER_PNG).write_bytes(render(512))
    (out / "play/ic_launcher-512-round.png").write_bytes(render(512, round_icon=True))
    (out / "margyt-1024.png").write_bytes(render(1024))
    (out / "margyt-1024-glyph.png").write_bytes(render(1024, layer="foreground"))
    for key, (_, bg, fg) in STYLES.items():
        (launcher / (key + ".png")).write_bytes(render(512 if key == "classic" else 192, bg, fg))


if __name__ == "__main__":
    generate(Path(__file__).resolve().parents[1])
