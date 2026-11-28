<#
.SYNOPSIS
    VyaparFlow — Android Studio Local Setup Script (Windows PowerShell)

.DESCRIPTION
    Prepares a freshly cloned or exported VyaparFlow repository on Windows so you
    can open and run it immediately in Android Studio without keystore, SDK, or
    Gradle wrapper issues.

.EXAMPLE
    Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
    .\scripts\setup-android-studio.ps1
#>

$ErrorActionPreference = "Stop"

$RootDir = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $RootDir

function Write-Info($msg) { Write-Host "[INFO]  $msg" -ForegroundColor Cyan }
function Write-Ok($msg)   { Write-Host "[OK]    $msg" -ForegroundColor Green }
function Write-Warn($msg) { Write-Host "[WARN]  $msg" -ForegroundColor Yellow }
function Write-Err($msg)  { Write-Host "[ERROR] $msg" -ForegroundColor Red }

Write-Host "==============================================================" -ForegroundColor White
Write-Host "  VyaparFlow — Android Studio Local Environment Setup (Win)" -ForegroundColor White
Write-Host "==============================================================" -ForegroundColor White
Write-Host ""

# ------------------------------------------------------------------------------
# 1. Check Java / JDK (JDK 17+ required for AGP 9.1.1 & Gradle 9.3.1)
# ------------------------------------------------------------------------------
Write-Info "Checking Java installation..."
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
if ($javaCmd) {
    $javaVerLine = (& java -version 2>&1 | Select-Object -First 1).ToString()
    if ($javaVerLine -match '"(\d+)\.') {
        $major = [int]$Matches[1]
        if ($major -ge 17) {
            Write-Ok "Java detected: $javaVerLine"
        } else {
            Write-Warn "Detected $javaVerLine. AGP 9.1.1 / Gradle 9.3.1 require JDK 17 or 21."
            Write-Warn "In Android Studio: Settings -> Build Tools -> Gradle -> Gradle JDK -> Embedded JBR 21."
        }
    } else {
        Write-Ok "Java detected: $javaVerLine"
    }
} else {
    Write-Warn "Java not found on PATH. Android Studio's embedded JBR (JDK 21) will still work inside the IDE."
}

# ------------------------------------------------------------------------------
# 2. Locate Android SDK & configure local.properties
# ------------------------------------------------------------------------------
Write-Info "Checking Android SDK..."
$detectedSdk = $env:ANDROID_HOME
if (-not $detectedSdk) { $detectedSdk = $env:ANDROID_SDK_ROOT }
if (-not $detectedSdk) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    if (Test-Path $defaultSdk) { $detectedSdk = $defaultSdk }
}

if ($detectedSdk -and (Test-Path $detectedSdk)) {
    Write-Ok "Android SDK found at: $detectedSdk"
    $localPropsPath = Join-Path $RootDir "local.properties"
    if (Test-Path $localPropsPath) {
        Write-Ok "local.properties already exists (left unchanged)."
    } else {
        # Escape backslashes and drive colons for Java .properties format
        $escapedSdk = $detectedSdk.Replace("\", "\\").Replace(":", "\:")
        Set-Content -Path $localPropsPath -Value "sdk.dir=$escapedSdk" -Encoding ASCII
        Write-Ok "Created local.properties pointing to $detectedSdk (gitignored)."
    }

    $platform36 = Join-Path $detectedSdk "platforms\android-36"
    if (Test-Path $platform36) {
        Write-Ok "Android SDK Platform 36 is installed."
    } else {
        Write-Warn "Android SDK Platform 36 not found in $detectedSdk\platforms."
        Write-Warn "Install 'Android 16 (API 36)' in Android Studio -> SDK Manager -> SDK Platforms."
    }
} else {
    Write-Warn "Android SDK not detected automatically."
    Write-Warn "Open Android Studio -> SDK Manager, install Android SDK Platform 36, and let Android Studio generate local.properties."
}

# ------------------------------------------------------------------------------
# 3. Decode shared debug.keystore from debug.keystore.base64
# ------------------------------------------------------------------------------
Write-Info "Checking debug.keystore..."
$keystorePath = Join-Path $RootDir "debug.keystore"
$keystoreB64  = Join-Path $RootDir "debug.keystore.base64"

if (Test-Path $keystorePath) {
    Write-Ok "debug.keystore already exists (preserved)."
} elseif (Test-Path $keystoreB64) {
    try {
        $rawB64 = (Get-Content -Path $keystoreB64 -Raw).Trim()
        $bytes  = [Convert]::FromBase64String($rawB64)
        [IO.File]::WriteAllBytes($keystorePath, $bytes)
        Write-Ok "Decoded debug.keystore from debug.keystore.base64."
    } catch {
        Write-Err "Failed to decode debug.keystore.base64: $_"
        exit 1
    }
} else {
    Write-Warn "Neither debug.keystore nor debug.keystore.base64 found."
    Write-Warn "Debug signing in app/build.gradle.kts expects .\debug.keystore."
}

# Print SHA-1 / SHA-256 fingerprints if keytool is available
$keytoolCmd = Get-Command keytool -ErrorAction SilentlyContinue
if ((Test-Path $keystorePath) -and $keytoolCmd) {
    Write-Info "Debug keystore fingerprints (for Firebase Auth / Google Sign-In):"
    & keytool -list -v -keystore $keystorePath -alias androiddebugkey -storepass android -keypass android 2>$null |
        Select-String -Pattern "SHA1:|SHA256:" |
        ForEach-Object { Write-Host "        $($_.Line.Trim())" }
}

# ------------------------------------------------------------------------------
# 4. Create .env from .env.example (Secrets Gradle Plugin)
# ------------------------------------------------------------------------------
Write-Info "Checking .env..."
$envPath        = Join-Path $RootDir ".env"
$envExamplePath = Join-Path $RootDir ".env.example"

if (Test-Path $envPath) {
    Write-Ok ".env already exists."
} elseif (Test-Path $envExamplePath) {
    Copy-Item $envExamplePath $envPath
    Write-Ok "Created .env from .env.example (no GEMINI_API_KEY needed; Firebase AI Logic uses App Check)."
} else {
    New-Item -Path $envPath -ItemType File | Out-Null
    Write-Ok "Created empty .env file."
}

# ------------------------------------------------------------------------------
# 5. Verify Firebase configuration files
# ------------------------------------------------------------------------------
Write-Info "Checking Firebase configuration..."
$googleServices = Join-Path $RootDir "app\google-services.json"
if (Test-Path $googleServices) {
    $gsContent = Get-Content -Path $googleServices -Raw
    if ($gsContent -match "remixed-project-id") {
        Write-Warn "app\google-services.json contains placeholder data ('remixed-project-id')."
        Write-Warn "Replace it with a real google-services.json downloaded from Firebase Console."
    } else {
        Write-Ok "app\google-services.json is present."
    }
} else {
    Write-Warn "app\google-services.json is missing! Download it from Firebase Console and place it in app\."
}

# ------------------------------------------------------------------------------
# 6. Bootstrap Gradle Wrapper (gradlew.bat) if missing
# ------------------------------------------------------------------------------
Write-Info "Checking Gradle Wrapper..."
$gradlewBat = Join-Path $RootDir "gradlew.bat"
$wrapperJar = Join-Path $RootDir "gradle\wrapper\gradle-wrapper.jar"

if ((Test-Path $gradlewBat) -and (Test-Path $wrapperJar)) {
    Write-Ok "Gradle wrapper (gradlew.bat) is ready."
} else {
    $gradleCmd = Get-Command gradle -ErrorAction SilentlyContinue
    if ($gradleCmd) {
        Write-Info "Bootstrapping Gradle Wrapper 9.3.1 using system gradle..."
        & gradle wrapper --gradle-version 9.3.1 --no-daemon | Out-Null
        if ($LASTEXITCODE -eq 0) {
            Write-Ok "Generated gradlew.bat and gradle\wrapper\gradle-wrapper.jar (Gradle 9.3.1)."
        } else {
            Write-Warn "Could not auto-generate Gradle wrapper via CLI. Android Studio will still sync automatically."
        }
    } else {
        Write-Warn "System 'gradle' CLI not found, so gradlew.bat was not generated."
        Write-Warn "No problem — Android Studio will download Gradle 9.3.1 automatically on Gradle Sync."
    }
}

# ------------------------------------------------------------------------------
# 7. Summary & Next Steps
# ------------------------------------------------------------------------------
Write-Host ""
Write-Host "Setup complete! Next steps in Android Studio:" -ForegroundColor Green
Write-Host "  1. Open Android Studio -> File -> Open -> select: $RootDir"
Write-Host "  2. Wait for Gradle Sync (uses AGP 9.1.1, Gradle 9.3.1, compileSdk 36)."
Write-Host "  3. Select a device/emulator with Google Play Services (API 24+)."
Write-Host "  4. Click Run — or tap 'Launch Demo User' on Sign-In for instant offline demo."
Write-Host ""
Write-Host "Optional — Firebase App Check Debug Token (for Cloud Gemini & Firestore):" -ForegroundColor White
Write-Host "  - On first launch, check Logcat for 'DebugAppCheckProvider' to get your debug UUID."
Write-Host "  - Register it in Firebase Console -> App Check -> Apps -> Manage debug tokens."
Write-Host "  - Or pass a pre-registered token in Android Studio Run Configuration -> Launch Flags:"
Write-Host '      --es FIREBASE_APPCHECK_DEBUG_TOKEN "YOUR-UUID-HERE"'
Write-Host ""
Write-Host "Optional — Test External Payment Clearance Deep-Link via ADB:" -ForegroundColor White
Write-Host '  adb shell am start -W -a android.intent.action.VIEW -d "vyaparflow://payment?type=udhaar&party=Ramesh%20Traders&amount=2450" com.aistudio.vyaparflow.krmxvp'
Write-Host ""
