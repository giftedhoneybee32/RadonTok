# RadonTok 1.0 Open Beta

RadonTok — кастомный клиент TikTok для Android на базе [MargyT 3.0](https://git.narez.xyz/narezany/MargyT) от **narezany**.
Модификацию выпускает **GiftedHoneyBee33**. Автор MargyT не участвует в выпуске RadonTok.

[Telegram RadonTok](https://t.me/RadonTok) · [Репозиторий](https://github.com/giftedhoneybee32/RadonTok) · [Релизы](https://github.com/giftedhoneybee32/RadonTok/releases)

| Параметр | Значение |
|---|---|
| Версия | 1.0 Open Beta |
| Внутренняя сборка | CytokinesisRTok 1.0 (BetaRTok) |
| versionCode | `2024709034` |
| База TikTok | 47.9.3 |
| Пакет Android | `com.zhiliaoapp.musically` |

В этой версии доступны Liquid Glass, графитово-циановая палитра, иконки Rn 86, настройки приватности и регионов, праздничные темы, быстрая панель громкости и экспорт настроек одним файлом.

## Оригинальный проект

[MargyT](https://git.narez.xyz/narezany/MargyT) · [Канал автора](https://t.me/margytiktok) · [Форум](https://t.me/margeletforum) · [Margy Store](https://margy.narez.xyz)

Исходный код распространяется по [GPL-3.0](LICENSE) с [дополнительными условиями](ADDITIONAL-TERMS.md). Ссылки и поддержка narezany сохранены в настройках мода.

## How the build works

The short version: **the apk is never taken apart.** No apktool, no aapt2,
nothing that rebuilds a resource table it did not write. The build edits the
bytes that have to change and copies everything else across exactly as it found
it.

| what | how |
|---|---|
| the zip | rewritten entry by entry, each one still compressed the way it arrived; `resources.arsc` stays stored and four-byte aligned |
| `AndroidManifest.xml` | parsed and rebuilt by `margyt/axml.py`, which round-trips aapt2's own output byte for byte |
| `resources.arsc` | read to find where things live, and written only in place: a colour repainted where it lies, never a byte moved |
| the icon | the files behind the existing resource are replaced, so no new id is ever needed |
| the accent | `margyt/palette.py` moves the whole family of reds onto the chosen colour, in the table and in every compiled xml that draws one |
| the theme | `margyt/nightly.py` reads the style table to find which colours TikTok itself repaints between light and dark, and writes that set into the mod |
| the dex | the files that hold something worth rewriting go through baksmali and smali; the rest are copied |
| the mod | javac and d8, in as the next `classesN.dex` — the run has to be unbroken or the runtime stops reading |
| the landing sites | every static a rewrite points at is checked against the mod's own dex before the apk is written: smali assembles a call to a method nobody wrote without a word, and the runtime only finds out on the screen that reaches it |

Five files in `inject/java/` are written by the build rather than by hand —
`Version`, `Baked`, `Nightly`, `Anchors`, `Emblem` and `Icons` — and each says
so at the top. They hold what only the apk in front of the build can know: what
it calls itself, what colour it was baked with, which colours are themed, and
where the methods the mod hands calls back to actually live.

The package name stays TikTok's. Renaming it is what made the earlier version of
this repository hard to trust: provider authorities collide with the official
app, the OAuth redirect scheme ends up claimed twice, and every
`com.zhiliaoapp.musically.something` string inside fifty-two dex files becomes
half true. The cost of keeping it is that the two cannot be installed side by
side — the signature differs, so Android will not put this one over the
official app, and the official app has to go first.

The one permission the build adds is `REQUEST_INSTALL_PACKAGES`, and only
because the mod offers its own updates.

## Building it yourself

You need a JDK (17 or newer) and Python 3. Nothing else: smali, d8, android.jar
and the signer are downloaded into `tools/` on the first run, each pinned to a
version. And a **universal** apk of TikTok **47.9.3**, the version the current
patches are written against — on APKMirror the variant of type **APK**, not
**BUNDLE**, `arm64-v8a`, `nodpi`. A split has no resource table of its own to
read. The exact apk the releases are built from is also at
`https://margy.narez.xyz/original/tiktok-47-9-3.apk`.

```bash
git clone https://github.com/giftedhoneybee32/RadonTok.git
cd RadonTok
MARGYT_ART=1 ./build.sh path/to/tiktok-47-9-3.apk
```

`MARGYT_ART=1` is how the releases are built: with the runtime hooks described
above. Without it everything is done by rewriting the bytecode, as it was
before 2.5.

The apk lands in `build/`. Reaching the colour where it actually lives means
opening most of the dex files rather than a handful, so the first build is
minutes of taking them apart and putting them back, several at a time and as
many as the machine has memory for.

The builds after it are shorter, because three things are kept in
`~/.cache/margyt-dex`: every dex taken apart, every patched dex under a name
made from what was rewritten in it, and which of those a given set of rules
led to. Change only the mod's Java and no dex is opened at all; change one
hook and every dex is rewritten again but only the ones that came out
different are reassembled. `MARGYT_NO_CACHE=1` ignores all of it,
`MARGYT_WORKERS` says how many dex files to do at once.

```
==> Opening the apk
    26151 entries
    package com.zhiliaoapp.musically, staying as it is
    minSdk 23, dex 035
==> The accent colour
    #FE2C55
==> Rewriting the bytecode
    38 of 52 dex files mention it
    classes22.dex: 21 (getSimCountryIso x1, getSimState x10, ...)
```

To move the brand colour everywhere, including the pictures the palette cannot
reach while the app runs:

```bash
./build.sh path/to/tiktok.apk --accent 38BFF8
```

Everything the build produces is made for the apk's own minSdk, and it checks:
a dex assembled for a newer api is stamped with a newer format, and an Android
that does not know that format refuses the whole app rather than the one file.
TikTok's is dex 035, back to Android 6 — which is not where this would have been
noticed.

If a rewrite matches nothing where it must match something, the build stops
rather than handing you an apk that quietly does nothing.

## Tests

Generate the test fixture locally with Android SDK Build Tools and an Android platform JAR.
The repository includes its sources in `tests/fixture/`.

```bash
bash tests/make_fixture.sh /path/to/aapt2 /path/to/android.jar
python3 -m unittest discover tests
```

## What this repository does not contain

- **TikTok's apk**, and nothing derived from it: not the resources, not the
  smali. It is someone else's proprietary code and it is not ours to
  redistribute. The build needs the apk; you bring your own.
- **A signing key.** uber-apk-signer uses its own debug one. Ship the result to
  anyone and they will have to uninstall before they can take an update signed
  by a different key.

## Files here

| | |
|---|---|
| `build.sh` | the whole thing, one command |
| `margyt/axml.py` | binary XML: parse, edit, write |
| `margyt/arsc.py` | the resource table, read and patched in place |
| `margyt/apkzip.py` | the zip, rewritten entry by entry |
| `margyt/dexpatch.py` | every rewrite, and what it is anchored on |
| `margyt/palette.py` | which colours the accent takes over, and what it turns them into |
| `margyt/nightly.py` | which colours TikTok itself repaints between light and dark |
| `margyt/icon.py` | the icon, replaced file by file |
| `margyt/png.py` | just enough PNG to resize an icon, so Pillow is not needed |
| `margyt/vector.py` | vector drawables, compiled without aapt2 |
| `margyt/plugin.py` | packs a folder into an `.mtp`, with the same pinned toolchain |
| `margyt/delta.py` | makes and applies `.mpatch` updates |
| `native/margyhook/` | the runtime hook library, built on LSPlant |
| `third_party/lsplant/` | the built library and the licences of what it links |
| `server/` | the MargyT server: badges, frames, gifts, coins, codes, hotfixes, the Telegram bot |
| `patcher/` | the old Margy Patcher, and `catalog.json`, the list of releases Margy Store reads |
| `inject/java/` | the mod itself: its screen, and the methods the rewrites land in |
| `version.json` | what the latest release is, read from here by every install |
| `docs/plugins.md` | the plugin format, the hooks, and the honest part about safety |
| `docs/mtui.md` | the `.mtui` interface style format |
| `examples/hello/` | a plugin small enough to read in a minute |
| `icons/` | the Material icons the settings screen draws, Apache 2.0 |
| `icon_out/` | the app icon: the 512px master the build scales from, and the density set |
| `tests/` | test fixture sources and assertions |

`margyt/dexpatch.py` is the file to read before moving the mod to a newer
TikTok. Everything else is either ours outright or finds its own targets; the
rewrites are the part that has to find them again in a rebuilt apk.

## Licence

- **Original project:** MargyT by `narezany` ([https://git.narez.xyz/narezany/MargyT](https://git.narez.xyz/narezany/MargyT))
- **Fork & modifications:** RadonTok by **GiftedHoneyBee33**

GPL-3.0-or-later, with additional terms under its section 7 that are in
[ADDITIONAL-TERMS.md](ADDITIONAL-TERMS.md). The short version: fork it, change
it, ship it, but leave the screen that names the author and asks for support
where people can see it, and say that your build is yours rather than his.

Up to 0.23.2 this was MIT and those copies stay MIT.

TikTok's apk is not here and its terms are its own: this repository is patches,
not a redistribution.

The Material icons under `icons/` are Google's, Apache 2.0. The Ysabeau and
Commissioner fonts of the Margy design are under the SIL Open Font License, with
the texts next to them in `assets/fonts/`.
