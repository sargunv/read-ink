"""Rebuilds ink's bundled fonts (ink/src/main/res/font) from their upstream releases.

Usage, from the repository root (needs fontTools, e.g. in a throwaway venv):

    python3 -m venv "$(mktemp -d)/venv" && . "$_/bin/activate" && pip install fonttools
    python3 ink/scripts/build_fonts.py ink/src/main/res/font

Adobe's Source fonts carry the Reserved Font Name "Source", so their own static
TTFs are copied unmodified. Literata and Atkinson Hyperlegible Next ship as
variable fonts; their static instances are cut here with fontTools, at the
optical sizes Paper uses (Literata text at 12 pt, display at 24 pt).
"""

import io
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

LITERATA = "https://github.com/googlefonts/literata/releases/download/3.103/3.103.zip"
SOURCE_SANS = "https://github.com/adobe-fonts/source-sans/releases/download/3.052R/TTF-source-sans-3.052R.zip"
SOURCE_SERIF = "https://github.com/adobe-fonts/source-serif/releases/download/4.005R/source-serif-4.005_Desktop.zip"
SOURCE_CODE = "https://github.com/adobe-fonts/source-code-pro/releases/download/2.042R-u/1.062R-i/1.026R-vf/TTF-source-code-pro-2.042R-u_1.062R-i.zip"
# Atkinson Hyperlegible Next 2.001, pinned to a google/fonts commit (it has no release download).
ATKINSON = "https://raw.githubusercontent.com/google/fonts/afbb27a87bc4be2b0005e17c144831438e82ab37/ofl/atkinsonhyperlegiblenext/"


def fetch(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "ink-build-fonts"})
    with urllib.request.urlopen(req) as response:
        return response.read()


def set_names(font: TTFont, family: str, style: str, italic: bool) -> None:
    """Names a static instance: the legacy RIBBI pair, plus typographic names when needed."""
    ribbi = style in ("Regular", "Bold")
    sub = ("Italic" if style == "Regular" else f"{style} Italic") if italic else style
    legacy_family = family if ribbi else f"{family} {style}"
    legacy_sub = " ".join(
        part for part in ("Bold" if style == "Bold" else "", "Italic" if italic else "") if part
    ) or "Regular"
    postscript = f"{family.replace(' ', '')}-{sub.replace(' ', '')}"
    name = font["name"]
    keep = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11, 12, 13, 14, 19}
    for record in list(name.names):
        if record.nameID not in keep or record.platformID == 1:
            name.removeNames(nameID=record.nameID, platformID=record.platformID)
    name.setName(legacy_family, 1, 3, 1, 0x409)
    name.setName(legacy_sub, 2, 3, 1, 0x409)
    name.setName(f"{postscript};instance", 3, 3, 1, 0x409)
    name.setName(f"{family} {sub}", 4, 3, 1, 0x409)
    name.setName(postscript, 6, 3, 1, 0x409)
    if not ribbi:
        name.setName(family, 16, 3, 1, 0x409)
        name.setName(sub, 17, 3, 1, 0x409)


def instance(variable: Path, axes: dict, out: Path, family: str, style: str, italic=False):
    font = instancer.instantiateVariableFont(TTFont(variable), axes)
    set_names(font, family, style, italic)
    font.save(out)


def main(out: Path) -> None:
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        zipfile.ZipFile(io.BytesIO(fetch(LITERATA))).extractall(work / "literata")
        variable = work / "literata/fonts/variable"
        roman, italic = variable / "Literata[opsz,wght].ttf", variable / "Literata-Italic[opsz,wght].ttf"
        for opsz, role, styles in (
            (12, "text", (("Regular", 400), ("Medium", 500), ("SemiBold", 600))),
            (24, "display", (("Regular", 400), ("Medium", 500), ("SemiBold", 600))),
        ):
            family = f"Literata {opsz}pt"
            for style, weight in styles:
                axes = {"opsz": opsz, "wght": weight}
                instance(roman, axes, out / f"ink_literata_{role}_{style.lower()}.ttf", family, style)
        instance(
            italic,
            {"opsz": 12, "wght": 400},
            out / "ink_literata_text_italic.ttf",
            "Literata 12pt",
            "Regular",
            italic=True,
        )

        atkinson = "Atkinson Hyperlegible Next"
        (work / "atk.ttf").write_bytes(fetch(ATKINSON + "AtkinsonHyperlegibleNext%5Bwght%5D.ttf"))
        (work / "atk-it.ttf").write_bytes(
            fetch(ATKINSON + "AtkinsonHyperlegibleNext-Italic%5Bwght%5D.ttf")
        )
        prefix = "ink_atkinson_hyperlegible_next"
        instance(work / "atk.ttf", {"wght": 400}, out / f"{prefix}_regular.ttf", atkinson, "Regular")
        instance(work / "atk.ttf", {"wght": 700}, out / f"{prefix}_bold.ttf", atkinson, "Bold")
        instance(
            work / "atk-it.ttf",
            {"wght": 400},
            out / f"{prefix}_italic.ttf",
            atkinson,
            "Regular",
            italic=True,
        )

    copies = {
        SOURCE_SANS: {
            "TTF/SourceSans3-Regular.ttf": "ink_source_sans_3_regular.ttf",
            "TTF/SourceSans3-It.ttf": "ink_source_sans_3_italic.ttf",
            "TTF/SourceSans3-Semibold.ttf": "ink_source_sans_3_semibold.ttf",
            "TTF/SourceSans3-Bold.ttf": "ink_source_sans_3_bold.ttf",
        },
        SOURCE_SERIF: {
            "source-serif-4.005_Desktop/TTF/SourceSerif4-Regular.ttf": "ink_source_serif_4_regular.ttf",
            "source-serif-4.005_Desktop/TTF/SourceSerif4-It.ttf": "ink_source_serif_4_italic.ttf",
            "source-serif-4.005_Desktop/TTF/SourceSerif4-Bold.ttf": "ink_source_serif_4_bold.ttf",
        },
        SOURCE_CODE: {"TTF/SourceCodePro-Regular.ttf": "ink_source_code_pro_regular.ttf"},
    }
    for url, members in copies.items():
        archive = zipfile.ZipFile(io.BytesIO(fetch(url)))
        for member, name in members.items():
            (out / name).write_bytes(archive.read(member))

    for path in sorted(out.glob("*.ttf")):
        font = TTFont(path)
        print(f"{path.name:46} {path.stat().st_size:>8}  {font['name'].getDebugName(4)}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
