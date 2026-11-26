# Lettering

kfdr's names, titles and drawing annotations are set in ISO 3098 type B drafting lettering, a close relative
of GOST 2.304 engineering lettering. The font is built from
[NormStroke](https://github.com/octycs/norm-stroke) by octycs (CC0 1.0), a single-line
font traced from the ISO 3098 sheet on Wikimedia Commons.

NormStroke exists only as pen paths, so `generate.py` strokes them into outlines:

- **Stroke:** a round pen of width d = h / 10, as the standard specifies for type B.
- **Slant:** 15°, applied before stroking so the pen stays round.
- **Spacing:** tightened to the standard's a = 2d.
- **Added glyphs:** `·` `–` `—` `…` `‹` `›` `°` `−`, curly quotes, and `ą` `ę` `Ę` `ś` `ź` `ż` `Ł`,
  composed from NormStroke's own accents. NormStroke lacks them; the app or its users' item names
  need them.

## Rebuilding

```sh
python3 -m venv /tmp/lettering && /tmp/lettering/bin/pip install fonttools skia-pathops
/tmp/lettering/bin/python tools/lettering/generate.py
```

The output, `shared/src/commonMain/composeResources/font/normstroke_slanted.ttf`, is committed, so
building the app does not need Python.

`NormStroke_pseudoclosed.ttf` is the upstream source file, unmodified.
