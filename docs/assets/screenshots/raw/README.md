# Raw Screenshots Folder

Drop your real Android device/emulator screenshots here (`.png` or `.jpg`) using the exact filenames below, then run the framing generator script from the project root:

```bash
python3 docs/tools/frame_screenshots.py
```

## Required Raw Screenshot Filenames

1. `01-home.png` — Home Dashboard (greeting, Continue card, 4-stat bar, Quick actions, Recent)
2. `02-projects.png` — Projects Library (search, category chips, grid/list, + New FAB)
3. `03-import.png` — Smart Importer sheet (ZIP, GitHub repo + branch, AI Paste, Templates)
4. `04-runner.png` — Isolated WebApp Runner running a local HTML5 web app
5. `05-editor-home.png` — Editor Hub (New Playground hero, quick tiles, Recent sessions)
6. `06-playground.png` — Live HTML/CSS/JS Playground (Sora Editor + split preview + Symbol bar)
7. `07-project-ide.png` — Multi-Tab Project IDE (file drawer, editor, tools / version diff)
8. `08-server.png` — Local HTTP/1.1 Server & Share Online Tunnel (LAN URL, QR code, logs)
9. `09-appearance.png` — Soft Clay 3D Appearance Customization & Theme Bundles
10. `10-lock.png` — App Lock / Workspace Security & Backup Vault

Optional dark/light pair inputs (if omitted, `01-home.png` and `06-playground.png` are reused or placeholder cards are rendered):
- `pair-light.png`
- `pair-dark.png`
