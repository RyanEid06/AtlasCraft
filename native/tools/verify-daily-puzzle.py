#!/usr/bin/env python3
"""Check featured puzzle entry, repeat protection, resume, and the five-guess limit."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree as ET

SERIAL = "emulator-5562"
PACKAGE = "com.ryaneid.atlascraft.nativev2.releaseqa"
ACTIVITY = PACKAGE + "/com.ryaneid.atlascraft.nativev2.MainActivity"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default=os.environ.get("ADB", "adb"))
    parser.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL", SERIAL))
    parser.add_argument("--adb-port", default=os.environ.get("ANDROID_ADB_SERVER_PORT"))
    parser.add_argument("--expected-sha", help="Optional exact staging APK SHA-256")
    args = parser.parse_args()
    assets = Path(__file__).resolve().parents[1] / "app/src/main/assets"
    data = json.loads((assets / "reference-map.json").read_text(encoding="utf-8"))
    countries = json.loads((assets / "countries.json").read_text(encoding="utf-8"))
    antarctica = json.loads((assets / "antarctica-context.json").read_text(encoding="utf-8"))
    anchors = {row[0]: (row[2], row[3]) for row in data["projections"][0]["countries"]}

    command = [args.adb]
    if args.adb_port:
        command += ["-P", args.adb_port]
    command += ["-s", args.serial]

    def adb(*parts):
        return subprocess.check_output([*command, *parts], timeout=30)

    def nodes():
        raw = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        start, end = raw.find(b"<?xml"), raw.rfind(b"</hierarchy>")
        if start < 0 or end < 0:
            raise ValueError("Incomplete accessibility tree")
        return list(ET.fromstring(raw[start:end + len(b"</hierarchy>")]).iter("node"))

    def words(tree):
        return [node.get("text") or node.get("content-desc") or "" for node in tree]

    def find(expected):
        recent = []
        for _ in range(10):
            try:
                tree = nodes()
                recent = words(tree)
                if expected(recent):
                    return tree
            except ValueError:
                pass
            time.sleep(.35)
        raise AssertionError(recent)

    def click(tree, label):
        node = next(n for n in tree if n.get("text") == label or n.get("content-desc") == label)
        l, t, r, b = map(int, re.findall(r"\d+", node.get("bounds")))
        adb("shell", "input", "tap", str((l+r)//2), str((t+b)//2))

    def map_pick(tree, code):
        # A daily round may already contain the full inline map.
        if "Expand practice map" in words(tree):
            click(tree, "Expand practice map")
            tree = find(lambda items: "Close expanded map" in items and "World country map" in items)
        view = next(n for n in tree if n.get("content-desc") == "World country map")
        l, t, r, b = map(int, re.findall(r"\d+", view.get("bounds")))
        x, y, w, h = data["frames"][""]
        h = max(h, antarctica["bottom"] + 12 - y)
        wide = max(w, h * (r-l)/(b-t))
        tall = max(h, w * (b-t)/(r-l))
        fx, fy = x - (wide-w)/2, y - (tall-h)/2
        vx, vy = anchors[code]
        adb("shell", "input", "tap", str(round(l+(vx-fx)/wide*(r-l))), str(round(t+(vy-fy)/tall*(b-t))))
        time.sleep(.7)
        tree = nodes()
        if "Close expanded map" in words(tree):
            click(tree, "Close expanded map")

    def world_question(items):
        return "Daily puzzle" in items and "Question 1 of 1" in items and "Pause" in items

    def guesses(count):
        text = "1 guess left" if count == 1 else f"{count} guesses left"
        return find(lambda items: world_question(items) and text in items and "World country map" in items)

    def open_puzzle():
        adb("shell", "am", "start", "-W", "-f", "0x24000000", "-a", "android.intent.action.VIEW",
            "-d", "atlascraft://widget/puzzle", "-n", ACTIVITY)

    assert adb("shell", "getprop", "ro.kernel.qemu").strip() == b"1"
    assert adb("shell", "getprop", "ro.boot.qemu.avd_name").strip() == b"steadfast-qa-api37"
    assert adb("emu", "avd", "name").splitlines()[0].strip() == b"steadfast-qa-api37"
    assert adb("shell", "settings", "get", "global", "airplane_mode_on").strip() == b"1"
    assert adb("shell", "settings", "get", "global", "wifi_on").strip() == b"0"
    package_path = adb("shell", "pm", "path", PACKAGE).decode().strip()
    assert re.fullmatch(r"package:/data/app/[-A-Za-z0-9_/.=~]+/base\.apk", package_path)
    if args.expected_sha:
        assert re.fullmatch(r"[a-fA-F0-9]{64}", args.expected_sha)
        assert adb("shell", "sha256sum", package_path[8:]).split()[0].decode().lower() == args.expected_sha.lower()
    open_puzzle()
    tree = guesses(5)
    prompt = next(item for item in words(tree) if re.fullmatch(r"Find .+ on the map\.", item))
    name = prompt.removeprefix("Find ").removesuffix(" on the map.")
    correct = next(row["code"] for row in countries if row["name"] == name)
    misses = [code for code in ("US", "BR", "IN", "AU", "DZ", "CA", "RU") if code != correct][:5]
    print(f"PASS: the featured puzzle starts directly with five guesses ({name}).", flush=True)
    map_pick(tree, misses[0])
    tree = guesses(4)
    map_pick(tree, misses[0])
    time.sleep(1)
    tree = guesses(4)
    print("PASS: a repeated country does not consume a guess.", flush=True)
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(1)
    def pid():
        return subprocess.run([*command, "shell", "pidof", PACKAGE], check=False,
                              capture_output=True, timeout=15, text=True).stdout.strip()
    original = pid()
    assert original.isdecimal(), "Could not verify the exact staging process before restart"
    # This test reopens via an explicit staging intent; no launcher
    # PendingIntent needs to survive the deliberate process restart.
    adb("shell", "am", "force-stop", PACKAGE)
    for _ in range(8):
        if pid() != original:
            break
        time.sleep(.6)
    assert pid() != original, "The previous staging process did not stop"
    open_puzzle()
    tree = guesses(4)
    assert prompt in words(tree)
    print("PASS: cold restart restored the same target and four remaining guesses.", flush=True)
    for count, country in zip((3, 2, 1, 0), misses[1:]):
        map_pick(tree, country)
        if count:
            tree = guesses(count)
    tree = find(lambda items: "Incorrect" in items and any(item.startswith("Answer") and name in item for item in items))
    assert not any(re.fullmatch(r"\d+ guess(?:es)? left", item) for item in words(tree))
    print("PASS: the fifth distinct miss ended the puzzle and revealed the answer.", flush=True)


if __name__ == "__main__":
    main()
