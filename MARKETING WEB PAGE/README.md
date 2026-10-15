# Zenvora — Official Marketing Website

Premium, responsive, mobile-first marketing website for the Android app **Zenvora — AI Document Management**.

Built with **Vite + Vanilla HTML/CSS/JS**, **Lenis** smooth scrolling, **GSAP + ScrollTrigger**, self-hosted/preloaded **Plus Jakarta Sans**, and the signature **folded-corner motif**.

---

## 🛠 Tech Stack

- **Framework**: Vite + Vanilla HTML5 / Modern CSS / ES Modules
- **Smooth Scroll**: Lenis (`@studio-freight/lenis` / `lenis.min.js`)
- **Animations**: GSAP 3.12 + ScrollTrigger
- **Typography**: Plus Jakarta Sans (400, 500, 600, 700, 800)
- **Deployment**: Zero-config static output (`dist/`) ready for Vercel, Netlify, or GitHub Pages

---

## 🚀 Getting Started

### 1. Install Dependencies
```bash
npm install
```

### 2. Run Local Development Server
```bash
npm run dev
```
Open `http://localhost:5173` in your browser.

### 3. Build for Production
```bash
npm run build
```
Generates an optimized, minified static site in the `dist/` directory.

### 4. Preview Production Build
```bash
npm run preview
```

---

## ☁️ Deployment Instructions

### Deploy to Vercel
1. Install Vercel CLI (`npm i -g vercel`) or connect your GitHub repository to Vercel.
2. Root Directory: `MARKETING WEB PAGE`
3. Build Command: `npm run build`
4. Output Directory: `dist`

### Deploy to Netlify
1. Connect repository or run `npx netlify deploy --prod`.
2. Base directory: `MARKETING WEB PAGE`
3. Build command: `npm run build`
4. Publish directory: `dist`

### Deploy to GitHub Pages
1. Push this folder to your repository.
2. In GitHub repository **Settings → Pages**, select **GitHub Actions** or point to the static folder.

---

## 📝 Configuration Placeholders

All website configuration is consolidated in `js/main.js` under `ZENVORA_CONFIG`:

| Placeholder | Location | Description |
|---|---|---|
| `playStoreUrl` | `js/main.js` | Direct Google Play Store app link once live (e.g. `https://play.google.com/store/apps/details?id=com.zenvora.app`). |
| `supportEmail` | `js/main.js` | Developer/support contact email (`support@xpeartz.com`). |
| `companyName` | `js/main.js` | Legal entity name (`Xpeartz`). |
| `version` | `js/main.js` | App release version (`1.0.0`). |
