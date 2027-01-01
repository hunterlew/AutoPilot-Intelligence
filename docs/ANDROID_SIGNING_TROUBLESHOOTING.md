# Android APK 签名与更新校验排障手册

适用仓库：`hunterlew/AutoPilot-Intelligence`  
适用开发分支：`release/2.0.0`（这是 Git 分支名；应用版本号独立生成，例如 `2.0.1.134`）。

## 1. 先区分两种完全不同的“校验失败”

### A. 应用内下载完整性校验失败

应用更新逻辑在 `MainActivity.kt` 的 `downloadAndVerifyApk()` 中执行：

1. 从 GitHub Release 下载 APK。
2. 计算下载文件的 SHA-256。
3. 与 GitHub Release API 的 `assets[].digest` 比较。
4. 再检查 APK 的 applicationId 和 versionName。
5. 通过后才调用 Android 安装界面。

因此，应用内出现“安装包完整性校验未通过”，首先应检查下载到的文件是否与 Release asset digest 一致。**这不是签名证书不匹配的证据。**

### B. Android 系统安装时提示签名不一致

这是 Android Package Manager 的签名兼容性检查。要比较的是：

- 手机当前已安装 APK 的 signer certificate SHA-256；
- 新 APK 的 signer certificate SHA-256。

两者必须一致（本项目没有设计签名轮换方案）。只看 keystore 文件指纹或密钥算法名称还不够，必须检查最终 APK。

## 2. 本项目的固定签名配置

- Gradle 文件：`app/build.gradle.kts`
- Gradle signing config：`stableDebug`
- Gradle 引用的 keystore：`signing/debug.keystore`
- 仓库保存的恢复来源：`signing/debug.keystore.b64`
- GitHub Actions 在构建前恢复 keystore，再执行 Gradle 构建。
- 现有构建使用 ECDSA 证书。不要自行生成 RSA/ECDSA 新密钥来“修复”问题。

**禁止事项：**

- 不要运行 `keytool -genkeypair` 生成替代密钥。
- 不要更改 keyAlias、storePassword、keyPassword 或 signingConfig。
- 不要删除、覆盖或轮换原始 keystore。
- 不要把 keystore、Base64 内容、密码写入日志、Issue、聊天记录或新的提交。
- 不要为了消除安装错误而更改 applicationId/package name。
- 不要把 `2.0.1.134` 当作 Git 分支名；它是 versionName 与 build number 的组合。

## 3. Windows 本地恢复原始 keystore

在仓库根目录 PowerShell 执行：

```powershell
New-Item -ItemType Directory -Force signing | Out-Null
$b64 = (Get-Content .\signing\debug.keystore.b64 -Raw).Trim()
[IO.File]::WriteAllBytes(
  (Join-Path (Get-Location) 'signing\debug.keystore'),
  [Convert]::FromBase64String($b64)
)
```

只恢复仓库中已有的原始文件，不要生成新密钥。

查看证书信息（不要把密码写进命令历史；按提示输入）：

```powershell
keytool -list -v -keystore .\signing\debug.keystore -alias zhijia-debug
```

检查 SHA-256 证书指纹是否与已知的原始证书一致。算法名称（例如 ECDSA）只能作为辅助信息，不能代替指纹比较。

## 4. 检查最终 APK，而不是只检查 keystore

确保 Android SDK Build Tools 已安装，然后：

```powershell
apksigner verify --verbose --print-certs .\app\build\outputs\apk\debug\app-debug.apk
```

记录 `Signer #1 certificate SHA-256 digest`。

如需与手机已安装版本比较，可使用 ADB：

```powershell
adb shell pm path com.autopilot.intelligence
adb pull <上一步返回的 base.apk 路径> .\installed.apk
apksigner verify --verbose --print-certs .\installed.apk
```

比较手机 APK 与新 APK 的 signer certificate SHA-256 digest。**必须完全一致**，然后再检查 versionCode 是否递增。

## 5. 检查应用内下载完整性

从 GitHub Release API 读取目标版本的 asset：

```text
https://api.github.com/repos/hunterlew/AutoPilot-Intelligence/releases/tags/beta-latest
```

找到 APK 对应的：

- `assets[].browser_download_url`
- `assets[].digest`

下载该 URL 后，在 Windows 计算：

```powershell
Get-FileHash .\app-debug.apk -Algorithm SHA256
```

将结果转换为小写十六进制后，与 Release asset 的 `sha256:` 后面 64 位值比较。

- 不一致：排查下载中断、代理/网络返回内容、Release asset 是否被替换、客户端是否拿到了旧的 digest。
- 一致：下载完整性检查通过；若安装仍失败，再检查 APK 包名、versionName、versionCode 和签名证书。

不要把 GitHub Actions artifact ZIP 的 digest 与 ZIP 内 APK 的 digest 混淆，它们是两个不同文件。

## 6. 本地构建的正确顺序

```powershell
git fetch origin --prune
git switch release/2.0.0
git pull --ff-only origin release/2.0.0

# 确认原始 signing/debug.keystore 已按第 3 节恢复
gradle :app:signingReport --no-daemon --console=plain
gradle testDebugUnitTest lintDebug --no-daemon --console=plain
gradle assembleDebug --no-daemon --console=plain -PbuildNumber=<构建号> -PappVersion=2.0.1.<构建号>

apksigner verify --verbose --print-certs .\app\build\outputs\apk\debug\app-debug.apk
```

构建号必须使用实际分配的构建号；不要随意复用旧 build number 作为新发布版本。

## 7. CI 自动防回归

GitHub Actions 在 APK 构建后增加签名验证步骤：

1. 使用 `apksigner verify` 验证 APK 签名结构。
2. 使用 Gradle `signingReport` 读取当前项目实际配置的 debug signer SHA-256。
3. 与 APK 内 signer SHA-256 比较。
4. 不一致时立即让 workflow 失败，不上传、不发布该 APK。

这样可以发现“keystore 文件恢复了，但 Gradle 实际构建没有使用它”的情况。

## 8. 已核实的云端基线

- 2.0.1.132：GitHub Actions Run #132，分支 `release/2.0.0`，提交 `36faf3cccb93be9b249b64a602737c39250c2d9d`。
- 2.0.1.134：GitHub Actions Run #134，分支 `release/2.0.0`，提交 `dc8b34db3f0b88adbefcac6ff9c3c3ab5977f098`，CI 成功。
- 两个提交的 `signing/debug.keystore.b64` blob SHA 相同，`app/build.gradle.kts` blob SHA 相同，workflow 签名恢复配置相同。
- 已下载 Run #134 的 APK，计算出的 SHA-256 与 GitHub Release `beta-latest` asset 的 digest 一致。

注意：以上证明云端 134 的 APK 与发布页文件完整性一致，且构建配置未发生签名密钥文件变更；不能替代用户设备上实际安装 APK 与待安装 APK 的 signer 指纹比对。
