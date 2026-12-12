"""Verify the native foundation on a fresh install of the disposable test AVD."""

import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


APP = "com.ryaneid.atlascraft.nativev2"
RUNNER = f"{APP}.test/androidx.test.runner.AndroidJUnitRunner"


def check(args):
    base = [str(args.adb), "-s", args.serial]

    def adb(*command):
        return subprocess.check_output(base + list(command), timeout=45).decode("utf-8").strip()

    def shell(*command):
        return adb("shell", *command)

    def nodes():
        dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        start = dump.index("<?xml")
        end = dump.index("</hierarchy>") + len("</hierarchy>")
        return list(ET.fromstring(dump[start:end]).iter("node"))

    def find(label, attribute="text"):
        for _ in range(5):
            for node in nodes():
                if node.get(attribute) == label:
                    return node
            time.sleep(0.5)
        raise AssertionError(f"Missing {attribute}: {label}")

    def tap(node):
        x1, y1, x2, y2 = bounds(node)
        shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))

    def bounds(node):
        return tuple(map(int, re.findall(r"\d+", node.attrib["bounds"])))

    def tap_label(text):
        tap(find(text))

    def launch():
        shell("am", "start", "-W", "-n", f"{APP}/.MainActivity")

    if not args.serial.startswith("emulator-") or adb("emu", "avd", "name").splitlines()[0] != "steadfast-qa-api37":
        raise ValueError("The serial must be the verified AtlasCraft test AVD")
    if shell("getprop", "sys.boot_completed") != "1":
        raise RuntimeError("Wait for the emulator to finish booting")
    if f"package:{APP}" in shell("pm", "list", "packages", APP).splitlines():
        raise RuntimeError("First-launch evidence requires an emulator overlay without the native app")

    shell("cmd", "connectivity", "airplane-mode", "enable")
    shell("svc", "wifi", "disable")
    shell("svc", "data", "disable")
    assert shell("settings", "get", "global", "airplane_mode_on") == "1"
    assert shell("settings", "get", "global", "wifi_on") == "0"
    assert adb("install", str(args.apk)).endswith("Success")
    launch()
    find("197 countries to study")
    find("Hello, Explorer")
    tap_label("Open Atlas")
    tap_label("Algeria")
    find("Algiers")
    tap_label("Mark capital studied")
    find("Capital studied")
    shell("input", "keyevent", "4")
    find("Search countries, capitals or regions")

    tap_label("Practice")
    tap_label("Practice capitals")
    options = [
        node for node in nodes()
        if node.get("package") == APP and node.get("text") and node.get("text") not in {"Practice", "Capitals", "⌂", "◎", "◆", "▥", "●",
                                                       "Home", "Atlas", "Progress", "Profile"}
        and not node.get("text", "").startswith("What is the capital of ")
    ]
    assert len(options) == 4, [node.get("text") for node in options]
    tap(options[0])
    find("Next question")
    tap_label("Progress")
    find("Capitals studied: 1")
    find("Answers: 1")

    tap_label("Profile")
    editor = next(node for node in nodes() if node.get("class") == "android.widget.EditText")
    tap(editor)
    shell("input", "keyevent", "KEYCODE_MOVE_END")
    for _ in range(len("Explorer")):
        shell("input", "keyevent", "KEYCODE_DEL")
    shell("input", "text", "AtlasQA")
    shell("input", "keyevent", "4")
    tap_label("Save name")
    tap_label("Dark")
    tap_label("Home")
    find("Hello, AtlasQA")
    shell("am", "force-stop", APP)
    launch()
    find("Hello, AtlasQA")
    tap_label("Profile")
    dark = find("Dark")
    x1, y1, x2, y2 = bounds(dark)
    checked_chips = [
        bounds(node) for node in nodes()
        if node.get("package") == APP and node.get("checkable") == node.get("checked") == "true"
    ]
    assert any(
        left <= x1 < x2 <= right and top <= y1 < y2 <= bottom
        for left, top, right, bottom in checked_chips
    ), "Dark preference was not selected after restart"
    tap_label("Progress")
    find("Capitals studied: 1")
    find("Answers: 1")
    args.screenshot.parent.mkdir(parents=True, exist_ok=True)
    args.screenshot.write_bytes(subprocess.check_output(base + ["exec-out", "screencap", "-p"], timeout=20))
    print("Fresh airplane-mode launch, five destinations, study, quiz and post-restart persistence passed")

    assert adb("install", str(args.test_apk)).endswith("Success")
    report = shell("am", "instrument", "-w", RUNNER)
    print(report)
    assert "OK (2 tests)" in report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", required=True, type=Path)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", required=True, type=Path)
    parser.add_argument("--test-apk", required=True, type=Path)
    parser.add_argument("--screenshot", required=True, type=Path)
    check(parser.parse_args())
