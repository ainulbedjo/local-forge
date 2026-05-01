# LocalForge Mobile — Product Requirements Document

## 1. Executive Summary

**Project Name:** LocalForge Mobile
**Type:** Kotlin Multiplatform (KMP) mobile application for Android and iOS
**Core Functionality:** A privacy-first, offline-capable suite of utility tools for designers, developers, and content creators — including PDF analysis, background removal, image enhancement, and more.
**Target Users:** Designers, artists, developers, content creators, and casual users who need quick on-the-go access to utility tools without privacy concerns.

**Goals:**
- Bring delphitools utility suite to mobile with native performance
- Enable offline functionality for core tools
- Provide seamless cross-platform experience (Android & iOS)
- Maintain zero data collection / no-login philosophy

---

## 2. Background & Rationale

The original [LocalForge](https://github.com/1612elphi/delphitools) (web-based, Next.js/TypeScript) provides 40+ free tools with strong privacy guarantees. The mobile adaptation addresses:

| Gap | Mobile Adaptation |
|-----|-------------------|
| Access anywhere | Native mobile apps work offline and in low-connectivity scenarios |
| Native performance | Image processing, PDF handling performed natively |
| Touch-first UI | Tools designed for touch interaction, gestures, and mobile contexts |
| Platform integration | Access to camera, gallery, files system directly |
| Notifications & sharing | Native share sheets, export options |

---

## 3. Target Audience

| Persona | Description | Key Tools |
|---------|-------------|-----------|
| **Designer on-the-go** | Reviews artwork, adjusts images, checks colors | Artwork Enhancer, Background Remover, Color Converter, Palette tools |
| **Developer** | Quick regex testing, encoding, unit conversion | Regex Tester, Base Converter, Encoding Tools, Unit Converter |
| **Content Creator** | Social media prep, watermarking, image splitting | Social Media Cropper, Watermarker, Image Splitter |
| **Casual User** | QR generation, text utilities, calculations | QR Generator, Scientific Calc, Word Counter |

**Platform Priority:** Android first (larger open ecosystem), iOS second.

---

## 4. Feature Requirements

### 4.1 Image & Asset Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **Background Remover** | Remove background from images using ML | Partial (on-device ML model) |
| **Artwork Enhancer** | Upscale and enhance images | Yes |
| **Image Splitter** | Split single image into grid | Yes |
| **Image Converter** | Convert between formats (PNG, JPG, WebP, HEIC) | Yes |
| **Image Tracer** | Vectorize raster images to SVG | No (requires processing server) |
| **Favicon Generator** | Generate favicons from images | Yes |
| **SVG Optimizer** | Minify SVG files | Yes |
| **Watermarker** | Add watermarks to images | Yes |

### 4.2 Color Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **Color Converter** | Convert between HEX, RGB, HSL, OKLCH, LAB, LCH, OKLAB | Yes |
| **Palette Generator** | Generate color palettes from base color | Yes |
| **Contrast Checker** | Check WCAG contrast ratios | Yes |
| **Color Blindness Simulator** | Preview how colors appear to color-blind users | Yes |
| **Harmony Generator** | Generate complementary, analogous, triadic harmonies | Yes |
| **Tailwind Shade Generator** | Generate Tailwind CSS shade variations | Yes |

### 4.3 PDF Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **PDF Preflight** | Analyze PDF for errors, missing fonts, bleed issues | Partial |
| **PDF Viewer** | View PDF documents | Yes |
| **PDF Extractor** | Extract images/text from PDF | Yes |

### 4.4 Typography & Text Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **Px to Rem Converter** | Convert pixel values to rem | Yes |
| **Line Height Calculator** | Calculate line height values | Yes |
| **Typo Calculator** | Convert between agates, ciceros, picas, pt, inches, mm | Yes |
| **Paper Size Reference** | Show standard paper dimensions | Yes |
| **Word Counter** | Count words, characters, sentences | Yes |
| **Text Diff** | Compare two text blocks | Yes |
| **Regex Tester** | Test regular expressions with live preview | Yes |
| **Glyph Browser** | Browse Unicode characters | Yes |

### 4.5 Social Media Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **Social Media Cropper** | Crop images to platform-specific dimensions (Instagram, Twitter, etc.) | Yes |
| **Matte Generator** | Add letterbox/pillarbox to images | Yes |
| **Seamless Scroll Generator** | Create tiling textures | Yes |
| **Placeholder Generator** | Generate placeholder images | Yes |

### 4.6 Calculators & Utilities

| Tool | Description | Offline? |
|------|-------------|----------|
| **Scientific Calculator** | Full scientific calculator | Yes |
| **Unit Converter** | Length, weight, temperature, etc. | Yes |
| **Base Converter** | Convert between binary, hex, octal, decimal | Yes |
| **Time Calculator** | Time zone conversions, time difference | Yes |
| **QR Generator** | Generate QR codes | Yes |
| **Barcode Generator** | Generate barcodes (Code128, QR, EAN) | Yes |
| **Meta Tag Generator** | Generate HTML meta tags | Yes |
| **Graph Calculator** | Plot mathematical functions | Yes |
| **Algebra Calculator** | Solve algebraic equations | Yes |
| **Encoding Tools** | Base64, URL encode/decode, HTML entities | Yes |

### 4.7 Other Tools

| Tool | Description | Offline? |
|------|-------------|----------|
| **Text Scratchpad** | Quick temporary text storage | Yes |
| **Tailwind Cheatsheet** | Quick Tailwind reference | Yes |
| **Shavian Transliterator** | Convert to Shavian script | Yes |

---

## 5. Non-Functional Requirements

### 5.1 Privacy & Data

- **No login/registration required**
- **No telemetry or analytics**
- **No data leaves device** (except tools marked "No" for offline — those use optional cloud processing)
- All local processing happens on-device

### 5.2 Performance

- Cold start < 2 seconds on mid-range devices
- Image processing < 5 seconds for typical operations
- 60fps scrolling and animations

### 5.3 Accessibility

> **Ignored** — tools are primarily media editing focused; basic touch targets still apply.

- Minimum touch target 48dp (de facto standard)

### 5.4 Platform Support

| Platform | Minimum Version       |
|----------|-----------------------|
| Android | API 30 (Android 11.0) |
| iOS | iOS 14.0              |

---

## 6. Technical Architecture

### 6.1 Kotlin Multiplatform Structure

```
localforge-mobile/
├── shared/                    # KMP shared module
│   ├── src/
│   │   ├── commonMain/        # Kotlin Common + business logic
│   │   ├── androidMain/       # Android-specific implementations
│   │   └── iosMain/           # iOS-specific implementations
│   └── build.gradle.kts
├── android/                   # Android app module
├── ios/                       # iOS app module (Xcode project)
└── build.gradle.kts           # Root build configuration
```

### 6.2 Shared Code (commonMain)

| Layer | Components |
|-------|------------|
| **Domain** | Use cases, entities, repository interfaces |
| **Data** | Repository implementations, local data sources |
| **Presentation** | ViewModels, UI state, events |

### 6.3 Platform-Specific Implementations

| Component | Android | iOS |
|-----------|---------|-----|
| Image Processing | Bitmap API, ML Kit | Core Image, Vision Framework |
| PDF Handling | Android PdfRenderer | PDFKit |
| File System | java.io, Storage Access Framework | FileManager |
| UI Framework | Jetpack Compose | SwiftUI (via Compose Multiplatform) |

### 6.4 Key Libraries

| Purpose | Library |
|---------|--------|
| UI | Jetpack Compose (Android), Compose Multiplatform (iOS) |
| DI | Koin (or KMP-native DI) |
| Async | Kotlin Coroutines + Flow |
| Image Loading | Coil (Android), Coil (iOS via KMP) |
| ML/Background Removal | MLKit (Android), Vision (iOS) |
| Navigation | Compose Navigation |
| Storage | DataStore / SQLite |

---

## 7. UI/UX Direction

### 7.1 Visual Style

- **Design Language:** Material Design 3 (Android), Human Interface Guidelines (iOS) — unified via Compose
- **Theme:** Clean, minimal, professional
- **Color:** Dark mode default with neutral backgrounds; accent color configurable
- **Typography:** System fonts with clear hierarchy

### 7.2 Navigation Structure

```
Home (Tool Grid)
├── Categories (tabs or drawer)
│   ├── Image & Asset
│   ├── Color
│   ├── PDF
│   ├── Typography
│   ├── Social Media
│   ├── Calculators
│   └── Utilities
└── Settings
    ├── Theme (Light/Dark/System)
    └── About
```

### 7.3 Tool Cards

Each tool displayed as a card with:
- Icon (category-appropriate)
- Tool name
- Brief description (1 line)
- Offline indicator badge (if applicable)

### 7.4 Mobile-Specific UX

- **Gesture support:** Swipe, long-press for quick actions
- **Share integration:** Native share sheets for export
- **Camera/Gallery access:** Direct picker integration
- **File management:** Recent files, favorites

---

## 8. Phasing Strategy

### Phase 1 — MVP (Core Tools)
- Image Converter, Splitter, Watermarker
- Background Remover (on-device ML)
- Color Converter, Contrast Checker
- PDF Viewer
- Scientific Calculator, Unit Converter
- QR Generator

### Phase 2 — Extended Tools
- Artwork Enhancer, Palette tools
- Text utilities (Word Counter, Regex Tester)
- Social Media Cropper, Matte Generator
- Typography tools

### Phase 3 — Full Suite
- All remaining tools
- Offline sync for settings
- Customization options

---

## 9. Open Questions / TRD Inputs

1. **Cloud Processing Strategy:** For tools that can't run offline (Image Tracer, heavy PDF analysis), do we want an optional paid cloud backend or skip entirely? Let's skip for now and explore other options and apps that can run image tracer and PDF analysis on the app. Do you have any references?

2. **Monetization:** Free & open source (MIT)? Ads? Freemium features? Or one-time purchase for pro tools? I am looking at donations

3. **ML Model Distribution:** Background remover requires ~50MB ML model. Ship with app or download on-demand? On-demand would be good

4. **iOS Build Infrastructure:** Requires macOS with Xcode. What's the CI/CD plan for iOS builds? Let's focus on Android first

5. **API/Sharing:** Should tools accept content via share intents from other apps? Not entirely sure, if I need to open PDF from whatsapp, so it should allow for share intents

6. **Analytics:** While we commit to no user tracking, do we need anonymous crash reporting (e.g., Sentry)? We will use telemetry and optional at that that the user can disable on options

---

## 10. Success Metrics

| Metric | Target |
|--------|--------|
| App Store Rating | ≥ 4.5 stars |
| Crash-free sessions | ≥ 99.5% |
| Tool usage per session | ≥ 3 tools |
| 30-day retention | ≥ 30% |
| Offline tool usage | ≥ 70% of all tool uses |

---

*Document Version: 1.0*
*Last Updated: 2026-04-29*
*Status: Draft — Pending TRD*