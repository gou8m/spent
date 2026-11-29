param([string]$task = "assembleDebug")
$env:JAVA_HOME = "$env:USERPROFILE\.bubblewrap\jdk-17.0.21+9"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
Set-Location $PSScriptRoot
& .\gradlew.bat $task -q 2>&1 | Out-String | ForEach-Object { $_ -split "`n" } | Where-Object { $_ -match "^e: |^w: .*Unresolved|error:|FAILED|BUILD|What went wrong|file:///" -or $_ -match "^(Unresolved|Cannot|Type mismatch|None of|Overload|Argument|No value|Expected)" } | Select-Object -First 40
"exit: $LASTEXITCODE"
