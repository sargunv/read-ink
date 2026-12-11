#!/usr/bin/env python3
"""Generates ink's InkIcons.kt from the SVG glyphs in ./svg.

Usage, from the repository root:

    python3 ink/tools/icons/generate.py
    mise run fix    # ktfmt the generated file

To add a glyph, draw it on the same grid as the others, save it as
svg/<kebab-name>.svg, add a one-line description to DESCRIPTIONS below and run
the two commands. The property is the PascalCase file name (chevron-right.svg
becomes InkIcons.ChevronRight). A glyph that points along the reading direction
(back, forward, a horizontal arrow) goes in MIRRORED too, so it flips in
right-to-left layouts.

The SVGs follow the Paper icon rules, which this script checks:

- viewBox 0 0 24 24; root defaults fill="none" stroke="currentColor"
  stroke-width="1.5" stroke-linecap="square" stroke-linejoin="miter"
  stroke-miterlimit="10".
- One <g transform="translate(0.25 0.25)"> holding <path> and <circle>
  elements. The quarter-unit shift is what puts a 1.5-unit stroke on whole
  device pixels at 2 px per unit; ink re-derives it for other grids.
- Elements may set fill="currentColor", stroke="none", stroke-linecap and
  stroke-linejoin.
- A knockout (style="stroke:#fff", the paper colour) may follow a filled
  element. It must be horizontal and vertical lines with square caps; they
  become holes in the filled element, so the glyph stays one colour and the
  Icon tint applies to all of it.

Only the Python standard library is used.
"""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
SVG_DIR = HERE / "svg"
OUT = (
    HERE.parent.parent
    / "src/main/kotlin/dev/sargunv/ink/icons/InkIcons.kt"
)

NS = "{http://www.w3.org/2000/svg}"

ROOT_DEFAULTS = {
    "viewBox": "0 0 24 24",
    "fill": "none",
    "stroke": "currentColor",
    "stroke-width": "1.5",
    "stroke-linecap": "square",
    "stroke-linejoin": "miter",
    "stroke-miterlimit": "10",
}
SNAP = "translate(0.25 0.25)"
STROKE_WIDTH = 1.5
KNOCKOUT_COLORS = {"#fff", "#ffffff", "white", "var(--paper)"}

# One line per glyph: what it shows and what it is conventionally for. Keep
# these generic; ink is not tied to one app.
# Glyphs that point along the reading direction, drawn mirrored in right-to-left layouts.
MIRRORED = {
    "arrow-left",
    "arrow-right",
    "back",
    "browser",
    "chevron-left",
    "chevron-right",
    "forward",
    "undo",
}

DESCRIPTIONS = {
    "add": "A plus sign: add or create.",
    "alert": "An exclamation mark in a ring: an error or warning.",
    "arrow-down": "A downward arrow: scroll to the end, or move down.",
    "arrow-left": "A leftward arrow: previous. The same drawing as [Back].",
    "arrow-right": "A rightward arrow: next.",
    "arrow-up": "An upward arrow: scroll to the top, or move up.",
    "article": "A page with lines of text: a document, or a full-text view.",
    "article-on": "A filled page with knocked-out lines of text: [Article] when on.",
    "back": "A leftward arrow: go back, as on Android and Kindle. The same drawing as [ArrowLeft].",
    "bell": "A bell: notifications.",
    "bell-off": "A struck-through bell: notifications off.",
    "bookmark": "A bookmark ribbon.",
    "browser": "A box with an arrow leaving its corner: open elsewhere, such as in a browser.",
    "check": "A check mark: chosen or done.",
    "chevron-down": "A downward chevron: expand, or open a list of values.",
    "chevron-left": "A leftward chevron: previous page.",
    "chevron-right": "A rightward chevron: a collapsed group. The same drawing as [Forward].",
    "chevron-up": "An upward chevron: collapse.",
    "clear": "Lines of text with a cross: clear content.",
    "close": "A cross: close or dismiss.",
    "copy": "Two overlapping squares: copy.",
    "delete": "A bin: delete or remove.",
    "display": "A half-filled circle: display settings, or refresh the screen.",
    "download": "An arrow into a tray: download or save.",
    "edit": "A pencil: edit or rename.",
    "eye": "An eye: show, such as a password.",
    "eye-off": "A struck-through eye: hide, such as a password.",
    "feed": "A dot with two arcs: a feed or broadcast source.",
    "fit": "Four corners: fit to the screen, or actual size.",
    "fold": "Two chevrons pointing together: collapse all.",
    "folder": "A folder: a folder or group.",
    "folder-add": "A folder with a plus sign: new folder or group.",
    "folder-move": "A folder with an arrow: move to a folder or group.",
    "forward": "A rightward chevron at the end of a row: opens a page. The same drawing as [ChevronRight].",
    "globe": "A globe: language, or the web.",
    "help": "A question mark in a ring: help.",
    "hourglass": "An hourglass: working. Drawn static where other systems spin.",
    "image": "A framed landscape: an image.",
    "info": "An i in a ring: information.",
    "key": "A key: a credential or certificate.",
    "listen": "A speaker with sound waves: read aloud, or audio.",
    "listen-on": "A filled speaker with sound waves: [Listen] when on.",
    "mark-above": "An arrow up to a line: apply to everything above.",
    "mark-all-read": "A double check mark: mark everything done or read.",
    "mark-below": "An arrow down to a line: apply to everything below.",
    "menu": "Three horizontal lines: show a list or navigation.",
    "more": "Three vertical dots: more options.",
    "paste": "A clipboard: paste.",
    "people": "Two people: accounts, or a group of people.",
    "person": "A person: an account or profile.",
    "person-add": "A person with a plus sign: add an account or person.",
    "person-off": "A struck-through person: remove an account or person.",
    "play": "A filled triangle: play.",
    "read": "An open envelope: mark read.",
    "search": "A magnifying glass: search.",
    "settings": "An eight-tooth gear: settings.",
    "share": "Three connected dots: share.",
    "skip-back": "A bar and a filled triangle pointing left: first or previous item.",
    "skip-next": "A filled triangle pointing right and a bar: last or next item.",
    "sort": "An up arrow beside a down arrow: sort order.",
    "star": "A five-pointed star: star or favorite.",
    "star-on": "A filled star: [Star] when on, such as starred.",
    "stop": "A filled square: stop.",
    "sync": "Two arrows chasing round a circle: sync or refresh.",
    "undo": "A hooked arrow turning back: undo.",
    "unfold": "Two chevrons pointing apart: expand all.",
    "unread": "A closed envelope: mark unread.",
    "upload": "An arrow out of a tray: upload, or an update available.",
    "video": "A frame with a play triangle: a video.",
}

CAPS = {"square": "Square", "butt": "Butt", "round": "Round"}
JOINS = {"miter": "Miter", "round": "Round", "bevel": "Bevel"}

# SVG path command -> (argument count, PathBuilder method, boolean arg indices).
COMMANDS = {
    "M": (2, "moveTo", ()),
    "m": (2, "moveToRelative", ()),
    "L": (2, "lineTo", ()),
    "l": (2, "lineToRelative", ()),
    "H": (1, "horizontalLineTo", ()),
    "h": (1, "horizontalLineToRelative", ()),
    "V": (1, "verticalLineTo", ()),
    "v": (1, "verticalLineToRelative", ()),
    "C": (6, "curveTo", ()),
    "c": (6, "curveToRelative", ()),
    "S": (4, "reflectiveCurveTo", ()),
    "s": (4, "reflectiveCurveToRelative", ()),
    "Q": (4, "quadTo", ()),
    "q": (4, "quadToRelative", ()),
    "T": (2, "reflectiveQuadTo", ()),
    "t": (2, "reflectiveQuadToRelative", ()),
    "A": (7, "arcTo", (3, 4)),
    "a": (7, "arcToRelative", (3, 4)),
    "Z": (0, "close", ()),
    "z": (0, "close", ()),
}

TOKEN = re.compile(r"[MmLlHhVvCcSsQqTtAaZz]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")


class GlyphError(Exception):
    pass


def num(value: float) -> str:
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    if text in ("-0", ""):
        text = "0"
    return text + "f"


def parse_path(d: str) -> list[tuple[str, list[float]]]:
    """Parses path data into absolute-or-relative commands, expanding repeats."""
    tokens = TOKEN.findall(d)
    if "".join(tokens).replace(" ", "") != re.sub(r"[\s,]", "", d):
        raise GlyphError(f"unparsed characters in path data {d!r}")
    out: list[tuple[str, list[float]]] = []
    i = 0
    cmd = None
    while i < len(tokens):
        if tokens[i] in COMMANDS:
            cmd = tokens[i]
            i += 1
        elif cmd is None:
            raise GlyphError(f"path data does not start with a command: {d!r}")
        count = COMMANDS[cmd][0]
        args = [float(t) for t in tokens[i : i + count]]
        if len(args) != count:
            raise GlyphError(f"{cmd} needs {count} numbers in {d!r}")
        i += count
        out.append((cmd, args))
        if count == 0:
            cmd = None
        elif cmd in "Mm":
            cmd = "L" if cmd == "M" else "l"  # implicit lineto after moveto
    return out


def circle_path(cx: float, cy: float, r: float) -> list[tuple[str, list[float]]]:
    return [
        ("M", [cx - r, cy]),
        ("A", [r, r, 0, 1, 1, cx + r, cy]),
        ("A", [r, r, 0, 1, 1, cx - r, cy]),
        ("Z", []),
    ]


def knockout_holes(cmds: list[tuple[str, list[float]]]) -> list[tuple[str, list[float]]]:
    """Turns square-capped horizontal and vertical lines into hole rectangles."""
    half = STROKE_WIDTH / 2
    holes: list[tuple[str, list[float]]] = []
    x = y = 0.0
    for cmd, args in cmds:
        if cmd == "M":
            x, y = args
            continue
        if cmd == "H":
            nx, ny = args[0], y
        elif cmd == "V":
            nx, ny = x, args[0]
        elif cmd == "L" and (args[0] == x or args[1] == y):
            nx, ny = args
        else:
            raise GlyphError("a knockout may only hold absolute horizontal and vertical lines")
        x0, x1 = sorted((x, nx))
        y0, y1 = sorted((y, ny))
        x0, y0, x1, y1 = x0 - half, y0 - half, x1 + half, y1 + half
        holes += [("M", [x0, y0]), ("H", [x1]), ("V", [y1]), ("H", [x0]), ("Z", [])]
        x, y = nx, ny
    return holes


def element_style(el: ET.Element) -> dict[str, str]:
    style = {k: v for k, v in el.attrib.items()}
    for decl in el.attrib.get("style", "").split(";"):
        if ":" in decl:
            key, value = decl.split(":", 1)
            style[key.strip()] = value.strip()
    return style


def read_glyph(path: Path) -> list[dict]:
    root = ET.parse(path).getroot()
    for key, value in ROOT_DEFAULTS.items():
        if root.attrib.get(key) != value:
            raise GlyphError(f"root {key} must be {value!r}, not {root.attrib.get(key)!r}")
    groups = list(root)
    if len(groups) != 1 or groups[0].tag != NS + "g" or groups[0].attrib.get("transform") != SNAP:
        raise GlyphError(f'the root must hold exactly one <g transform="{SNAP}">')

    paths: list[dict] = []
    for el in groups[0]:
        tag = el.tag.removeprefix(NS)
        style = element_style(el)
        if tag == "path":
            cmds = parse_path(style["d"])
        elif tag == "circle":
            cmds = circle_path(float(style["cx"]), float(style["cy"]), float(style["r"]))
        else:
            raise GlyphError(f"unsupported element <{tag}>")
        for key in style:
            if key not in {"d", "cx", "cy", "r", "fill", "stroke", "stroke-linecap", "stroke-linejoin", "style"}:
                raise GlyphError(f"unsupported attribute {key} on <{tag}>")

        fill = style.get("fill", "none")
        stroke = style.get("stroke", "currentColor")
        if fill not in ("none", "currentColor"):
            raise GlyphError(f"fill must be none or currentColor, not {fill!r}")
        cap = style.get("stroke-linecap", "square")
        join = style.get("stroke-linejoin", "miter")
        if cap not in CAPS or join not in JOINS:
            raise GlyphError(f"unsupported cap {cap!r} or join {join!r}")

        if stroke in KNOCKOUT_COLORS:
            if fill != "none" or cap != "square":
                raise GlyphError("a knockout must be unfilled with square caps")
            target = next((p for p in reversed(paths) if p["fill"]), None)
            if target is None:
                raise GlyphError("a knockout must follow a filled element")
            target["holes"] += knockout_holes(cmds)
            continue
        if stroke not in ("none", "currentColor"):
            raise GlyphError(f"stroke must be none, currentColor or a knockout, not {stroke!r}")
        paths.append(
            {
                "cmds": cmds,
                "fill": fill == "currentColor",
                "stroke": stroke == "currentColor",
                "cap": cap,
                "join": join,
                "holes": [],
            }
        )
    return paths


def emit_commands(cmds: list[tuple[str, list[float]]], indent: str) -> list[str]:
    lines = []
    for cmd, args in cmds:
        _, method, bools = COMMANDS[cmd]
        rendered = [
            ("true" if a else "false") if i in bools else num(a) for i, a in enumerate(args)
        ]
        lines.append(f"{indent}{method}({', '.join(rendered)})")
    return lines


def emit_glyph(paths: list[dict], indent: str) -> list[str]:
    lines: list[str] = []

    def stroke_call(p: dict, filled: bool) -> str:
        args = []
        if p["cap"] != "square":
            args.append(f"cap = StrokeCap.{CAPS[p['cap']]}")
        if p["join"] != "miter":
            args.append(f"join = StrokeJoin.{JOINS[p['join']]}")
        if filled:
            args.append("filled = true")
        return f"stroke({', '.join(args)}) {{" if args else "stroke {"

    for p in paths:
        if not p["fill"] and not p["stroke"]:
            continue
        if p["holes"]:
            # Holes would be stroked too, so the outline and the cut fill are two paths.
            if p["stroke"]:
                lines.append(indent + stroke_call(p, filled=False))
                lines += emit_commands(p["cmds"], indent + "  ")
                lines.append(indent + "}")
            lines.append(indent + "fill(PathFillType.EvenOdd) {")
            lines += emit_commands(p["cmds"] + p["holes"], indent + "  ")
            lines.append(indent + "}")
        elif p["stroke"]:
            lines.append(indent + stroke_call(p, filled=p["fill"]))
            lines += emit_commands(p["cmds"], indent + "  ")
            lines.append(indent + "}")
        else:
            lines.append(indent + "fill {")
            lines += emit_commands(p["cmds"], indent + "  ")
            lines.append(indent + "}")
    return lines


def pascal(name: str) -> str:
    return "".join(part.capitalize() for part in name.split("-"))


def camel(name: str) -> str:
    p = pascal(name)
    return p[0].lower() + p[1:]


HEADER = '''\
// Generated by ink/tools/icons/generate.py from ink/tools/icons/svg. Do not edit by hand.

package dev.sargunv.ink.icons

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The Paper icon set: {count} glyphs drawn for e-ink, each an [ImageVector] built on first use and
 * cached.
 *
 * Glyphs sit on a 24-unit grid with a live area of 3 to 21 units. Open shapes are strokes 1.5 units
 * wide, so a glyph is about as dark as regular interface text beside it, with square caps and miter
 * joins; shapes that are round in life (star, bookmark, speaker, folder) have round joins. Dots,
 * media triangles and "on" states are fills. Everything is drawn in one color, black, which the
 * icon's tint replaces, and knockouts are holes, so a glyph drawn on an inverted (pressed)
 * background stays correct.
 *
 * Pairs show state by fill alone: [Star] and [StarOn], [Article] and [ArticleOn], [Listen] and
 * [ListenOn].
 *
 * Paths are written on whole units and the whole glyph is shifted a quarter unit down and right.
 * Drawn at 2 device pixels per unit (48 px; 25.6 dp at 1.875 px/dp), the 3 px stroke's straight
 * edges then fall on whole pixels and the panel shows them without gray fringes. Ink's `Icon` draws
 * a glyph at a whole number of pixels per unit for the screen density and re-derives the stroke and
 * shift for that grid, so the glyphs are crisp at any density when drawn through it. Drawn some
 * other way, they are crisp at 2 px per unit and slightly soft elsewhere.
 *
 * To add a glyph, see `ink/tools/icons/generate.py`.
 */
public object InkIcons {{
'''


def main() -> int:
    svgs = sorted(SVG_DIR.glob("*.svg"))
    names = [s.stem for s in svgs]
    unknown = sorted(MIRRORED - set(names))
    if unknown:
        print(f"mirrored glyphs not found: {unknown}", file=sys.stderr)
        return 1
    missing = sorted(set(names) - DESCRIPTIONS.keys())
    extra = sorted(DESCRIPTIONS.keys() - set(names))
    if missing or extra:
        print(f"descriptions missing for {missing}, unused for {extra}", file=sys.stderr)
        return 1

    body: list[str] = []
    for svg in svgs:
        name = svg.stem
        try:
            paths = read_glyph(svg)
        except (GlyphError, KeyError, ValueError) as e:
            print(f"{svg.name}: {e}", file=sys.stderr)
            return 1
        prop, field = pascal(name), "_" + camel(name)
        body.append(f"  /** {DESCRIPTIONS[name]} */")
        body.append(f"  public val {prop}: ImageVector")
        body.append("    get() =")
        body.append(f"      {field}")
        mirror = ", autoMirror = true" if name in MIRRORED else ""
        body.append(f'        ?: inkIcon("{prop}"{mirror}) {{')
        body += emit_glyph(paths, "            ")
        body.append("          }")
        body.append(f"          .also {{ {field} = it }}")
        body.append("")
        body.append(f"  private var {field}: ImageVector? = null")
        body.append("")

    text = HEADER.format(count=len(svgs)) + "\n".join(body).rstrip() + "\n}\n"
    OUT.write_text(text)
    print(f"wrote {len(svgs)} glyphs to {OUT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
