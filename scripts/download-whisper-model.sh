#!/usr/bin/env bash
# Downloads the Whisper speech model that Ember bundles in its APK, and checks it isn't corrupted.
# The model is too big for git (57 MB), so every clone runs this once:
#
#   bash scripts/download-whisper-model.sh
#
set -euo pipefail

# whisper.cpp's "base.en" model, 5-bit quantised: English only, ~57 MB.
# (Ember transcribes English only. For other languages, switch to "ggml-base-q5_1.bin" — same size,
# multilingual — and update SHA256 and TranscriptionService.LANGUAGE.)
MODEL="ggml-base.en-q5_1.bin"
SHA256="4baf70dd0d7c4247ba2b81fafd9c01005ac77c2f9ef064e00dcf195d0e2fdd2f"

URL="https://huggingface.co/ggerganov/whisper.cpp/resolve/main/${MODEL}"
DEST="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/models/whisper-base.bin"

sha256() {
  if command -v sha256sum >/dev/null; then sha256sum "$1" | cut -d' ' -f1; else shasum -a 256 "$1" | cut -d' ' -f1; fi
}

if [[ -f "$DEST" && "$(sha256 "$DEST")" == "$SHA256" ]]; then
  echo "Whisper model already in place: $DEST"
  exit 0
fi

mkdir -p "$(dirname "$DEST")"
echo "Downloading $MODEL…"
curl -fL --retry 3 -o "$DEST.part" "$URL"

if [[ "$(sha256 "$DEST.part")" != "$SHA256" ]]; then
  rm -f "$DEST.part"
  echo "Checksum mismatch: the download is corrupted. Please try again." >&2
  exit 1
fi
mv "$DEST.part" "$DEST"
echo "Saved to $DEST"
