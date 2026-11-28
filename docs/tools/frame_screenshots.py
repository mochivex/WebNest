#!/usr/bin/env python3
"""
WebNest Repository Visual Asset & Screenshot Framing Pipeline
-------------------------------------------------------------
Requirements: Python 3 + ImageMagick (`convert`, `identify`)
  - Termux: pkg install python imagemagick
  - Linux : sudo apt install python3 imagemagick

Generates / updates:
  - docs/assets/logo/logo-512.png, logo-256.png
  - docs/assets/banner/hero-banner.png (1600x500)
  - docs/assets/banner/social-preview.png (1280x640)
  - docs/assets/screenshots/framed/01-home.png .. 10-lock.png
  - docs/assets/screenshots/framed/hero-collage.png
  - docs/assets/screenshots/framed/dark-light-pair.png
  - docs/assets/screenshots/framed/feature-strip.png
"""

from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "docs" / "assets" / "screenshots" / "raw"
FRAMED_DIR = ROOT / "docs" / "assets" / "screenshots" / "framed"
LOGO_DIR = ROOT / "docs" / "assets" / "logo"
BANNER_DIR = ROOT / "docs" / "assets" / "banner"

SRC_LOGO = ROOT / "app" / "src" / "main" / "res" / "drawable" / "img_launcher_icon_1795518301570.jpg"
SRC_BANNER = ROOT / "app" / "src" / "main" / "res" / "drawable" / "img_hero_banner_1795518303346.jpg"
FONT_DISPLAY = ROOT / "app" / "src" / "main" / "res" / "font" / "space_grotesk.ttf"
FONT_UI = ROOT / "app" / "src" / "main" / "res" / "font" / "plus_jakarta_sans.ttf"
FONT_MONO = ROOT / "app" / "src" / "main" / "res" / "font" / "jetbrains_mono.ttf"

MAX_BYTES = 295 * 1024  # Keep every asset comfortably under 300 KB

SCREENS = [
    ("01-home", "Home Dashboard", "Greeting, Continue card, 4-stat bar & Quick actions", "#5F6DF2", "HOME"),
    ("02-projects", "Projects Library", "Search, categories, collections, grid/list & + New FAB", "#1E9E75", "LIBRARY"),
    ("03-import", "Smart Importer", "ZIP, GitHub branch import, AI Paste & Starter Templates", "#DF742B", "IMPORT"),
    ("04-runner", "Isolated WebApp Runner", "Synthetic local origin sandbox & hardware prompt gates", "#56B4F9", "RUNTIME"),
    ("05-editor-home", "Editor Studio Hub", "New Playground hero, quick tiles & Recent sessions", "#A788F5", "EDITOR"),
    ("06-playground", "Live HTML/CSS/JS Playground", "Sora + TextMate editor, split preview & Symbol bar", "#5F6DF2", "PLAYGROUND"),
    ("07-project-ide", "Multi-Tab Project IDE", "File tree, Find & Replace, Emmet, Version History & Diff", "#1E9E75", "IDE"),
    ("08-server", "Local HTTP Server & Tunnel", "LAN QR code, Wi-Fi PIN auth, Remote Console & SSH share", "#56B4F9", "SERVER"),
    ("09-appearance", "Soft Clay 3D Customization", "8+ theme bundles, accents, fonts, wallpapers & depth", "#A788F5", "THEME"),
    ("10-lock", "Security Vault & Backup", "Biometric / PIN lock, Incognito mode & ZIP portability", "#3B49C8", "SECURITY"),
]


def run(cmd: list[str]) -> None:
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"Command failed: {' '.join(cmd)}\n{res.stderr}")


def ensure_under_limit(path: Path, max_bytes: int = MAX_BYTES) -> None:
    if not path.exists():
        return
    if path.stat().st_size <= max_bytes:
        return
    # Quantize palette smoothly for crisp PNGs under 300 KB
    for colors in (256, 192, 128, 96):
        tmp = path.with_suffix(".opt.png")
        run([
            "convert", str(path),
            "-strip",
            "-dither", "FloydSteinberg",
            "-colors", str(colors),
            f"PNG8:{tmp}",
        ])
        if tmp.stat().st_size <= max_bytes or colors == 96:
            tmp.replace(path)
            break
        tmp.unlink(missing_ok=True)


def generate_logos() -> None:
    LOGO_DIR.mkdir(parents=True, exist_ok=True)
    for size, radius in ((512, 118), (256, 59)):
        out = LOGO_DIR / f"logo-{size}.png"
        mask_cmd = [
            "convert",
            str(SRC_LOGO),
            "-resize", f"{size}x{size}^",
            "-gravity", "center",
            "-extent", f"{size}x{size}",
            "(",
            "-size", f"{size}x{size}", "xc:none",
            "-fill", "white",
            "-draw", f"roundrectangle 0,0 {size-1},{size-1} {radius},{radius}",
            ")",
            "-alpha", "off",
            "-compose", "CopyOpacity",
            "-composite",
            "-strip",
            str(out),
        ]
        run(mask_cmd)
        ensure_under_limit(out)
        print(f"Generated {out.relative_to(ROOT)} ({out.stat().st_size // 1024} KB)")


def generate_banner(width: int, height: int, out_name: str, is_social: bool = False) -> None:
    BANNER_DIR.mkdir(parents=True, exist_ok=True)
    out = BANNER_DIR / out_name
    tmp_bg = BANNER_DIR / f".tmp_{out_name}"
    logo_256 = LOGO_DIR / "logo-256.png"

    # Build Soft Clay deep indigo hero background blending existing hero art on the right
    fade_w = int(width * 0.62)
    run([
        "convert",
        "-size", f"{width}x{height}",
        "gradient:#0D1328-#18234A",
        "(",
        str(SRC_BANNER),
        "-resize", f"{int(width*0.64)}x{height}^",
        "-gravity", "center",
        "-extent", f"{int(width*0.64)}x{height}",
        "-modulate", "90,108,100",
        "(",
        "-size", f"{int(width*0.64)}x{height}",
        "gradient:#000000-#FFFFFF",
        "-rotate", "-90",
        "-resize", f"{int(width*0.64)}x{height}!",
        ")",
        "-alpha", "off",
        "-compose", "CopyOpacity",
        "-composite",
        ")",
        "-gravity", "east",
        "-compose", "Over",
        "-composite",
        # Soft translucent veil so left typography pops effortlessly
        "-fill", "rgba(11,16,33,0.42)",
        "-draw", f"rectangle 0,0 {fade_w},{height}",
        # Subtle glowing accent orbs
        "-fill", "rgba(95,109,242,0.22)",
        "-draw", f"circle {int(width*0.18)},{int(height*0.22)} {int(width*0.32)},{int(height*0.22)}",
        str(tmp_bg),
    ])

    logo_size = 180 if not is_social else 164
    lx = 86 if not is_social else 76
    ly = (height - logo_size) // 2 - (10 if is_social else 0)
    tx = lx + logo_size + 46
    title_y = ly + 56 if not is_social else ly + 50
    sub_y = title_y + 52
    pill_y = sub_y + 42

    cmd = [
        "convert", str(tmp_bg),
        "(", str(logo_256), "-resize", f"{logo_size}x{logo_size}", ")",
        "-geometry", f"+{lx}+{ly}",
        "-compose", "Over", "-composite",
        # Soft border highlight around card edges
        "-stroke", "rgba(255,255,255,0.14)", "-strokewidth", "2", "-fill", "none",
        "-draw", f"roundrectangle 14,14 {width-15},{height-15} 34,34",
        "-stroke", "none",
        # Main Title
        "-font", str(FONT_DISPLAY), "-pointsize", "72" if not is_social else "64",
        "-fill", "#F6F8FF",
        "-annotate", f"+{tx}+{title_y}", "WebNest",
        # Subtitle
        "-font", str(FONT_UI), "-pointsize", "26" if not is_social else "23",
        "-fill", "#C8D2F8",
        "-annotate", f"+{tx}+{sub_y}", "Offline HTML/CSS/JS Studio, Code Editor & Local Server for Android",
    ]

    pills = [
        ("Offline WebView Sandbox", "#5F6DF2"),
        ("Sora + TextMate IDE", "#1E9E75"),
        ("Local HTTP + SSH Tunnel", "#DF742B"),
    ]
    px = tx
    for label, color in pills:
        pw = int(len(label) * 11.4 + 34)
        cmd += [
            "-fill", color,
            "-draw", f"roundrectangle {px},{pill_y} {px+pw},{pill_y+40} 20,20",
            "-font", str(FONT_UI), "-pointsize", "17",
            "-fill", "#FFFFFF",
            "-annotate", f"+{px+16}+{pill_y+26}", label,
        ]
        px += pw + 14

    if is_social:
        cmd += [
            "-font", str(FONT_MONO), "-pointsize", "18",
            "-fill", "#93A4DC",
            "-annotate", f"+{tx}+{pill_y+82}", "github.com/mochivex/WebNest  •  MIT Licensed  •  Zero Tracking",
        ]

    cmd += ["-strip", str(out)]
    run(cmd)
    tmp_bg.unlink(missing_ok=True)
    ensure_under_limit(out)
    print(f"Generated {out.relative_to(ROOT)} ({out.stat().st_size // 1024} KB)")


def find_raw_image(screen_id: str) -> Path | None:
    for ext in ("png", "jpg", "jpeg", "webp"):
        candidate = RAW_DIR / f"{screen_id}.{ext}"
        if candidate.exists():
            return candidate
    return None


def make_placeholder_screen(screen_id: str, title: str, subtitle: str, accent: str, tag: str, dark: bool = False) -> Path:
    tmp = FRAMED_DIR / f".ph_{screen_id}_{'dark' if dark else 'light'}.png"
    bg = "#12182C" if dark else "#F2F4FC"
    card = "#1D2642" if dark else "#FFFFFF"
    card2 = "#242F52" if dark else "#E8ECF9"
    fg = "#F4F6FF" if dark else "#1B2138"
    muted = "#9BA8D1" if dark else "#5D6687"

    run([
        "convert",
        "-size", "400x820", f"xc:{bg}",
        # Top header bar
        "-fill", accent,
        "-draw", "roundrectangle 22,26 138,54 14,14",
        "-font", str(FONT_MONO), "-pointsize", "12", "-fill", "#FFFFFF",
        "-annotate", "+36+45", tag,
        # Placeholder notice pill
        "-fill", "#DF742B",
        "-draw", "roundrectangle 214,26 378,54 14,14",
        "-font", str(FONT_MONO), "-pointsize", "11", "-fill", "#FFFFFF",
        "-annotate", "+228+45", "PLACEHOLDER",
        # Title & Subtitle
        "-font", str(FONT_DISPLAY), "-pointsize", "21", "-fill", fg,
        "-annotate", "+24+100", title,
        "-font", str(FONT_UI), "-pointsize", "13", "-fill", muted,
        "-annotate", "+24+128", subtitle if len(subtitle) <= 44 else subtitle[:41] + "...",
        # Hero Clay card wireframe
        "-fill", card,
        "-draw", "roundrectangle 22,162 378,334 26,26",
        "-fill", accent,
        "-draw", "roundrectangle 42,184 106,248 18,18",
        "-fill", card2,
        "-draw", "roundrectangle 124,190 342,212 10,10",
        "-draw", "roundrectangle 124,224 276,242 9,9",
        "-fill", accent,
        "-draw", "roundrectangle 42,272 196,312 20,20",
        "-font", str(FONT_UI), "-pointsize", "14", "-fill", "#FFFFFF",
        "-annotate", "+72+297", "Soft Clay UI",
        # Secondary cards wireframe
        "-fill", card,
        "-draw", "roundrectangle 22,354 192,504 24,24",
        "-draw", "roundrectangle 208,354 378,504 24,24",
        "-fill", card2,
        "-draw", "roundrectangle 40,376 174,442 16,16",
        "-draw", "roundrectangle 226,376 360,442 16,16",
        "-draw", "roundrectangle 40,458 148,478 9,9",
        "-draw", "roundrectangle 226,458 334,478 9,9",
        # Third block
        "-fill", card,
        "-draw", "roundrectangle 22,524 378,690 24,24",
        "-fill", card2,
        "-draw", "roundrectangle 42,548 358,584 12,12",
        "-draw", "roundrectangle 42,602 312,626 10,10",
        "-draw", "roundrectangle 42,642 260,666 10,10",
        # Bottom guidance note
        "-fill", card2,
        "-draw", "roundrectangle 22,718 378,794 18,18",
        "-font", str(FONT_MONO), "-pointsize", "11", "-fill", muted,
        "-annotate", "+36+748", f"Add raw/{screen_id}.png",
        "-annotate", "+36+772", "Re-run docs/tools/frame_screenshots.py",
        str(tmp),
    ])
    return tmp


def frame_phone(screen_id: str, title: str, subtitle: str, accent: str, tag: str) -> Path:
    FRAMED_DIR.mkdir(parents=True, exist_ok=True)
    out = FRAMED_DIR / f"{screen_id}.png"
    raw = find_raw_image(screen_id)
    cleanup = None
    if raw is None:
        raw = make_placeholder_screen(screen_id, title, subtitle, accent, tag, dark=False)
        cleanup = raw

    # Frame: 480x940 Soft Clay showcase card with 400x820 rounded screen
    tmp_screen = FRAMED_DIR / f".scr_{screen_id}.png"
    run([
        "convert", str(raw),
        "-resize", "400x820^",
        "-gravity", "center",
        "-extent", "400x820",
        "(",
        "-size", "400x820", "xc:none",
        "-fill", "white",
        "-draw", "roundrectangle 0,0 399,819 36,36",
        ")",
        "-alpha", "off",
        "-compose", "CopyOpacity",
        "-composite",
        str(tmp_screen),
    ])

    run([
        "convert",
        "-size", "480x940", "xc:none",
        # Soft drop shadow + outer shell
        "-fill", "rgba(15,23,48,0.16)",
        "-draw", "roundrectangle 22,64 462,922 52,52",
        "-fill", "#1A2138",
        "-draw", "roundrectangle 24,58 456,912 50,50",
        "-stroke", "rgba(255,255,255,0.22)", "-strokewidth", "2", "-fill", "none",
        "-draw", "roundrectangle 25,59 455,911 49,49",
        "-stroke", "none",
        # Screen composite
        str(tmp_screen), "-geometry", "+40+74", "-compose", "Over", "-composite",
        # Top camera dot
        "-fill", "#0B1021",
        "-draw", "roundrectangle 214,64 266,74 5,5",
        # Caption pill above phone
        "-fill", accent,
        "-draw", "roundrectangle 44,10 436,46 18,18",
        "-font", str(FONT_UI), "-pointsize", "16", "-fill", "#FFFFFF",
        "-gravity", "north", "-annotate", "+0+19", title,
        "-gravity", "northwest",
        "-strip",
        str(out),
    ])
    tmp_screen.unlink(missing_ok=True)
    if cleanup:
        cleanup.unlink(missing_ok=True)
    ensure_under_limit(out)
    print(f"Framed {out.relative_to(ROOT)} ({out.stat().st_size // 1024} KB)")
    return out


def build_composites() -> None:
    # 1. Hero 3-phone collage (Home, Playground, Server)
    collage = FRAMED_DIR / "hero-collage.png"
    p_left = FRAMED_DIR / "01-home.png"
    p_mid = FRAMED_DIR / "06-playground.png"
    p_right = FRAMED_DIR / "08-server.png"
    run([
        "convert",
        "-size", "1380x760", "gradient:#ECEFFC-#F7F8FD",
        "-fill", "rgba(95,109,242,0.14)",
        "-draw", "circle 260,180 480,180",
        "-fill", "rgba(30,158,117,0.12)",
        "-draw", "circle 1120,580 1340,580",
        "(", str(p_left), "-resize", "330x646", ")",
        "-geometry", "+130+72", "-compose", "Over", "-composite",
        "(", str(p_right), "-resize", "330x646", ")",
        "-geometry", "+920+72", "-compose", "Over", "-composite",
        "(", str(p_mid), "-resize", "360x705", ")",
        "-geometry", "+510+28", "-compose", "Over", "-composite",
        "-strip",
        str(collage),
    ])
    ensure_under_limit(collage)
    print(f"Generated {collage.relative_to(ROOT)} ({collage.stat().st_size // 1024} KB)")

    # 2. Dark & Light pair
    pair_out = FRAMED_DIR / "dark-light-pair.png"
    light_raw = find_raw_image("pair-light") or find_raw_image("01-home")
    dark_raw = find_raw_image("pair-dark")
    cleanups = []
    if light_raw is None:
        light_raw = make_placeholder_screen("pair-light", "Soft Clay Light", "Warm tinted surfaces & cached clay depth", "#5F6DF2", "LIGHT", dark=False)
        cleanups.append(light_raw)
    if dark_raw is None:
        dark_raw = make_placeholder_screen("pair-dark", "Soft Clay Dark / AMOLED", "Deep indigo & true black AMOLED theme bundle", "#A788F5", "DARK", dark=True)
        cleanups.append(dark_raw)

    l_scr = FRAMED_DIR / ".pair_l.png"
    d_scr = FRAMED_DIR / ".pair_d.png"
    for src, dst in ((light_raw, l_scr), (dark_raw, d_scr)):
        run([
            "convert", str(src),
            "-resize", "340x696^", "-gravity", "center", "-extent", "340x696",
            "(", "-size", "340x696", "xc:none", "-fill", "white", "-draw", "roundrectangle 0,0 339,695 30,30", ")",
            "-alpha", "off", "-compose", "CopyOpacity", "-composite",
            str(dst),
        ])

    run([
        "convert",
        "-size", "1120x780", "gradient:#101730-#1A254B",
        "-fill", "#FFFFFF", "-draw", "roundrectangle 110,34 484,746 42,42",
        "-fill", "#0B1021", "-draw", "roundrectangle 636,34 1010,746 42,42",
        str(l_scr), "-geometry", "+127+42", "-compose", "Over", "-composite",
        str(d_scr), "-geometry", "+653+42", "-compose", "Over", "-composite",
        "-strip",
        str(pair_out),
    ])
    l_scr.unlink(missing_ok=True)
    d_scr.unlink(missing_ok=True)
    for c in cleanups:
        c.unlink(missing_ok=True)
    ensure_under_limit(pair_out)
    print(f"Generated {pair_out.relative_to(ROOT)} ({pair_out.stat().st_size // 1024} KB)")

    # 3. Horizontal feature strip (Import, Runner, IDE, Security)
    strip_out = FRAMED_DIR / "feature-strip.png"
    strip_inputs = ["03-import.png", "04-runner.png", "07-project-ide.png", "10-lock.png"]
    cmd = ["convert", "-size", "1560x560", "gradient:#ECEFFC-#F6F8FE"]
    x = 56
    for fname in strip_inputs:
        fpath = FRAMED_DIR / fname
        cmd += ["(", str(fpath), "-resize", "266x521", ")", "-geometry", f"+{x}+20", "-compose", "Over", "-composite"]
        x += 380
    cmd += ["-strip", str(strip_out)]
    run(cmd)
    ensure_under_limit(strip_out)
    print(f"Generated {strip_out.relative_to(ROOT)} ({strip_out.stat().st_size // 1024} KB)")


def main() -> int:
    generate_logos()
    generate_banner(1600, 500, "hero-banner.png", is_social=False)
    generate_banner(1280, 640, "social-preview.png", is_social=True)
    for sid, title, sub, accent, tag in SCREENS:
        frame_phone(sid, title, sub, accent, tag)
    build_composites()
    print("All WebNest repository assets generated cleanly.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
