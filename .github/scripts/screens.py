import os, re, subprocess, time

PKG = "com.fakenotify.studio"
os.makedirs("shots", exist_ok=True)


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True).stdout


def shot(name):
    time.sleep(2)
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout
    with open(f"shots/{name}.png", "wb") as f:
        f.write(data)
    print("saved", name)


def find(label):
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = adb("shell", "cat", "/sdcard/ui.xml")
    for node in re.findall(r"<node [^>]*>", xml):
        if f'content-desc="{label}"' in node or f'text="{label}"' in node:
            m = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
            if m:
                return (int(m[1]) + int(m[3])) // 2, (int(m[2]) + int(m[4])) // 2
    return None


def tap(label, scroll=False):
    for _ in range(4):
        pos = find(label)
        if pos:
            adb("shell", "input", "tap", str(pos[0]), str(pos[1]))
            time.sleep(2)
            return True
        if scroll:
            adb("shell", "input", "swipe", "540", "1700", "540", "900", "400")
        time.sleep(2)
    print("not found:", label)
    return False


def type_into(label, text):
    if tap(label, scroll=True):
        adb("shell", "input", "text", text.replace(" ", "%s"))
        time.sleep(1)


adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk")
adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
adb("shell", "svc", "power", "stayon", "true")
adb("shell", "input", "keyevent", "82")
adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
time.sleep(12)
shot("1-home")

tap("Create")
shot("2-create")
type_into("Displayed app name", "Studio")
type_into("Title", "Salut")
type_into("Message", "Aceasta este o notificare de test")
adb("shell", "input", "keyevent", "4")
time.sleep(1)
shot("3-create-filled")
adb("shell", "input", "swipe", "540", "1700", "540", "700", "400")
shot("4-create-bottom")
if tap("Preview", scroll=True):
    shot("5-preview")
    adb("shell", "input", "keyevent", "4")
    time.sleep(2)
if tap("Send", scroll=True):
    time.sleep(3)
    adb("shell", "cmd", "statusbar", "expand-notifications")
    shot("6-notification")
    adb("shell", "cmd", "statusbar", "collapse")
    time.sleep(1)

tap("History")
shot("7-history")
tap("Templates")
shot("8-templates")
tap("Settings")
shot("9-settings")
