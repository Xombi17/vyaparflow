# VyaparFlow · submission idea deck

Submit **VyaparFlow.pdf**. Seven 16:9 landscape pages; all essential words are text. `previews/slide-1.png` through `slide-7.png` are previews, not the submission. Add the team’s public or unlisted YouTube URL to the final slide before submitting.

**Run:** from this directory, `python3 -m http.server 8080 --bind 127.0.0.1`, then open http://localhost:8080/. Arrow keys navigate; Home/End jump; Esc opens overview; P opens presenter mode (allow the audience popup). No network assets or credentials required. Inter is bundled with its license; browsers without web fonts use the sans-serif fallback.

**Edit:** `index.html` contains seven editable `section.slide` elements and corresponding `SPEAKER_NOTES`. Keep IDs stable. `deck.css` defines the artboard, palette, typography and print rules. `assets/` contains transparent cutouts split from the supplied shopkeeper image and SVG icons recreated from the brief because the separate SVG pack was unavailable. Presenter UI is adapted from the installed [magazine template](https://github.com/op7418/guizang-ppt-skill); its script and styles are embedded in the HTML.

**Export:** install Python, Pango, DejaVu/Liberation fonts, and Poppler utilities (`pdftotext`, `pdftoppm`). From this directory:

```sh
python3 -m venv /tmp/vyaparflow-pdf
/tmp/vyaparflow-pdf/bin/pip install 'weasyprint==66.0'
/tmp/vyaparflow-pdf/bin/python export.py
node ../../.claude/skills/guizang-ppt-skill/scripts/validate-presenter-mode.mjs index.html
```

`export.py` renders the HTML with print CSS, checks seven 1280×720 CSS-pixel pages (960×540 pt), tests ordered text and the clickable market citation, and regenerates PNGs. The cover identifies team Goa be chillin and the chosen Livelihoods and small business track. All seven PDF previews were visually inspected at 1280×720. Obscura verified HTML slide bounds, image loading, overview thumbnail fit, keyboard navigation, and presenter entry. Full two-window presenter synchronization, rehearsal recording and physical-device operation were not retested.

**Evidence:** [Hindustan Unilever, At a glance](https://www.hul.co.in/our-company/at-a-glance/) reports 9 Mn+ retail outlets selling its products. Page metadata: published 7 May 2025, updated 10 July 2026. Not a census of enterprises, independent retailers, or paying users. Pilot eligibility, location and adoption remain unverified. Product scope: [feature catalog](../../FEATURES.md), [device rehearsal](../../.planning/phases/05-polish-and-rehearse/05-VERIFICATION.md), [Android voice controller](../../android/app/src/main/java/com/example/util/VoiceSpeechController.kt), [AI engine](../../android/app/src/main/java/com/example/data/VyaparAiEngine.kt), [online speech adapter](../../backend/app/voice.py), and [project contract](../../.planning/PROJECT.md). No provider prices, offline guarantees, pilot outcomes or partnerships claimed.
