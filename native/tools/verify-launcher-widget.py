#!/usr/bin/env python3
"""Verify the actual pinned AtlasCraft staging widget on the named offline AVD.

Before running, install the staging (`.releaseqa`) APK, choose its widget in the
launcher picker, and leave it visible on the home screen. Do not pin the
normal package alongside it. For the cold lesson case, use staging data with
an unfinished daily challenge and no other active practice round.
"""
import argparse
import os
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree as ET

SERIAL = "emulator-5562"
AVD = "steadfast-qa-api37"
PACKAGE = "com.ryaneid.atlascraft.nativev2.releaseqa"
PROVIDER = "com.ryaneid.atlascraft.nativev2.widget.AtlasWidgetReceiver"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default=os.environ.get("ADB", "adb"))
    parser.add_argument("--cta", choices=("auto", "Start learning", "Keep learning"), default="auto")
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()

    def adb(*parts):
        return subprocess.check_output([args.adb, "-s", SERIAL, *parts], timeout=35)

    def text(*parts):
        return adb(*parts).decode("utf-8", errors="replace").strip()

    def hierarchy():
        dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        start, end = dump.find(b"<?xml"), dump.rfind(b"</hierarchy>")
        if start < 0 or end < 0:
            raise ValueError("Launcher hierarchy dump was incomplete")
        return ET.fromstring(dump[start:end + len(b"</hierarchy>")])

    def await_value(read, timeout=25):
        deadline = time.monotonic() + timeout
        last = None
        while time.monotonic() < deadline:
            try:
                value = read()
                if value:
                    return value
            except (ValueError, ET.ParseError, subprocess.CalledProcessError) as error:
                last = error
            time.sleep(.5)
        raise AssertionError(f"Required UI state did not appear: {last}")

    def labels(root):
        return {node.get(key) for node in root.iter("node") for key in ("text", "content-desc") if node.get(key)}

    if text("emu", "avd", "name").splitlines()[0] != AVD:
        raise SystemExit(f"Refusing any device except {SERIAL} ({AVD})")
    if text("shell", "settings", "get", "global", "airplane_mode_on") != "1":
        raise SystemExit("Expected the disposable offline AVD")
    if "package:" not in text("shell", "pm", "path", PACKAGE):
        raise SystemExit("Staging package is not installed")
    # A bound instance (not merely the Installed Providers list) is required.
    state = text("shell", "dumpsys", "appwidget")
    widgets = re.split(r"(?mi)^\s*Widgets:\s*$", state, maxsplit=1)
    if len(widgets) != 2:
        raise SystemExit("Cannot verify an actual widget binding: dumpsys has no Widgets section")
    # Constrain the match to the widget instances below the Widgets header.
    stage_pattern = re.escape(PACKAGE + "/" + PROVIDER)
    normal_pattern = re.escape(PACKAGE.removesuffix(".releaseqa") + "/" + PROVIDER)
    if not re.search(stage_pattern, widgets[1]) or re.search(normal_pattern, widgets[1]):
        raise SystemExit("Pin only AtlasCraft staging's widget on the test launcher, then retry")

    adb("shell", "input", "keyevent", "KEYCODE_HOME")

    accepted = {"Start learning", "Keep learning"} if args.cta == "auto" else {args.cta}

    def widget_action():
        root = hierarchy()
        parents = {child: node for node in root.iter() for child in node}
        matches = [node for node in root.iter("node") if node.get("text") in accepted]
        for label in matches:
            node = label
            while node is not None:
                terms = labels(node)
                if (
                    node.get("clickable") == "true"
                    and "Daily challenge" in terms
                    and node.get("bounds")
                ):
                    actions = [item for item in node.iter("node") if item.get("clickable") == "true"]
                    assert actions == [node], "Widget exposes multiple clickable views"
                    assert not terms.intersection({"Puzzle", "Review", "Learn", "Open", "Play puzzle"}), terms
                    l, t, r, b = map(int, re.findall(r"\d+", node.get("bounds")))
                    assert r > l and b > t, "Widget has no on-screen tap target"
                    return r - max(6, (r - l) // 12), (t + b) // 2, label.get("text")
                node = parents.get(node)
        return None

    def adjacent_page(direction):
        root = hierarchy()
        workspace = next((item for item in root.iter("node")
                          if "workspace" in (item.get("resource-id") or "").lower()
                          and item.get("bounds")), None)
        if workspace is None:
            workspace = next((item for item in root.iter("node") if item.get("content-desc") == "Home"), None)
        if workspace is None:
            # At one edge Pixel Launcher can reveal Discover, which isn't a
            # workspace page. Stop this direction, then try from Home again.
            return False
        l, t, r, b = map(int, re.findall(r"\d+", workspace.get("bounds")))
        a, z = l + int((r-l)*.82), l + int((r-l)*.18)
        if direction == "previous":
            a, z = z, a
        y = t + int((b-t)*.49)
        adb("shell", "input", "swipe", str(a), str(y), str(z), str(y), "430")
        time.sleep(1.1)
        return True

    xy = None
    visited = []
    # Current Android launchers can pin to a new page, then HOME returns
    # to their primary page. Find the actual bound widget without guessing coordinates.
    for direction in ("next", "previous"):
        if direction == "previous":
            adb("shell", "input", "keyevent", "KEYCODE_HOME")
            time.sleep(1.1)
        for i in range(4):
            if i and not adjacent_page(direction):
                break
            try:
                xy = await_value(widget_action, timeout=3.0)
                break
            except AssertionError:
                visited.append(sorted(labels(hierarchy())))
        if xy: break
    if not xy:
        here = hierarchy()
        if args.output:
            args.output.mkdir(parents=True, exist_ok=True)
            ET.ElementTree(here).write(args.output / "launcher-failure.xml", encoding="utf-8")
            (args.output / "launcher-failure.png").write_bytes(adb("exec-out", "screencap", "-p"))
        raise AssertionError("Expected one actionable lesson card; visited launcher pages: " + repr(visited))
    if args.output:
        args.output.mkdir(parents=True, exist_ok=True)
        (args.output / "launcher-widget.png").write_bytes(adb("exec-out", "screencap", "-p"))

    # Stop just the staging app process, not the launcher nor the normal app.
    # Avoid am force-stop: it can invalidate widget PendingIntents on Android 15+.
    for _ in range(7):
        adb("shell", "am", "kill", PACKAGE)
        time.sleep(1.2)
        pid = subprocess.run([args.adb, "-s", SERIAL, "shell", "pidof", PACKAGE],
                             capture_output=True, text=True, timeout=15).stdout.strip()
        if not pid:
            break
    if pid and pid.isdecimal():
        # A Glance broadcast can temporarily protect the staging process from
        # am kill. run-as is restricted to this debuggable package's own UID.
        adb("shell", "run-as", PACKAGE, "kill", "-9", pid)
        time.sleep(1.0)
        pid = subprocess.run([args.adb, "-s", SERIAL, "shell", "pidof", PACKAGE],
                             capture_output=True, text=True, timeout=15).stdout.strip()
    if pid:
        raise SystemExit(f"Staging app remains active (PID {pid}); cannot certify a cold tap")

    adb("shell", "input", "tap", str(xy[0]), str(xy[1]))

    def guided_lesson():
        root = hierarchy()
        terms = labels(root)
        is_staging = any(node.get("package") == PACKAGE for node in root.iter("node"))
        has_guided_step = bool({"Continue", "Ready to recall"}.intersection(terms)) and any(
            re.fullmatch(r"(?:New country|Learn) \d+ of \d+", term) for term in terms)
        return ("guided step" if has_guided_step else "active question") if is_staging and (
            has_guided_step or ("Skip question" in terms and any(
                re.fullmatch(r"Question \d+ of \d+", term) for term in terms))) else None

    result = await_value(guided_lesson, timeout=35)
    if args.output:
        (args.output / "widget-cold-lesson.png").write_bytes(adb("exec-out", "screencap", "-p"))
    print(f"PASS: pinned staging widget shows one clickable {xy[2]!r} card; cold card tap opened {result}.")


if __name__ == "__main__":
    main()
