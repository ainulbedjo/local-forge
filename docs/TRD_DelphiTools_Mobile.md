# LocalForge Mobile — Technical Requirements Document

## 1. Overview

This TRD translates the PRD into concrete technical specifications. Where the PRD makes a decision, this document specifies *how* to implement it. Where the PRD defers a choice, this document presents options with recommendations.

**Document Linkage:** This document follows [PRD_DelphiTools_Mobile.md](./PRD_DelphiTools_Mobile.md).

---

## 2. Platform Targets

| Platform | Minimum API/Version | Target API/Version | Notes |
|----------|---------------------|--------------------|-------|
| **Android** | API 30 (Android 11) | API 34 (Android 14) | Primary focus |
| **iOS** | iOS 14.0 | iOS 17 | Deferred — Android first |

**Rationale for API 30:** Resource-intensive operations (image processing, ML inference, PDF rendering) require sufficient device capability. API 30+ ensures ~85%+ device coverage while filtering out mid-lower end devices per PRD direction.

---

## 3. Kotlin Multiplatform Architecture

### 3.1 Project Structure

```
localforge/
├── app/                        # Android application module
│   └── src/
│       └── main/
│           ├── kotlin/com/localforge/app/
│           └── res/
├── shared/                      # KMP shared module
│   └── src/
│       ├── commonMain/          # Business logic, domain, presentation
│       ├── androidMain/         # Android-specific implementations
│       └── iosMain/             # iOS-specific implementations
├── gradle/
└── build.gradle.kts
```

### 3.2 Module Responsibilities

| Module | Responsibility |
|--------|---------------|
| **shared/commonMain** | Tool logic, UI state, ViewModels, repository interfaces, domain entities |
| **shared/androidMain** | Android implementation of platform interfaces (ML Kit, file system, PDF) |
| **shared/iosMain** | iOS implementation (Vision, PDFKit, FileManager) |
| **app** | Android entry point, theme, native integration, share intent handling |

### 3.3 Architecture Pattern

**MVVM + Clean Architecture** with unidirectional data flow:

```
UI Layer (Compose) → ViewModel → UseCase → Repository → DataSource
```

- **UI Layer:** Compose UI, observes ViewModel state via StateFlow
- **ViewModel:** Manages UI state, handles intents/events
- **Use Cases:** Single-action business logic (e.g., `RemoveBackgroundUseCase`)
- **Repositories:** Abstracts data sources
- **Data Sources:** Platform-specific implementations

---

## 4. Technical Stack

### 4.1 Core Dependencies

| Category | Library | Version | Purpose |
|----------|---------|---------|---------|
| **UI Framework** | Jetpack Compose BOM | 2024.02.00 | Shared UI via Compose Multiplatform |
| **DI** | Koin | 3.5.x | Dependency injection |
| **Async** | Kotlin Coroutines | 1.8.x | Asynchronous operations |
| **Navigation** | Compose Navigation | 2.7.x | Screen navigation |
| **Image Loading** | Coil Compose | 2.6.x | Image loading & caching |
| **Local Storage** | DataStore Preferences | 1.0.x | User preferences |
| **ML (Android)** | ML Kit Image Segmentation | 16.0.x | Background removal |
| **ML (iOS)** | Vision Framework | Native | Background removal |
| **PDF (Android)** | Android PdfRenderer | Native (API 30+) | PDF rendering |
| **PDF (iOS)** | PDFKit | Native | PDF handling |
| **Barcode/QR** | ZXing | 3.5.x | QR & barcode generation |
| **Super Resolution** | ncnn | 2024.x | On-device AI upscaling via Real-ESRGAN |
| **Math** | kotlin-statistics | 1.0.x | Statistical calculations |

### 4.2 Build Configuration

**Gradle Kotlin DSL** with version catalog:

```kotlin
// gradle/libs.versions.toml
[versions]
compose = "1.6.1"
composeCompiler = "1.5.8"
koin = "3.5.3"
coroutines = "1.8.0"
coil = "2.6.0"
zxing = "3.5.2"
mlkitSegmentation = "16.0.0-beta1"

[libraries]
# Compose
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "compose" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
# ... etc
```

---

## 5. Feature Implementation Specifications

### 5.1 Image Processing Pipeline

All image operations follow this flow:

```
Input Image → Decode → Process → Encode → Output
```

**Android:** `BitmapFactory` + `android.graphics` for processing
**iOS:** Core Image + UIKit image extensions

**Supported Formats:**
| Format | Read | Write |
|--------|------|-------|
| PNG | ✓ | ✓ |
| JPEG | ✓ | ✓ |
| WebP | ✓ | ✓ |
| HEIC | ✓ (Android 11+) | ✓ (Android 12+) |
| SVG | ✓ (via parsing) | ✗ (output as raster) |

**Output Formats:** PNG (default), JPEG, WebP

### 5.2 Background Remover

**Implementation Approach:** On-device ML via ML Kit (Android) / Vision (iOS)

| Aspect | Specification |
|--------|---------------|
| **ML Model** | ML Kit Selfie Segmentation (download on-demand) |
| **Model Size** | ~50MB (downloaded once on first use) |
| **Download Trigger** | First launch of Background Remover tool |
| **Download Location** | App internal storage |
| **Fallback** | Show error if download fails, allow retry |
| **Processing** | Foreground subject isolation, transparent background output |
| **Output** | PNG with transparency |

**User Flow:**
1. User opens Background Remover
2. If ML model not downloaded → show download prompt with size
3. User selects/captures image
4. ML inference processes image (~2-4 seconds)
5. Result displayed with export options

### 5.3 Artwork Enhancer

**Implementation Approach:** On-device AI super-resolution via Real-ESRGAN + ncnn

| Component | Detail |
|-----------|--------|
| **Inference Engine** | ncnn (Tencent) — mobile-optimized C++ neural network inference |
| **Model Source** | [tumuyan2/realsr-models](https://huggingface.co/tumuyan2/realsr-models) |
| **Model Format** | NCNN `.param` + `.bin` files |
| **Models Available** | Real-ESRGAN (x2/x3/x4), Real-ESRGAN-anime, DF2K, DF2K_JPEG |

**Model Management:**
- Models downloaded on-demand (first tool use) — ~20-60MB per model
- Stored in app internal storage
- User selectable: "General Photo" vs "Anime/Illustration" mode
- Model version checked against HuggingFace releases for updates

**Available Upscale Factors:**
| Factor | Model Path | Approx Size |
|--------|------------|-------------|
| x2 | `models-Real-ESRGANv3-anime/x2` | ~25MB |
| x3 | `models-Real-ESRGANv3-anime/x3` | ~35MB |
| x4 | `models-Real-ESRGANv3-anime/x4` | ~45MB |

**Processing Flow:**
```
Input Image (JPEG/PNG)
    → Pre-process (normalize, tile if large)
    → ncnn inference (Real-ESRGAN)
    → Post-process (tile merge, clamp values)
    → Output Image (PNG)
```

**Technical Notes:**
- Use ncnn Vulkan backend when GPU available, CPU fallback
- Tile processing for large images to manage memory
- Android: JNI bridge to libncnn.so
- iOS: ncnn with Metal backend (or Core ML conversion)

> **Reference Implementation:** See [RealSR-NCNN-Android](https://github.com/tumuyan/RealSR-NCNN-Android) by tumuyan

**Constraints:**
- Max input: 2048×2048 pixels (tile-based for larger)
- Max output: 8192×8192 pixels (4x upscale)
- Processing time target: <15 seconds for 2MP input on mid-range GPU
- Peak memory: ~500MB during inference

**Deferred Features (Phase 2):**
- Batch processing
- Custom model loading
- Face enhancement mode (Real-ESRGAN face model variant)

### 5.4 Image Tracer

**Implementation Approach:** Potrace-style vectorization via custom implementation

| Aspect | Specification |
|--------|---------------|
| **Algorithm** | Trace bitmap edges → find paths → simplify |
| **Output Format** | SVG path data |
| **Color Modes** | Grayscale, single color, multi-color (posterized) |
| **Threshold** | Configurable (0-255) |
| **Smoothing** | Bezier curve fitting |

**Status:** Not in MVP — deferred to Phase 2 pending further research. Will document as "Exploratory" in MVP.

### 5.5 PDF Handling

**Android PDF Stack:**

| Operation | Implementation |
|-----------|---------------|
| **Render/View** | `PdfRenderer` (API 30+) |
| **Extract Text** | `PdfRenderer` + manual text extraction |
| **Extract Images** | `PdfRenderer` page rendering to Bitmap |
| **Preflight** | Parse PDF structure manually, inspect fonts |

**PDF Preflight Checks:**
- Document structure validity
- Embedded font presence
- Page bleed area detection
- Color space identification

**Share Intent Handling:**
```
External App (WhatsApp, Files, etc.)
    → Share intent with PDF URI
    → App receives via IntentFilter
    → Copy to app-internal cache
    → Open in PDF Viewer
```

**Intent Filter Configuration (AndroidManifest.xml):**
```xml
<intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <data android:mimeType="application/pdf" />
</intent-filter>
```

### 5.6 Color Tools

**Color Space Conversions:**

All internal calculations use OKLCH (Perceptual) as canonical representation:

```
Any Input → Convert to OKLCH → Convert to Output
```

**Supported Conversions:**
- HEX ↔ RGB ↔ HSL ↔ OKLCH ↔ LAB ↔ LCH ↔ OKLAB

**Implementation:** Pure Kotlin functions in `commonMain`, no platform dependencies.

**Contrast Checker:**
- WCAG 2.1 contrast ratio calculation
- AA/AAA compliance indicators
- Preview text on background

**Color Blindness Simulation:**
- Simulate Protanopia, Deuteranopia, Tritanopia
- Uses transformation matrices (Machado et al.)
- Real-time preview

### 5.7 Calculators

**Scientific Calculator:**
- Expression parser (Shunting-yard algorithm)
- Support: +, -, *, /, ^, %, √, sin, cos, tan, log, ln, π, e
- History of last 50 calculations
- Mode: Degrees / Radians

**Graph Calculator:**
- Plot y = f(x) functions
- Pan and zoom gestures
- Multiple function plotting (up to 5)
- Grid and axis rendering

---

## 6. Data & Storage

### 6.1 Local Storage Strategy

| Data Type | Storage Solution |
|-----------|------------------|
| User Preferences (theme, telemetry) | DataStore Preferences |
| Recent Files | DataStore (file URIs + metadata) |
| Favorite Tools | DataStore (tool IDs) |
| ML Model Files | App internal storage (`filesDir`) |
| Temporary Processing Files | Cache directory (auto-cleanup) |
| Scratchpad Content | DataStore |

**DataStore Preferences Schema:**
```kotlin
data class UserPreferences(
    val theme: ThemeMode = ThemeMode.SYSTEM,  // LIGHT, DARK, SYSTEM
    val telemetryEnabled: Boolean = false,
    val recentFiles: List<FileMetadata> = emptyList(),
    val favoriteTools: Set<String> = emptySet(),
    val mlModelDownloaded: Boolean = false,
    val lastMlModelVersion: String = ""
)
```

### 6.2 File Handling

**Input Sources:**
1. **Gallery Picker** — `ActivityResultContracts.GetContent()` (Android), `PHPickerViewController` (iOS)
2. **Camera Capture** — `ActivityResultContracts.TakePicture()` (Android)
3. **Share Intent** — `intent.data` URI handling
4. **File Manager** — SAF (Android), Document picker (iOS)

**Output:**
- Share sheet (native `Intent.ACTION_SEND`)
- Save to gallery (via MediaStore on Android, photo library on iOS)
- Save to file (SAF/Document picker)

### 6.3 Privacy Implementation

**No Login/Registration:**
- No authentication flows
- No user accounts
- No cloud sync (settings local only)

**Optional Telemetry (off by default):**
```kotlin
sealed class TelemetryEvent {
    data class ToolUsed(val toolId: String, val timestamp: Long)
    data class AppOpened(val timestamp: Long)
    data class Error(val message: String, val stackTrace: String)
    data class PerformanceMetric(val operation: String, val durationMs: Long)
}

class TelemetryService(
    private val analytics: Analytics?,  // null when disabled
    private val preferences: UserPreferences
) {
    fun track(event: TelemetryEvent) {
        if (preferences.telemetryEnabled && analytics != null) {
            analytics.track(event)  // Fire and forget, no blocking
        }
    }
}
```

**User Control:**
- Telemetry toggle in Settings (default: OFF)
- Clear telemetry data option

---

## 7. UI/UX Implementation

### 7.1 Screen Structure

| Screen | Route | Description |
|--------|-------|-------------|
| Home | `/` | Tool grid with category tabs |
| Tool (generic) | `/tool/{toolId}` | Generic tool screen |
| Settings | `/settings` | App preferences |
| PDF Viewer | `/tool/pdf-viewer` | PDF viewing with page navigation |
| Background Remover | `/tool/background-remover` | ML-powered background removal |
| Color Converter | `/tool/color-converter` | Interactive color conversion |
| Calculator | `/tool/calculator` | Scientific calculator |
| QR Generator | `/tool/qr-generator` | QR/barcode generation |

### 7.2 Navigation

```
Bottom Navigation (Home)
├── Home (all tools, grouped by category)
├── Favorites
└── Settings

Tool Screen (full screen, no bottom nav)
├── Back button
├── Tool content
└── Share/Export actions
```

**Category Tabs (horizontal scroll):**
- All, Image, Color, PDF, Typography, Social, Calc, Utils

**Tool Card:**
```
┌─────────────────────────┐
│  [Icon]                 │
│  Tool Name              │
│  Brief description      │
│  [🔒 Offline]           │
└─────────────────────────┘
```

### 7.3 Theme Implementation

**Color Scheme (Dark Mode Default):**
| Role | Color |
|------|-------|
| Background | #121212 |
| Surface | #1E1E1E |
| Primary | #BB86FC |
| Secondary | #03DAC6 |
| Error | #CF6679 |
| On Background | #FFFFFF |
| On Surface | #E0E0E0 |

**Light Mode:**
| Role | Color |
|------|-------|
| Background | #FAFAFA |
| Surface | #FFFFFF |
| Primary | #6200EE |
| Secondary | #03DAC6 |
| Error | #B00020 |
| On Background | #000000 |
| On Surface | #1E1E1E |

**Theme System:**
```kotlin
enum class ThemeMode { LIGHT, DARK, SYSTEM }

@Composable
fun LocalForgeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) { ... }
```

### 7.4 Gesture Support

| Gesture | Action | Context |
|---------|--------|---------|
| Tap | Select/Confirm | All |
| Long Press | Context menu | Tool cards, images |
| Swipe Left/Right | Navigate pages | PDF Viewer, Calculator history |
| Pinch | Zoom | PDF Viewer, Graph Calculator |
| Drag | Move/Resize | Watermark placement |

### 7.5 Share Intent Flow

```
[External App]  ──share──→  [LocalForge]
                               │
                               ▼
                          [Intent received]
                               │
                               ▼
                    ┌──────────┴──────────┐
                    │ Determine MIME type  │
                    └──────────┬──────────┘
                               │
            ┌──────────────────┼──────────────────┐
            ▼                  ▼                  ▼
       [PDF]            [Image]           [Other]
            │                  │                  │
            ▼                  ▼                  ▼
    [PDF Viewer]    [Image Converter]  [Unsupported]
                                    [Toast error]
```

---

## 8. Performance Targets

| Metric | Target | Measurement |
|--------|--------|-------------|
| Cold start (to interactive) | < 2s | On Pixel 6 / equivalent |
| Image processing (typical) | < 5s | 2MP image, no ML |
| Background removal | < 8s | 2MP image, ML included |
| PDF page render | < 500ms | Per page |
| Memory usage (idle) | < 150MB | After 30s inactivity |
| Memory usage (processing) | < 500MB | Peak during heavy ops |
| Scroll/animation framerate | 60fps | RecyclerView, list scrolling |

---

## 9. Project Setup & Build

### 9.1 Initial Project Structure

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("com.android.application") version "8.2.x"
    id("com.android.library") version "8.2.x"
    id("org.jetbrains.kotlin.multiplatform") version "1.9.x"
    id("com.google.devtools.ksp") version "1.9.x-1.0.x"
}

rootProject.name = "LocalForge"
include(":app", ":shared")
```

### 9.2 Android Configuration

```kotlin
// app/build.gradle.kts
android {
    namespace = "com.localforge.app"
    compileSdk = 34

    defaultConfig {
        minSdk = 30
        targetSdk = 34
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}
```

### 9.3 KMP Configuration

```kotlin
// shared/build.gradle.kts
kotlin {
    android {
        compilations.all {
            kotlinOptions {
                freeCompilerArgs += ["-Xopt-in=kotlin.RequiresOptIn"]
                jvmTarget = "17"
            }
        }
    }

    ios {
        binaries {
            framework {
                baseName = "shared"
                export("com.localforge.shared:core")
            }
        }
    }

    sourceSets {
        commonMain { /* shared code */ }
        androidMain { /* Android impl */ }
        iosMain { /* iOS impl */ }
    }
}
```

---

## 10. Testing Strategy

| Layer | Testing Approach |
|-------|-----------------|
| **Domain/Use Cases** | Unit tests (Kotlin Test) |
| **Color Conversion** | Golden tests (known input → expected output) |
| **Image Processing** | Golden tests (reference images) |
| **UI** | Compose UI tests, screenshot tests |
| **Integration** | Manual testing on physical devices |

**CI/CD (Android only for now):**
- GitHub Actions for Android builds
- Run unit tests on PR
- Build debug APK on merge to main

---

## 11. Open Items & Decisions

| Item | Decision Needed | Recommendation |
|------|-----------------|----------------|
| **Image Tracer implementation** | Pure Kotlin or native library? | Research Potrace JNI port viability in Phase 2 |
| **HEIC support on older Android** | Fallback or skip? | Skip for Android < 12, use JPEG fallback |
| **Algebra calculator** | Symbolic or numeric? | Numeric solver MVP, symbolic in Phase 2 |
| **Donation integration** | Liberapay? Ko-fi? In-app? | External link (Liberapay/Ko-fi) — simplest |
| **App listing** | Google Play only? F-Droid? | Google Play only for MVP |

---

## 12. Phase 1 (MVP) Tool Checklist

### Must Include
- [x] Image Converter (format conversion)
- [x] Image Splitter (grid split)
- [x] Watermarker (text/image overlay)
- [x] Background Remover (ML Kit on-device)
- [x] Artwork Enhancer (Real-ESRGAN + ncnn on-device)
- [x] Color Converter (all color spaces)
- [x] Contrast Checker (WCAG)
- [x] PDF Viewer (render, navigate)
- [x] Scientific Calculator
- [x] Unit Converter
- [x] QR Generator

### Deferred (Not in MVP)
- [ ] Image Tracer (exploratory)
- [ ] PDF Preflight (basic checks only)
- [ ] Social Media Cropper
- [ ] Palette Generator
- [ ] Text Diff

---

## 13. Glossary

| Term | Definition |
|------|------------|
| KMP | Kotlin Multiplatform — Kotlin code shared across Android/iOS |
| Compose | Jetpack Compose (Android) / Compose Multiplatform (iOS) |
| ML Kit | Google's on-device ML SDK for Android |
| Vision | Apple's on-device ML framework for iOS |
| ncnn | Tencent's mobile-optimized neural network inference framework |
| SAF | Storage Access Framework (Android file picker) |
| WCAG | Web Content Accessibility Guidelines |
| OKLCH | Perceptual color space (CSS Color Level 4) |

---

*Document Version: 1.0*
*Based on: PRD_DelphiTools_Mobile.md*
*Status: Draft*
*Author: Technical team*