# Android Build Verification Skill

When developing Android projects in VS Code, always follow this workflow to catch build errors before pushing to GitHub:

## Prerequisites Check

1. Check if Gradle is already cached locally:
   ```powershell
   Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists" -Recurse -Depth 2 -ErrorAction SilentlyContinue | Where-Object { $_.Name -like "gradle*" } | Select-Object FullName
   ```

2. If Gradle is cached, extract the path:
   ```powershell
   $GRADLE_HOME = "$env:USERPROFILE\.gradle\wrapper\dists\gradle-{version}-bin\{hash}\gradle-{version}"
   ```

3. Create Gradle Wrapper if not exists:
   ```powershell
   & "$GRADLE_HOME\bin\gradle.bat" wrapper --gradle-version 8.9
   ```

4. Set environment variables:
   ```powershell
   $env:ANDROID_HOME = "D:\android-sdk"  # or your SDK path
   $env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
   $env:JAVA_HOME = "D:\android-studio\jbr"  # or your Java path
   ```

## Build Verification Workflow

**ALWAYS run these checks before pushing to GitHub:**

1. Check dependency resolution (fast):
   ```powershell
   & ".\gradlew.bat" :app:dependencies --console=plain --no-daemon
   ```

2. Run full build (mandatory):
   ```powershell
   & ".\gradlew.bat" assembleDebug --console=plain --no-daemon
   ```

3. Verify APK was created:
   ```powershell
   if (Test-Path "app\build\outputs\apk\debug\app-debug.apk") {
       Write-Host "SUCCESS: APK created"
   }
   ```

## Common Issues & Solutions

### 1. Package name confusion

Material icons packages are easy to confuse:

- **Wrong**: `androidx.compose.material3:material3-icons-extended`
- **Correct**: `androidx.compose.material:material-icons-extended`

Code import paths must match:

- **Wrong**: `import androidx.compose.material3.icons.Icons`
- **Correct**: `import androidx.compose.material.icons.Icons`

Icons are in the `material` package, not `material3`.

### 2. Missing Modifier extensions

Common Modifier imports needed:

- `Modifier.size()` → `import androidx.compose.foundation.layout.size`
- `Modifier.width()` → `import androidx.compose.foundation.layout.width`
- `Modifier.height()` → `import androidx.compose.foundation.layout.height`

### 3. Dependency version issues

When using Compose BOM (e.g., `compose-bom:2024.12.01`), some dependencies like `material-icons-extended` are NOT managed by the BOM. Use explicit versions:

```kotlin
implementation("androidx.compose.material:material-icons-extended")
// BOM will resolve version automatically
```

## Verification Commands

```powershell
# Quick dependency check
& ".\gradlew.bat" dependencies --console=plain --no-daemon

# Full build (mandatory)
& ".\gradlew.bat" assembleDebug --console=plain --no-daemon

# Verify APK
Test-Path "app\build\outputs\apk\debug\app-debug.apk"
```

## Local Build vs GitHub Actions

| Aspect | Local Build | GitHub Actions |
|--------|-------------|----------------|
| Time | 10-30 seconds | 3-10 minutes |
| Dependencies | Already cached | Download from scratch |
| Compilation | Full output | Same, but slower |
| Iteration | Fast feedback | Slow feedback |
| **Should be used for** | Development & testing | Release builds & artifacts |

**Rule of thumb**: Always verify with `gradle assembleDebug` locally before pushing to GitHub. This prevents wasted time on failed GitHub Actions builds.

## Setup Steps (First Time Only)

1. Find Gradle in cache or download it
2. Create Gradle Wrapper in project directory
3. Set ANDROID_HOME and JAVA_HOME environment variables
4. Create debug keystore if needed:
   ```powershell
   $env:JAVA_HOME = "D:\android-studio\jbr"
   & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v -keystore signing\debug.keystore -alias zhijia-debug -keyalg RSA -keysize 2048 -validity 10000 -storepass ZhiJiaDebug2026! -keypass ZhiJiaDebug2026! -dname "CN=Unknown, OU=Unknown, O=Unknown, L=Unknown, ST=Unknown, C=Unknown"
   ```
