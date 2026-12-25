# Only run against a debug installation of TapAlong Smart. No USB debugging needed after setup.
param(
    [Parameter(Mandatory)][string]$Serial,
    [string]$Adb = "adb",
    [string]$Model = (Join-Path $PSScriptRoot "../q17.litertlm")
)
$ErrorActionPreference = 'Stop'
$expected = '362ec1c906a49bbe1e68b118fdb789b70a713063b00ac914043cbda03bcf3d9a'
if ((Get-FileHash -LiteralPath $Model -Algorithm SHA256).Hash -ne $expected) {
    throw 'Unexpected Qwen3 1.7B model checksum.'
}
function Invoke-DeviceAdb {
    & $Adb -s $Serial @args
    if ($LASTEXITCODE -ne 0) { throw 'ADB operation failed.' }
}
Invoke-DeviceAdb shell run-as org.tapalong mkdir -p no_backup
$stage = '/data/local/tmp/tapalong-' + [guid]::NewGuid().ToString('N') + '.litertlm'
try {
    Invoke-DeviceAdb push $Model $stage
    Invoke-DeviceAdb shell "cat $stage | run-as org.tapalong sh -c 'cat > no_backup/qwen-17.part'"
    $deviceHash = Invoke-DeviceAdb shell run-as org.tapalong sha256sum no_backup/qwen-17.part
    if ($deviceHash -notmatch "^$expected ") { throw 'Incomplete model transfer.' }
    Invoke-DeviceAdb shell run-as org.tapalong mv no_backup/qwen-17.part no_backup/qwen-17.litertlm
} finally {
    Invoke-DeviceAdb shell rm $stage
}
