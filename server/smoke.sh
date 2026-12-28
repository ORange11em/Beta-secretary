#!/usr/bin/env bash
# From repository root, in the Python environment in docs/services.md.
set -euo pipefail
umask 077
unset BETA_MODEL_NAME BETA_MODEL_KEY BETA_MODEL_URL
temp=$(mktemp -d)
export BETA_DB="$temp/check.sqlite" BETA_CERT="$temp/test.crt" BETA_KEY="$temp/test.key"
export OPENBLAS_NUM_THREADS=1 OMP_NUM_THREADS=1
server=""
reverse=""
cleanup() {
    if [[ -n "$reverse" ]]; then
        adb shell run-as app.beta.secretary.dev rm -f cache/local-ca.crt cache/pair.tmp || true
        adb reverse --remove tcp:19443 || true
    fi
    if [[ -n "$server" ]]; then
        kill "$server" 2>/dev/null || true
        wait "$server" || true
    fi
    rm -rf -- "$temp"
}
trap cleanup EXIT
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -keyout "$BETA_KEY" -out "$BETA_CERT" \
    -subj "/CN=localhost" -addext "subjectAltName=IP:127.0.0.1,DNS:localhost" 2>"$temp/openssl.log"
python3 server/gateway.py serve &
server=$!
for attempt in {1..80}; do
    kill -0 "$server"
    if curl --noproxy '*' -fs --cacert "$BETA_CERT" https://127.0.0.1:19443/health >/dev/null; then break; fi
    sleep .25
done
curl --noproxy '*' -fsS --cacert "$BETA_CERT" https://127.0.0.1:19443/health
python3 server/test_https.py
python3 server/test_provider.py
if [[ "${1:-}" != "--emulator" ]]; then exit 0; fi
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || { echo 'Use a disposable AVD'; exit 1; }
adb reverse --no-rebind tcp:19443 tcp:19443
reverse=1
adb shell -T "run-as app.beta.secretary.dev sh -c 'cat > cache/local-ca.crt'" <"$BETA_CERT"
python3 server/gateway.py code | adb shell -T "run-as app.beta.secretary.dev sh -c 'cat > cache/pair.tmp'"
adb shell am instrument -w -e privateGateway true -e class app.beta.CloudTest \
    app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner | tee "$temp/android.log"
grep -q 'OK (1 test)' "$temp/android.log"
