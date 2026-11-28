#!/usr/bin/env bash
# ==============================================================================
# VyaparFlow — Android Studio Local Setup Script (macOS / Linux)
# ==============================================================================
# Prepares a freshly cloned or exported VyaparFlow repository so you can open
# and run it immediately in Android Studio without keystore/SDK/wrapper issues.
#
# Usage:
#   chmod +x scripts/setup-android-studio.sh
#   ./scripts/setup-android-studio.sh
# ==============================================================================

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BOLD="\033[1m"
GREEN="\033[0;32m"
YELLOW="\033[1;33m"
RED="\033[0;31m"
CYAN="\033[0;36m"
RESET="\033[0m"

info()  { echo -e "${CYAN}[INFO]${RESET}  $*"; }
ok()    { echo -e "${GREEN}[OK]${RESET}    $*"; }
warn()  { echo -e "${YELLOW}[WARN]${RESET}  $*"; }
fail()  { echo -e "${RED}[ERROR]${RESET} $*"; }

echo -e "${BOLD}==============================================================${RESET}"
echo -e "${BOLD}  VyaparFlow — Android Studio Local Environment Setup${RESET}"
echo -e "${BOLD}==============================================================${RESET}"
echo ""

# ------------------------------------------------------------------------------
# 1. Check Java / JDK (JDK 17+ required for AGP 9.1.1 & Gradle 9.3.1)
# ------------------------------------------------------------------------------
info "Checking Java installation..."
if command -v java >/dev/null 2>&1; then
  JAVA_VER_RAW="$(java -version 2>&1 | head -n 1)"
  JAVA_MAJOR="$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)"
  if [[ -n "${JAVA_MAJOR:-}" && "$JAVA_MAJOR" -ge 17 ]]; then
    ok "Java detected: $JAVA_VER_RAW"
  else
    warn "Detected $JAVA_VER_RAW. AGP 9.1.1 / Gradle 9.3.1 require JDK 17 or 21."
    warn "In Android Studio, go to Settings -> Build Tools -> Gradle -> Gradle JDK -> Embedded JBR 21."
  fi
else
  warn "Java not found on PATH. Android Studio's embedded JBR (JDK 21) will still work inside the IDE."
fi

# ------------------------------------------------------------------------------
# 2. Locate Android SDK & configure local.properties (local machine only)
# ------------------------------------------------------------------------------
info "Checking Android SDK..."
DETECTED_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$DETECTED_SDK" ]]; then
  for candidate in \
    "$HOME/Library/Android/sdk" \
    "$HOME/Android/Sdk" \
    "/usr/local/share/android-sdk" \
    "/opt/android-sdk"; do
    if [[ -d "$candidate" ]]; then
      DETECTED_SDK="$candidate"
      break
    fi
  done
fi

if [[ -n "$DETECTED_SDK" && -d "$DETECTED_SDK" ]]; then
  ok "Android SDK found at: $DETECTED_SDK"
  if [[ -f "$ROOT_DIR/local.properties" ]]; then
    ok "local.properties already exists (left unchanged)."
  elif [[ -n "${AISTUDIO_APPLET_ID:-}" || "$ROOT_DIR" == "/app/applet" ]]; then
    info "Cloud container detected — skipping local.properties creation."
  else
    printf 'sdk.dir=%s\n' "$DETECTED_SDK" > "$ROOT_DIR/local.properties"
    ok "Created local.properties pointing to $DETECTED_SDK (gitignored)."
  fi

  if [[ -d "$DETECTED_SDK/platforms/android-36" ]]; then
    ok "Android SDK Platform 36 is installed."
  else
    warn "Android SDK Platform 36 not found in $DETECTED_SDK/platforms."
    warn "Install 'Android 16 (API 36)' in Android Studio -> SDK Manager -> SDK Platforms."
  fi
else
  warn "Android SDK not detected automatically."
  warn "Open Android Studio -> SDK Manager, install Android SDK Platform 36, and let Android Studio generate local.properties."
fi

# ------------------------------------------------------------------------------
# 3. Decode shared debug.keystore from debug.keystore.base64
# ------------------------------------------------------------------------------
info "Checking debug.keystore..."
if [[ -f "$ROOT_DIR/debug.keystore" ]]; then
  ok "debug.keystore already exists (preserved)."
elif [[ -f "$ROOT_DIR/debug.keystore.base64" ]]; then
  if base64 --decode "$ROOT_DIR/debug.keystore.base64" > "$ROOT_DIR/debug.keystore" 2>/dev/null; then
    ok "Decoded debug.keystore from debug.keystore.base64."
  elif base64 -D -i "$ROOT_DIR/debug.keystore.base64" -o "$ROOT_DIR/debug.keystore" 2>/dev/null; then
    ok "Decoded debug.keystore from debug.keystore.base64 (macOS BSD base64)."
  else
    rm -f "$ROOT_DIR/debug.keystore"
    fail "Could not decode debug.keystore.base64. Decode it manually before building."
    exit 1
  fi
else
  warn "Neither debug.keystore nor debug.keystore.base64 found."
  warn "Debug signing in app/build.gradle.kts expects ./debug.keystore."
fi

# Print SHA-1 / SHA-256 fingerprints if keytool is available
if [[ -f "$ROOT_DIR/debug.keystore" ]] && command -v keytool >/dev/null 2>&1; then
  info "Debug keystore fingerprints (for Firebase Auth / Google Sign-In):"
  keytool -list -v -keystore "$ROOT_DIR/debug.keystore" \
    -alias androiddebugkey -storepass android -keypass android 2>/dev/null \
    | grep -E "SHA1:|SHA256:" | sed 's/^/        /' || true
fi

# ------------------------------------------------------------------------------
# 4. Create .env from .env.example (Secrets Gradle Plugin)
# ------------------------------------------------------------------------------
info "Checking .env..."
if [[ -f "$ROOT_DIR/.env" ]]; then
  ok ".env already exists."
elif [[ -f "$ROOT_DIR/.env.example" ]]; then
  cp "$ROOT_DIR/.env.example" "$ROOT_DIR/.env"
  ok "Created .env from .env.example (no GEMINI_API_KEY needed; Firebase AI Logic uses App Check)."
else
  touch "$ROOT_DIR/.env"
  ok "Created empty .env file."
fi

# ------------------------------------------------------------------------------
# 5. Verify Firebase configuration files
# ------------------------------------------------------------------------------
info "Checking Firebase configuration..."
if [[ -f "$ROOT_DIR/app/google-services.json" ]]; then
  if grep -q "remixed-project-id" "$ROOT_DIR/app/google-services.json"; then
    warn "app/google-services.json contains placeholder data ('remixed-project-id')."
    warn "Replace it with a real google-services.json downloaded from Firebase Console."
  else
    ok "app/google-services.json is present."
  fi
else
  warn "app/google-services.json is missing! Download it from Firebase Console and place it in app/."
fi

# ------------------------------------------------------------------------------
# 6. Bootstrap Gradle Wrapper (./gradlew) if missing
# ------------------------------------------------------------------------------
info "Checking Gradle Wrapper..."
if [[ -x "$ROOT_DIR/gradlew" && -f "$ROOT_DIR/gradle/wrapper/gradle-wrapper.jar" ]]; then
  ok "Gradle wrapper (./gradlew) is ready."
else
  if command -v gradle >/dev/null 2>&1; then
    info "Bootstrapping Gradle Wrapper 9.3.1 using system gradle..."
    if gradle wrapper --gradle-version 9.3.1 --no-daemon >/dev/null 2>&1; then
      chmod +x "$ROOT_DIR/gradlew" || true
      ok "Generated ./gradlew and gradle/wrapper/gradle-wrapper.jar (Gradle 9.3.1)."
    else
      warn "Could not auto-generate Gradle wrapper via CLI. Android Studio will still sync using gradle/wrapper/gradle-wrapper.properties."
    fi
  else
    warn "System 'gradle' CLI not found, so ./gradlew was not generated."
    warn "No problem — Android Studio will download Gradle 9.3.1 automatically on Gradle Sync."
  fi
fi

# ------------------------------------------------------------------------------
# 7. Summary & Next Steps
# ------------------------------------------------------------------------------
echo ""
echo -e "${BOLD}${GREEN}Setup complete! Next steps in Android Studio:${RESET}"
echo "  1. Open Android Studio -> File -> Open -> select: $ROOT_DIR"
echo "  2. Wait for Gradle Sync (uses AGP 9.1.1, Gradle 9.3.1, compileSdk 36)."
echo "  3. Select a device/emulator with Google Play Services (API 24+)."
echo "  4. Click Run (▶) — or tap 'Launch Demo User' on Sign-In for instant offline demo."
echo ""
echo -e "${BOLD}Optional — Firebase App Check Debug Token (for Cloud Gemini & Firestore):${RESET}"
echo "  • On first launch, check Logcat for 'DebugAppCheckProvider' to get your debug UUID."
echo "  • Register it in Firebase Console -> App Check -> Apps -> Manage debug tokens."
echo "  • Or pass a pre-registered token in Android Studio Run Configuration -> Launch Flags:"
echo "      --es FIREBASE_APPCHECK_DEBUG_TOKEN \"YOUR-UUID-HERE\""
echo ""
echo -e "${BOLD}Optional — Test External Payment Clearance Deep-Link via ADB:${RESET}"
echo "  adb shell am start -W -a android.intent.action.VIEW \\"
echo "    -d \"vyaparflow://payment?type=udhaar&party=Ramesh%20Traders&amount=2450\" \\"
echo "    com.aistudio.vyaparflow.krmxvp"
echo ""
