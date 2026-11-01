# Frame timing for the app on the connected phone. Measure the release build only: debug Compose is several times slower.
#   .\scripts\jank.ps1            then use the app (scroll the menu, add items, switch tabs) and press Enter
param([string]$Package = "com.nutrice.pos")
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell dumpsys gfxinfo $Package reset | Out-Null
Read-Host "Use the app now, then press Enter"
& $adb shell dumpsys gfxinfo $Package | Select-String "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile|Number Slow UI thread|Number Frame deadline missed"
