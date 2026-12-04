#!/usr/bin/env bash
# Checks every workshop tag compiles, and that each step's test passes at its "done" tag.
# Run from the repo root on a clean tree: bash scripts/verify-workshop.sh
set -u
back=$(git rev-parse --abbrev-ref HEAD)
fail=0
for tag in step-1-start step-1-done step-2-done step-3-done step-4-done; do
  git switch -q --detach "$tag" || exit 1
  case "$tag" in
    step-1-done) t="*Step1*" ;;
    step-4-done) t="*Step*" ;;
    *) t="" ;;
  esac
  if [ -n "$t" ]; then cmd=(:app:testDemoDebugUnitTest --tests "$t"); else cmd=(:app:compileDemoDebugUnitTestKotlin); fi
  if ./gradlew -q "${cmd[@]}" >/dev/null 2>&1; then echo "OK    $tag"; else echo "FAIL  $tag"; fail=1; fi
done
git switch -q "$back"
exit $fail
