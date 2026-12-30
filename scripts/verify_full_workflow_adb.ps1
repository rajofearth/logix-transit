param(
    [string]$ApkPath = "D:\projects\logix-transit\app\build\outputs\apk\debug\app-debug.apk",
    [string]$AdbPath = "D:\andriodtools\platform-tools\adb.exe",
    [string]$DeviceSerial = "",
    [string]$PackageName = "com.logix.transit",
    [string]$MainActivity = "com.logix.transit/.MainActivity",
    [string]$ScreenshotPath = "D:\projects\logix-transit\screenshots\workflow_walkthrough.png",
    [string]$UiDumpPath = "D:\projects\logix-transit\screenshots\workflow_ui_hierarchy.xml",
    [int]$SettleSeconds = 4,
    [switch]$SkipInstall,
    [switch]$ReinstallOnSignatureMismatch
)

$ErrorActionPreference = "Stop"

function Fail([string]$Message, [int]$ExitCode = 1) {
    Write-Error $Message
    exit $ExitCode
}

function Invoke-Adb {
    param(
        [string[]]$Arguments,
        [string]$Serial = ""
    )
    $allArgs = New-Object System.Collections.Generic.List[string]
    if (-not [string]::IsNullOrWhiteSpace($Serial)) {
        $allArgs.Add("-s")
        $allArgs.Add($Serial)
    }
    foreach ($arg in $Arguments) {
        $allArgs.Add($arg)
    }

    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $rawOutput = & $AdbPath @($allArgs.ToArray()) 2>&1
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previousPreference
    }

    return [pscustomobject]@{
        ExitCode = $exitCode
        Output   = ($rawOutput | Out-String)
    }
}

function Parse-BoundsArea([string]$Bounds) {
    $m = [regex]::Match($Bounds, "^\[(\d+),(\d+)\]\[(\d+),(\d+)\]$")
    if (-not $m.Success) { return 0 }
    $width = [int]$m.Groups[3].Value - [int]$m.Groups[1].Value
    $height = [int]$m.Groups[4].Value - [int]$m.Groups[2].Value
    if ($width -le 0 -or $height -le 0) { return 0 }
    return $width * $height
}

function Get-NodeLabel([System.Xml.XmlElement]$Node) {
    $desc = $Node.GetAttribute("content-desc")
    if (-not [string]::IsNullOrWhiteSpace($desc)) { return $desc.Trim() }

    $text = $Node.GetAttribute("text")
    if (-not [string]::IsNullOrWhiteSpace($text)) { return $text.Trim() }

    $childLabels = New-Object System.Collections.Generic.List[string]
    foreach ($child in $Node.SelectNodes(".//node")) {
        $cDesc = $child.GetAttribute("content-desc")
        $cText = $child.GetAttribute("text")
        if (-not [string]::IsNullOrWhiteSpace($cText)) {
            $childLabels.Add($cText.Trim())
        } elseif (-not [string]::IsNullOrWhiteSpace($cDesc)) {
            $childLabels.Add($cDesc.Trim())
        }
    }
    $unique = $childLabels | Select-Object -Unique
    return ($unique -join " / ").Trim()
}

if (-not (Test-Path -LiteralPath $AdbPath)) {
    Fail "adb not found at: $AdbPath"
}

# 1. Verify connected online device (preferring Realme RMX3868 when multiple devices are attached)
Write-Host "[1/6] Checking connected online Android device..." -ForegroundColor Yellow
$devicesRes = Invoke-Adb -Arguments @("devices", "-l")
if ($devicesRes.ExitCode -ne 0) {
    Fail "adb devices failed:`n$($devicesRes.Output)"
}

$onlineLines = ($devicesRes.Output -split "`r?`n") | Where-Object { $_ -match "^\S+\s+device\b" }
if (-not $onlineLines) {
    Fail "No online Android device detected.`n$($devicesRes.Output)"
}

$selectedLine = $null
if (-not [string]::IsNullOrWhiteSpace($DeviceSerial)) {
    $selectedLine = $onlineLines | Where-Object { $_ -match ("^" + [regex]::Escape($DeviceSerial) + "\s+device\b") } | Select-Object -First 1
    if (-not $selectedLine) {
        Fail "Requested device serial '$DeviceSerial' is not online.`n$($devicesRes.Output)"
    }
} else {
    $selectedLine = $onlineLines | Where-Object { $_ -match "RMX3868" } | Select-Object -First 1
    if (-not $selectedLine) {
        $selectedLine = $onlineLines | Select-Object -First 1
    }
}

$selectedSerial = ($selectedLine -split "\s+")[0].Trim()
$deviceModel = (Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "getprop", "ro.product.model")).Output.Trim()
$deviceManufacturer = (Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "getprop", "ro.product.manufacturer")).Output.Trim()
$androidRelease = (Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "getprop", "ro.build.version.release")).Output.Trim()
Write-Host "Device online: $selectedSerial ($deviceManufacturer $deviceModel, Android $androidRelease)" -ForegroundColor Cyan

# 2. Optionally install APK (preserving data unless -ReinstallOnSignatureMismatch is specified on mismatch)
$installStatus = "Skipped (-SkipInstall)"
if ($SkipInstall) {
    Write-Host "`n[2/6] Skipping APK install (-SkipInstall); verifying $PackageName is installed..." -ForegroundColor Yellow
    $pmPathRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "pm", "path", $PackageName)
    if ($pmPathRes.ExitCode -ne 0 -or $pmPathRes.Output -notmatch "package:") {
        Fail "Package $PackageName is not installed on $selectedSerial and -SkipInstall was specified."
    }
    Write-Host "Installed package found: $($pmPathRes.Output.Trim())" -ForegroundColor Green
} else {
    if (-not (Test-Path -LiteralPath $ApkPath)) {
        Fail "APK not found at: $ApkPath"
    }

    $existingPkg = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "pm", "path", $PackageName)
    $alreadyInstalled = ($existingPkg.ExitCode -eq 0 -and $existingPkg.Output -match "package:")

    Write-Host "`n[2/6] Installing APK: $ApkPath" -ForegroundColor Yellow
    $installArgs = if ($alreadyInstalled) { @("install", "-r", $ApkPath) } else { @("install", $ApkPath) }
    $installRes = Invoke-Adb -Serial $selectedSerial -Arguments $installArgs
    Write-Host $installRes.Output.Trim()

    $signatureMismatchPattern = "INSTALL_FAILED_UPDATE_INCOMPATIBLE|INSTALL_PARSE_FAILED_INCONSISTENT_CERTIFICATES|signatures do not match"
    if ($installRes.ExitCode -ne 0 -or $installRes.Output -notmatch "Success") {
        if ($installRes.Output -match $signatureMismatchPattern) {
            if ($ReinstallOnSignatureMismatch) {
                Write-Host "Signature mismatch detected; safely uninstalling $PackageName and reinstalling..." -ForegroundColor DarkYellow
                $uninstallRes = Invoke-Adb -Serial $selectedSerial -Arguments @("uninstall", $PackageName)
                Write-Host $uninstallRes.Output.Trim()
                if ($uninstallRes.ExitCode -ne 0 -and $uninstallRes.Output -notmatch "Success|DELETE_FAILED_INTERNAL_ERROR") {
                    Fail "Failed to uninstall mismatched package ${PackageName}:`n$($uninstallRes.Output)"
                }

                $reinstallRes = Invoke-Adb -Serial $selectedSerial -Arguments @("install", $ApkPath)
                Write-Host $reinstallRes.Output.Trim()
                if ($reinstallRes.ExitCode -ne 0 -or $reinstallRes.Output -notmatch "Success") {
                    Fail "Clean reinstall failed after signature mismatch:`n$($reinstallRes.Output)"
                }
                $installStatus = "Reinstalled cleanly (signature mismatch resolved)"
            } else {
                Fail "APK signature mismatch with existing $PackageName installation. Re-run with -ReinstallOnSignatureMismatch to uninstall and reinstall cleanly."
            }
        } else {
            Fail "APK install failed:`n$($installRes.Output)"
        }
    } else {
        $installStatus = if ($alreadyInstalled) { "Updated in-place (data preserved)" } else { "Fresh install" }
    }
    Write-Host "Install status: $installStatus" -ForegroundColor Green
}

# 3. Cold-launch MainActivity and measure Cold Launch TotalTime
Write-Host "`n[3/6] Force-stopping $PackageName, clearing logcat, and cold-launching $MainActivity..." -ForegroundColor Yellow
Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "am", "force-stop", $PackageName) | Out-Null
Invoke-Adb -Serial $selectedSerial -Arguments @("logcat", "-c") | Out-Null

$launchRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "am", "start", "-W", "-n", $MainActivity)
Write-Host $launchRes.Output.Trim()
if ($launchRes.ExitCode -ne 0 -or $launchRes.Output -match "(?m)^Error:") {
    Fail "Failed to launch ${MainActivity}:`n$($launchRes.Output)"
}

$totalTimeMatch = [regex]::Match($launchRes.Output, "TotalTime:\s*(\d+)")
$totalTimeMs = if ($totalTimeMatch.Success) { [int]$totalTimeMatch.Groups[1].Value } else { $null }
if ($null -ne $totalTimeMs) {
    Write-Host "Cold launch TotalTime: $totalTimeMs ms" -ForegroundColor Green
} else {
    Write-Host "Cold launch TotalTime: not reported by am start -W" -ForegroundColor DarkYellow
}

# 4. Wait for settle, record Total PSS MB, and verify logcat has zero crashes
Write-Host "`n[4/6] Waiting $SettleSeconds seconds for UI settle, reading meminfo, and scanning logcat..." -ForegroundColor Yellow
Start-Sleep -Seconds $SettleSeconds

$pidRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "pidof", $PackageName)
$appPid = $pidRes.Output.Trim()
if ([string]::IsNullOrWhiteSpace($appPid)) {
    Write-Host "Warning: process $PackageName is not running after settle." -ForegroundColor Red
} else {
    Write-Host "Active process PID: $appPid" -ForegroundColor Cyan
}

$memRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "dumpsys", "meminfo", $PackageName)
$totalPssMatch = [regex]::Match($memRes.Output, "TOTAL PSS:\s*(\d+)")
if (-not $totalPssMatch.Success) {
    $totalPssMatch = [regex]::Match($memRes.Output, "(?m)^\s*TOTAL\s+(\d+)\s+")
}

$pssMb = $null
if ($totalPssMatch.Success) {
    $pssKb = [double]$totalPssMatch.Groups[1].Value
    $pssMb = [math]::Round($pssKb / 1024.0, 2)
    Write-Host "Total PSS: $pssMb MB ($pssKb KB)" -ForegroundColor Green
} else {
    Write-Host "Could not parse TOTAL PSS from dumpsys meminfo." -ForegroundColor DarkYellow
    Write-Host $memRes.Output
}

$logcatRes = Invoke-Adb -Serial $selectedSerial -Arguments @("logcat", "-d")
$logLines = $logcatRes.Output -split "`r?`n"
$escapedPkg = [regex]::Escape($PackageName)
$crashHits = New-Object System.Collections.Generic.List[string]

for ($i = 0; $i -lt $logLines.Length; $i++) {
    $line = $logLines[$i]
    if (($line -match "FATAL EXCEPTION" -or $line -match "AndroidRuntime") -and $line -match $escapedPkg) {
        $crashHits.Add($line)
    } elseif ($line -match "FATAL EXCEPTION") {
        $end = [math]::Min($i + 15, $logLines.Length - 1)
        $snippet = ($logLines[$i..$end]) -join "`n"
        if ($snippet -match $escapedPkg) {
            $crashHits.Add($snippet)
        }
    }
}

$hasCrash = ($crashHits.Count -gt 0)
if ($hasCrash) {
    Write-Host "CRASH DETECTED in logcat for ${PackageName}:" -ForegroundColor Red
    $crashHits | Select-Object -Unique | ForEach-Object { Write-Host $_ -ForegroundColor Red }
} else {
    Write-Host "Logcat clean: 0 FATAL EXCEPTION / AndroidRuntime crashes for $PackageName." -ForegroundColor Green
}

# 5. Capture PNG screenshot via raw stdout binary stream (avoids cmd.exe quoting and text encoding corruption)
Write-Host "`n[5/6] Capturing PNG screenshot to: $ScreenshotPath" -ForegroundColor Yellow
$screenshotDir = Split-Path -Parent $ScreenshotPath
if ($screenshotDir -and -not (Test-Path -LiteralPath $screenshotDir)) {
    New-Item -ItemType Directory -Path $screenshotDir -Force | Out-Null
}

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $AdbPath
$psi.Arguments = "-s `"$selectedSerial`" exec-out screencap -p"
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$psi.UseShellExecute = $false
$psi.CreateNoWindow = $true

$proc = [System.Diagnostics.Process]::Start($psi)
$stderrTask = $proc.StandardError.ReadToEndAsync()
$fileStream = [System.IO.File]::Create($ScreenshotPath)
try {
    $proc.StandardOutput.BaseStream.CopyTo($fileStream)
} finally {
    $fileStream.Dispose()
}
$proc.WaitForExit()
$screencapStderr = $stderrTask.GetAwaiter().GetResult()
$screencapExit = $proc.ExitCode
$proc.Dispose()

if ($screencapExit -ne 0 -or -not (Test-Path -LiteralPath $ScreenshotPath)) {
    Fail "Screenshot capture failed (exit $screencapExit): $screencapStderr"
}

$pngItem = Get-Item -LiteralPath $ScreenshotPath
if ($pngItem.Length -lt 8) {
    Fail "Screenshot file is empty or truncated: $ScreenshotPath"
}

$headerBytes = [System.IO.File]::ReadAllBytes($ScreenshotPath)[0..3]
$isValidPng = ($headerBytes[0] -eq 0x89 -and $headerBytes[1] -eq 0x50 -and $headerBytes[2] -eq 0x4E -and $headerBytes[3] -eq 0x47)
if (-not $isValidPng) {
    Fail "Captured screenshot does not have a valid PNG header: $ScreenshotPath"
}
Write-Host "Screenshot saved ($($pngItem.Length) bytes, valid PNG): $ScreenshotPath" -ForegroundColor Green

# 6. Dump UI hierarchy XML via uiautomator and verify accessibility labels & visible buttons
Write-Host "`n[6/6] Dumping UI hierarchy XML and verifying accessibility labels & visible buttons..." -ForegroundColor Yellow
$uiDumpDir = Split-Path -Parent $UiDumpPath
if ($uiDumpDir -and -not (Test-Path -LiteralPath $uiDumpDir)) {
    New-Item -ItemType Directory -Path $uiDumpDir -Force | Out-Null
}

$remoteDumpPath = "/sdcard/window_dump.xml"
$dumpRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "uiautomator", "dump", $remoteDumpPath)
if ($dumpRes.ExitCode -ne 0 -or $dumpRes.Output -notmatch "UI hierchary dumped|UI hierarchy dumped") {
    Write-Host "Initial uiautomator dump busy; retrying after 1 second..." -ForegroundColor DarkYellow
    Start-Sleep -Seconds 1
    $dumpRes = Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "uiautomator", "dump", $remoteDumpPath)
}
Write-Host $dumpRes.Output.Trim()
if ($dumpRes.ExitCode -ne 0 -or $dumpRes.Output -match "ERROR:") {
    Fail "uiautomator dump failed:`n$($dumpRes.Output)"
}

$pullRes = Invoke-Adb -Serial $selectedSerial -Arguments @("pull", $remoteDumpPath, $UiDumpPath)
Invoke-Adb -Serial $selectedSerial -Arguments @("shell", "rm", "-f", $remoteDumpPath) | Out-Null
if ($pullRes.ExitCode -ne 0 -or -not (Test-Path -LiteralPath $UiDumpPath)) {
    Fail "Failed to pull UI hierarchy XML to ${UiDumpPath}:`n$($pullRes.Output)"
}

[xml]$uiXml = Get-Content -LiteralPath $UiDumpPath -Raw -Encoding UTF8
$allNodes = @($uiXml.SelectNodes("//node"))
$appNodes = @($allNodes | Where-Object { $_.GetAttribute("package") -eq $PackageName })

$a11yLabels = New-Object System.Collections.Generic.List[string]
$visibleTexts = New-Object System.Collections.Generic.List[string]
$visibleButtons = New-Object System.Collections.Generic.List[string]

foreach ($node in $appNodes) {
    $area = Parse-BoundsArea ($node.GetAttribute("bounds"))
    $desc = $node.GetAttribute("content-desc")
    $text = $node.GetAttribute("text")
    $clickable = ($node.GetAttribute("clickable") -eq "true")
    $enabled = ($node.GetAttribute("enabled") -ne "false")

    if (-not [string]::IsNullOrWhiteSpace($desc)) {
        $a11yLabels.Add($desc.Trim())
    }
    if (-not [string]::IsNullOrWhiteSpace($text)) {
        $visibleTexts.Add($text.Trim())
    }
    if ($clickable -and $enabled -and $area -gt 0) {
        $btnLabel = Get-NodeLabel $node
        if (-not [string]::IsNullOrWhiteSpace($btnLabel)) {
            $visibleButtons.Add($btnLabel)
        } else {
            $visibleButtons.Add("<unlabeled clickable $($node.GetAttribute('class')) $($node.GetAttribute('bounds'))>")
        }
    }
}

$uniqueA11yLabels = @($a11yLabels | Select-Object -Unique)
$uniqueVisibleTexts = @($visibleTexts | Select-Object -Unique)
$uniqueVisibleButtons = @($visibleButtons | Select-Object -Unique)
$labeledButtons = @($uniqueVisibleButtons | Where-Object { $_ -notlike "<unlabeled*" })

$expectedMarkers = @(
    "Logix Transit",
    "Welcome to Logix",
    "Quick Demo Login",
    "Continue",
    "Where do you want to go?",
    "Speak",
    "Fastest",
    "Cheapest",
    "Comfortable",
    "Least walk",
    "Start Trip",
    "Flight",
    "Switch language",
    "Recenter map",
    "EN"
)
$allDiscoveredStrings = @($uniqueA11yLabels + $uniqueVisibleTexts + $labeledButtons)
$matchedMarkers = @($expectedMarkers | Where-Object {
    $marker = $_
    $allDiscoveredStrings | Where-Object { $_ -like "*$marker*" } | Select-Object -First 1
})

Write-Host "UI hierarchy nodes for ${PackageName}: $($appNodes.Count) (total tree: $($allNodes.Count))" -ForegroundColor Cyan
Write-Host "Accessibility labels (content-desc): $($uniqueA11yLabels.Count)" -ForegroundColor Cyan
if ($uniqueA11yLabels.Count -gt 0) {
    $uniqueA11yLabels | Select-Object -First 15 | ForEach-Object { Write-Host "  [a11y] $_" }
}
Write-Host "Visible clickable buttons: $($uniqueVisibleButtons.Count) (labeled: $($labeledButtons.Count))" -ForegroundColor Cyan
if ($uniqueVisibleButtons.Count -gt 0) {
    $uniqueVisibleButtons | Select-Object -First 15 | ForEach-Object { Write-Host "  [btn]  $_" }
}
if ($matchedMarkers.Count -gt 0) {
    Write-Host "Matched Logix Transit UI markers: $($matchedMarkers -join ', ')" -ForegroundColor Green
}

$uiVerified = ($appNodes.Count -gt 0 -and $uniqueA11yLabels.Count -gt 0 -and $labeledButtons.Count -gt 0)
if (-not $uiVerified) {
    Write-Host "UI hierarchy verification FAILED: expected foreground $PackageName nodes with accessibility labels and labeled visible buttons." -ForegroundColor Red
} else {
    Write-Host "UI hierarchy verified: foreground app rendered accessibility labels and visible interactive buttons." -ForegroundColor Green
}

Write-Host "`n--- Full Workflow ADB Verification Summary ---" -ForegroundColor Cyan
Write-Host "Device:        $selectedSerial ($deviceManufacturer $deviceModel, Android $androidRelease)"
Write-Host "Package:       $PackageName"
Write-Host "Install:       $installStatus"
Write-Host "Cold Launch:   $(if ($null -ne $totalTimeMs) { "$totalTimeMs ms" } else { "n/a" })"
Write-Host "Total PSS:     $(if ($null -ne $pssMb) { "$pssMb MB" } else { "n/a" })"
Write-Host "Crashes:       $(if ($hasCrash) { "FOUND" } else { "None (0)" })"
Write-Host "Screenshot:    $ScreenshotPath ($($pngItem.Length) bytes)"
Write-Host "UI Hierarchy:  $UiDumpPath (nodes=$($appNodes.Count), a11y=$($uniqueA11yLabels.Count), buttons=$($labeledButtons.Count))"

if ($hasCrash) {
    exit 2
}
if (-not $uiVerified) {
    exit 3
}
exit 0
