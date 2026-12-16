#!/usr/bin/env python3
"""
Patches onnxruntime-android AAR so its JNI bridge (libonnxruntime4j_jni.so)
links cleanly against sherpa-onnx's bundled libonnxruntime.so without
'cannot locate symbol OrtGetApiBase' version mismatch errors.
"""
import os
import re
import struct
import urllib.request
import zipfile

ORT_VERSION = "1.20.0"
ORT_URL = f"https://repo1.maven.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/{ORT_VERSION}/onnxruntime-android-{ORT_VERSION}.aar"
SHERPA_AAR = "app/libs/sherpa-onnx-2.0.4.aar"
ORT_AAR = f"app/libs/onnxruntime-android-{ORT_VERSION}.aar"
PATCHED_AAR = "app/libs/onnxruntime-android-patched.aar"


def elf_hash(name_bytes: bytes) -> int:
    h = 0
    for b in name_bytes:
        h = ((h << 4) + b) & 0xFFFFFFFF
        g = h & 0xF0000000
        if g:
            h ^= (g >> 24)
        h &= ~g & 0xFFFFFFFF
    return h


def detect_sherpa_ort_version(sherpa_aar_path: str) -> bytes | None:
    with zipfile.ZipFile(sherpa_aar_path, "r") as zf:
        for name in zf.namelist():
            if name.endswith("libonnxruntime.so") and "arm64-v8a" in name:
                data = zf.read(name)
                matches = re.findall(rb"VERS_\d+\.\d+\.\d+", data)
                if matches:
                    # Pick the highest version tag
                    def ver_key(v: bytes):
                        parts = v.decode("ascii").replace("VERS_", "").split(".")
                        return tuple(int(p) for p in parts)

                    return max(set(matches), key=ver_key)
    return None


def patch_elf_verneed(so_bytes: bytes, target_ver: bytes) -> bytes:
    data = bytearray(so_bytes)
    if data[:4] != b"\x7fELF":
        return so_bytes

    ei_class = data[4]  # 1 = 32-bit, 2 = 64-bit
    ei_data = data[5]   # 1 = little-endian
    if ei_data != 1:
        return so_bytes

    if ei_class == 2:
        e_shoff = struct.unpack_from("<Q", data, 40)[0]
        e_shentsize, e_shnum = struct.unpack_from("<HH", data, 58)
        sh_fmt = "<IIQQQQIIQQ"
    elif ei_class == 1:
        e_shoff = struct.unpack_from("<I", data, 32)[0]
        e_shentsize, e_shnum = struct.unpack_from("<HH", data, 46)
        sh_fmt = "<IIIIIIIIII"
    else:
        return so_bytes

    sections = []
    for i in range(e_shnum):
        off = e_shoff + i * e_shentsize
        fields = struct.unpack_from(sh_fmt, data, off)
        sections.append(fields)

    SHT_GNU_VERNEED = 0x6FFFFFFE
    patched_count = 0
    for sec in sections:
        sh_type = sec[1]
        if sh_type != SHT_GNU_VERNEED:
            continue
        sh_offset = sec[4]
        sh_size = sec[5]
        sh_link = sec[6]
        sh_info = sec[7]  # number of Verneed entries
        dynstr_off = sections[sh_link][4]
        dynstr_size = sections[sh_link][5]

        pos = sh_offset
        for _ in range(sh_info):
            if pos + 16 > sh_offset + sh_size:
                break
            vn_version, vn_cnt, vn_file, vn_aux, vn_next = struct.unpack_from("<HHIII", data, pos)
            aux_pos = pos + vn_aux
            for _ in range(vn_cnt):
                if aux_pos + 16 > sh_offset + sh_size:
                    break
                vna_hash, vna_flags, vna_other, vna_name, vna_next = struct.unpack_from("<IHHII", data, aux_pos)
                str_start = dynstr_off + vna_name
                str_end = data.find(b"\x00", str_start, dynstr_off + dynstr_size)
                if str_end != -1:
                    ver_str = bytes(data[str_start:str_end])
                    if ver_str.startswith(b"VERS_") and len(target_ver) <= len(ver_str):
                        # Rewrite string in-place (zero-padded if shorter) and update ELF hash
                        data[str_start:str_end] = target_ver + b"\x00" * (len(ver_str) - len(target_ver))
                        new_hash = elf_hash(target_ver)
                        struct.pack_into("<I", data, aux_pos, new_hash)
                        patched_count += 1
                if vna_next == 0:
                    break
                aux_pos += vna_next
            if vn_next == 0:
                break
            pos += vn_next

    print(f"  Patched {patched_count} verneed entries -> {target_ver.decode('ascii')}")
    return bytes(data)


def main():
    if not os.path.exists(SHERPA_AAR):
        print(f"Missing {SHERPA_AAR}, skipping ORT patch.")
        return

    target_ver = detect_sherpa_ort_version(SHERPA_AAR)
    if not target_ver:
        print("Could not detect VERS_* in sherpa-onnx, skipping ORT patch.")
        return
    print(f"Detected sherpa-onnx libonnxruntime.so version tag: {target_ver.decode('ascii')}")

    if not os.path.exists(ORT_AAR):
        print(f"Downloading {ORT_URL}...")
        urllib.request.urlretrieve(ORT_URL, ORT_AAR)

    with zipfile.ZipFile(ORT_AAR, "r") as zin, zipfile.ZipFile(PATCHED_AAR, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            if item.filename.endswith("libonnxruntime.so"):
                # Remove duplicate libonnxruntime.so so sherpa-onnx's copy is used cleanly
                continue
            content = zin.read(item.filename)
            if item.filename.endswith("libonnxruntime4j_jni.so"):
                print(f"Patching {item.filename}...")
                content = patch_elf_verneed(content, target_ver)
            zout.writestr(item, content)

    if os.path.exists(ORT_AAR):
        os.remove(ORT_AAR)
    print(f"Successfully created {PATCHED_AAR}")


if __name__ == "__main__":
    main()
