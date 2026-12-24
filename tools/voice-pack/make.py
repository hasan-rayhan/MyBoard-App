#!/usr/bin/env python3
"""Makes the files that MyBoard downloads for offline voice typing, one for each kind of processor. usage: make.py OUTDIR
The result is always the same, VoicePack.kt has the checksums. Needs onnx==1.24.0 and onnxruntime==1.29.0."""
import hashlib, os, sys, tarfile, urllib.request, zipfile
out = sys.argv[1]; cache = os.path.join(out, "cache"); os.makedirs(cache, exist_ok=True)
BASE = "https://github.com/k2-fsa/sherpa-onnx/releases/download/"
MODEL = "sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09"
FILES = {"aar": (BASE + "v1.12.20/sherpa-onnx-static-link-onnxruntime-1.12.20.aar", "c8a88a8390ea699b24c49a31c56e8b2e3515c5cd5a2a49f8555a3b3fd68d253a"),
         "model": (BASE + f"asr-models/{MODEL}.tar.bz2", "1bc89d81ee33ba7ddef8454736aeeb55e3cc1593274272485c6da342202b4b18")}
LICENSE = """Offline Bangla speech recognition for MyBoard
libsherpa-onnx-jni.so: sherpa-onnx 1.12.20 with ONNX Runtime, https://github.com/k2-fsa/sherpa-onnx (Apache-2.0; ONNX Runtime: MIT)
encoder, decoder, joiner, tokens: https://huggingface.co/alphacep/vosk-model-small-streaming-bn (Apache-2.0), converted to 8 bit
"""
def get(name):
    url, sha = FILES[name]; path = os.path.join(cache, name)
    if not os.path.exists(path): urllib.request.urlretrieve(url, path)
    actual = hashlib.sha256(open(path, "rb").read()).hexdigest()
    if actual != sha: os.remove(path); raise SystemExit(f"{name}: unexpected file {actual}")
    return path
names = ("encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"); files = {"LICENSE.txt": LICENSE.encode()}
with tarfile.open(get("model")) as t:
    for n in names: open(os.path.join(cache, n), "wb").write(t.extractfile(f"{MODEL}/{n}").read())
    open(os.path.join(out, "sample.wav"), "wb").write(t.extractfile(f"{MODEL}/test_wavs/0.wav").read())  # for the emulator test
from onnxruntime.quantization import QuantType, quantize_dynamic
for n in names:
    path = os.path.join(cache, n)
    if n in ("encoder.onnx", "joiner.onnx"):
        quantize_dynamic(path, path + ".int8", weight_type=QuantType.QInt8, op_types_to_quantize=["MatMul"]); path += ".int8"
    files[n] = open(path, "rb").read()
with zipfile.ZipFile(get("aar")) as aar:
    for abi in ("arm64-v8a", "armeabi-v7a", "x86_64"):
        name = f"voice-bn-1-{abi}.zip"; path = os.path.join(out, name)
        with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
            for n, data in [*sorted(files.items()), ("libsherpa-onnx-jni.so", aar.read(f"jni/{abi}/libsherpa-onnx-jni.so"))]:
                z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED, 9)
        data = open(path, "rb").read(); print(name, len(data), hashlib.sha256(data).hexdigest())
