# Windows version of download-whisper-model.sh. Run from the project folder:
#
#   powershell -ExecutionPolicy Bypass -File scripts\download-whisper-model.ps1
#
$ErrorActionPreference = "Stop"

# whisper.cpp's "base.en" model, 5-bit quantised: English only, ~57 MB.
$Model  = "ggml-base.en-q5_1.bin"
$Sha256 = "4baf70dd0d7c4247ba2b81fafd9c01005ac77c2f9ef064e00dcf195d0e2fdd2f"

$Url  = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/$Model"
$Dest = Join-Path $PSScriptRoot "..\app\src\main\assets\models\whisper-base.bin"

if ((Test-Path $Dest) -and ((Get-FileHash $Dest -Algorithm SHA256).Hash.ToLower() -eq $Sha256)) {
    Write-Host "Whisper model already in place: $Dest"
    exit 0
}

New-Item -ItemType Directory -Force (Split-Path $Dest) | Out-Null
Write-Host "Downloading $Model..."
$ProgressPreference = "SilentlyContinue"   # the progress bar makes Invoke-WebRequest very slow
Invoke-WebRequest -Uri $Url -OutFile "$Dest.part"

if ((Get-FileHash "$Dest.part" -Algorithm SHA256).Hash.ToLower() -ne $Sha256) {
    Remove-Item "$Dest.part"
    throw "Checksum mismatch: the download is corrupted. Please try again."
}
Move-Item -Force "$Dest.part" $Dest
Write-Host "Saved to $Dest"
