#!/usr/bin/env python3
"""Check tracked files for local artifacts, oversized blobs, emoji, and image metadata."""

from __future__ import annotations

import re
import struct
import subprocess
import sys
from pathlib import Path

MAX_FILE_BYTES = 5 * 1024 * 1024
ABSOLUTE_PATH = re.compile(r"/(?:data/(?:user|data|local/tmp)|home|Users|root)/[^\s\"')]+|[A-Za-z]:\\Users\\")
SCRATCH_NAME = re.compile(r"(^_tmp_|^scratch|\.bak$|\.orig$|(^|/)server\.log$|\.log$)", re.IGNORECASE)
UNNUMBERED_TODO = re.compile(r"(?://|/\*|#)\s*TODO(?!\(#\d+\))")
EMOJI = re.compile("[\U0001F300-\U0001FAFF\U00002600-\U000027BF\U0001F1E6-\U0001F1FF]")
ALLOWED_JPEG_MARKERS = {0xE0, 0xE2, 0xDB, 0xC0, 0xC2, 0xC4, 0xDA, 0xDD, 0xD9}
ALLOWED_PNG_CHUNKS = {b"IHDR", b"PLTE", b"IDAT", b"IEND", b"iCCP", b"tRNS", b"gAMA", b"sRGB"}
FORBIDDEN_WEBP_CHUNKS = {b"EXIF", b"XMP ", b"ICCP"}


def tracked_files() -> list[Path]:
    output = subprocess.check_output(["git", "ls-files", "-z"])
    return [Path(item.decode("utf-8")) for item in output.split(b"\0") if item]


def image_issues(path: Path) -> list[str]:
    data = path.read_bytes()
    if data.startswith(b"\xff\xd8"):
        index = 2
        while index < len(data) - 1:
            if data[index] != 0xFF:
                break
            while index < len(data) and data[index] == 0xFF:
                index += 1
            if index >= len(data):
                return ["truncated JPEG segment"]
            marker = data[index]
            index += 1
            if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
                continue
            if index + 2 > len(data):
                return ["truncated JPEG segment"]
            length = struct.unpack(">H", data[index : index + 2])[0]
            if marker not in ALLOWED_JPEG_MARKERS:
                return [f"JPEG metadata segment 0x{marker:02X}"]
            index += length
            if marker == 0xDA:
                break
        return []
    if data.startswith(b"\x89PNG\r\n\x1a\n"):
        index = 8
        while index + 8 <= len(data):
            length = struct.unpack(">I", data[index : index + 4])[0]
            chunk = data[index + 4 : index + 8]
            if chunk not in ALLOWED_PNG_CHUNKS:
                return [f"PNG metadata chunk {chunk.decode('latin1')}"]
            index += 12 + length
            if chunk == b"IEND":
                break
        return []
    if len(data) >= 12 and data[:4] == b"RIFF" and data[8:12] == b"WEBP":
        index = 12
        while index + 8 <= len(data):
            chunk = data[index : index + 4]
            size = struct.unpack("<I", data[index + 4 : index + 8])[0]
            if chunk == b"VP8X" and index + 18 <= len(data):
                flags = data[index + 8]
                if flags & 0x20:
                    return ["WebP VP8X ICCP metadata flag"]
                if flags & 0x08:
                    return ["WebP VP8X EXIF metadata flag"]
                if flags & 0x04:
                    return ["WebP VP8X XMP metadata flag"]
            if chunk in FORBIDDEN_WEBP_CHUNKS:
                return [f"WebP metadata chunk {chunk.decode('latin1').strip()}"]
            index += 8 + size + (size & 1)
        return []
    return []


def main() -> int:
    issues: list[str] = []
    files = tracked_files()
    for path in files:
        if not path.is_file():
            continue
        relative = path.as_posix()
        if SCRATCH_NAME.search(relative):
            issues.append(f"{relative}: scratch file name")
        size = path.stat().st_size
        if size > MAX_FILE_BYTES:
            issues.append(f"{relative}: file exceeds 5 MB")

        if path.suffix.lower() in {".jpg", ".jpeg", ".png", ".webp"}:
            issues.extend(f"{relative}: {detail}" for detail in image_issues(path))
            continue

        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        if ABSOLUTE_PATH.search(text):
            issues.append(f"{relative}: absolute machine path")
        if (relative.startswith("app/src/") or relative.startswith("src/")) and EMOJI.search(text):
            issues.append(f"{relative}: decorative Unicode in source tree")
        if UNNUMBERED_TODO.search(text):
            issues.append(f"{relative}: unnumbered TODO")

    for issue in issues:
        print(issue)
    print(f"Scanned {len(files)} tracked files; {len(issues)} issue(s).")
    return 1 if issues else 0


if __name__ == "__main__":
    sys.exit(main())
