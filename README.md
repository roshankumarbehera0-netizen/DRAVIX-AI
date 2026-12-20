# DRAVIX AI Website

Professional multi-page download site for DRAVIX AI — hosted on GitHub Pages.

## Pages

- `index.html` — landing (hero, features, showcase, CTA)
- `download.html` — downloads, requirements, SHA-256 verify
- `changelog.html` — release notes
- `faq.html` — FAQ
- `assets/` — shared CSS, JS, icon

## Local preview

```bash
cd docs
python -m http.server 8080
# open http://localhost:8080
```

## Deploy

GitHub Pages is enabled on the `main` branch — the `docs/` folder is served
automatically at:

https://roshankumarbehera0-netizen.github.io/DRAVIX-AI/

## Updating the download hash

When a new installer ships, update the SHA-256 shown on `download.html`
(run `Get-FileHash DRAVIX-AI-Setup-x64.exe -Algorithm SHA256` in PowerShell).
