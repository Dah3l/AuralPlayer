#!/usr/bin/env python3
"""Genera parches delta entre APKs y el manifiesto de actualización.

Parche ADL1: por cada entrada del APK nuevo, si su segmento
(cabecera local + datos) es idéntico al del APK anterior, se
reusa el segmento viejo; si cambió, el segmento nuevo viaja en
el parche. Al final va el directorio central del APK nuevo tal
cual. Reconstruir = pegar segmentos en orden + directorio
central: el resultado es byte a byte el APK nuevo firmado.
"""
import argparse, hashlib, json, struct, sys
from pathlib import Path

def parse_apk(data: bytes):
    eocd = data.rfind(b"PK\x05\x06")
    if eocd < 0:
        raise ValueError("sin EOCD")
    cd_size, cd_offset = struct.unpack_from("<II", data, eocd + 12)
    entries = []
    pos = cd_offset
    while pos < cd_offset + cd_size:
        if data[pos:pos+4] != b"PK\x01\x02":
            break
        name_len, extra_len, comment_len = struct.unpack_from("<HHH", data, pos + 28)
        local_offset = struct.unpack_from("<I", data, pos + 42)[0]
        name = data[pos+46:pos+46+name_len].decode("utf-8", "replace")
        entries.append({"name": name, "local_offset": local_offset})
        pos += 46 + name_len + extra_len + comment_len
    entries.sort(key=lambda e: e["local_offset"])
    for i, e in enumerate(entries):
        end = entries[i+1]["local_offset"] if i + 1 < len(entries) else cd_offset
        e["segment"] = data[e["local_offset"]:end]
    tail = data[cd_offset:]
    return entries, tail

def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

def make_patch(old: bytes, new: bytes, from_v: str, to_v: str) -> bytes:
    old_entries, _ = parse_apk(old)
    new_entries, tail = parse_apk(new)
    old_by_name = {e["name"]: e["segment"] for e in old_entries}
    payload = bytearray()
    meta_entries = []
    for e in new_entries:
        seg = e["segment"]
        if old_by_name.get(e["name"]) == seg:
            meta_entries.append({"name": e["name"], "source": "old"})
        else:
            meta_entries.append({
                "name": e["name"], "source": "new",
                "offset": len(payload), "length": len(seg),
            })
            payload += seg
    header = {
        "fromVersion": from_v,
        "toVersion": to_v,
        "sha256": sha256(new),
        "entries": meta_entries,
        "tailOffset": len(payload),
        "tailLength": len(tail),
    }
    payload += tail
    header_bytes = json.dumps(header).encode("utf-8")
    return b"ADL1" + struct.pack(">I", len(header_bytes)) + header_bytes + bytes(payload)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--new", required=True)
    ap.add_argument("--version", required=True, help="ej. v1.4.0")
    ap.add_argument("--prev-dir", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--repo", default="Dah3l/AuralPlayer")
    ap.add_argument("--tag", default=None,
                    help="tag de la release (defecto: el de --version)")
    ap.add_argument("--manifest-name", default="manifest.json")
    args = ap.parse_args()
    new_path = Path(args.new)
    new = new_path.read_bytes()
    to_v = args.version.lstrip("v")
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    tag = args.tag or args.version
    base = f"https://github.com/{args.repo}/releases/download/{tag}"
    patches = []
    prev_root = Path(args.prev_dir)
    if prev_root.exists():
        for tag_dir in sorted(prev_root.iterdir()):
            if not tag_dir.is_dir():
                continue
            apks = sorted(tag_dir.glob("*.apk"))
            if not apks:
                continue
            from_v = tag_dir.name.lstrip("v")
            patch_name = f"auralplayer.v{from_v}-to-v{to_v}.delta"
            patch = make_patch(apks[0].read_bytes(), new, from_v, to_v)
            (out / patch_name).write_bytes(patch)
            patches.append({
                "fromVersion": from_v,
                "url": f"{base}/{patch_name}",
                "sha256": sha256(patch),
                "size": len(patch),
            })
            print(f"parche {from_v} -> {to_v}: {len(patch)} bytes")
    manifest = {
        "version": to_v,
        "apk": {
            "url": f"{base}/{new_path.name}",
            "sha256": sha256(new),
            "size": len(new),
        },
        "patches": patches,
    }
    (out / args.manifest_name).write_text(json.dumps(manifest, indent=2))
    print(f"manifiesto: {to_v}, {len(patches)} parches")

if __name__ == "__main__":
    main()
