"""Check the actual journal, shutter scene and inventory on Android 17."""
import json
import re
import struct
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path


def adb(*args):
    return subprocess.check_output(["adb", *args])


def ui_tree():
    deadline = time.monotonic() + 20
    while time.monotonic() < deadline:
        adb("shell", "rm", "-f", "/sdcard/escape.xml")
        try:
            adb("shell", "uiautomator", "dump", "/sdcard/escape.xml")
            return ET.fromstring(adb("shell", "cat", "/sdcard/escape.xml"))
        except (subprocess.CalledProcessError, ET.ParseError):
            time.sleep(.4)
    crash = adb("logcat", "-b", "crash", "-d", "-t", "80").decode(errors="replace")
    raise AssertionError("No readable UI tree after 20 seconds. " + crash)


def find(label):
    for _ in range(5):
        for node in ui_tree().iter("node"):
            if label in (node.get("text"), node.get("content-desc")):
                return tuple(map(int, re.findall(r"\d+", node.attrib["bounds"])))
        time.sleep(.4)
    visible = [(n.get("package"), n.get("text"), n.get("content-desc")) for n in ui_tree().iter("node")]
    crash = adb("logcat", "-b", "crash", "-d", "-t", "50").decode(errors="replace")
    raise AssertionError((label, visible, crash))


def tap(label):
    x1, y1, x2, y2 = find(label)
    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
    time.sleep(1)


def capture(name):
    Path("Escape-" + name + ".png").write_bytes(adb("exec-out", "screencap", "-p"))


PACKAGE = "com.powerfulhimchan.escape"


def saved_state():
    prefs = ET.fromstring(adb("shell", "run-as", PACKAGE, "cat", "shared_prefs/escape.xml"))
    return json.loads(prefs.find("string[@name='story.save']").text)["state"]


def await_state(predicate):
    deadline = time.monotonic() + 17
    state = None
    while time.monotonic() < deadline:
        # SharedPreferences.apply writes asynchronously and renames the XML
        # during replacement. The UI can advance before the file is readable.
        try:
            state = saved_state()
        except (subprocess.CalledProcessError, ET.ParseError):
            time.sleep(.1)
            continue
        if predicate(state):
            return state
        time.sleep(.1)
    raise AssertionError(state)


def art_pixels():
    raw = adb("exec-out", "screencap")
    width, height, pixel_format = struct.unpack_from("<III", raw)
    assert pixel_format in (1, 2), pixel_format
    data = memoryview(raw)[-width * height * 4:]
    return b"".join(data[(y * width + width // 5) * 4:(y * width + width * 4 // 5) * 4]
                    for y in range(height // 5, height * 3 // 10, 2))


def reach_shutter(right_path=False, inspect_train=False):
    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    adb("shell", "wm", "dismiss-keyguard")
    adb("shell", "am", "start", "-S", "-W", "-n", PACKAGE + "/.MainActivity")
    find("이야기 시작")
    capture("Title")
    tap("이야기 시작")
    find("멈춰 선 막차")
    # Capture while the train is still at the platform. An accessibility dump
    # waits for a quiet UI and can outlast the whole departure animation.
    x1, y1, x2, y2 = find("계속")
    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
    await_state(lambda state: state.get("shotIndex") == 1)
    if inspect_train:
        departing = art_pixels()
        capture("Departing")
        time.sleep(4.2)
        assert art_pixels() != departing, "Station did not change as the train left"
    find("막차가 떠난 승강장")
    tap("계속")
    find("빈 창구")
    if inspect_train:
        capture("LitBooth")
    tap("계속")
    # Both scenes use the same two footer buttons. Locate the upper button
    # before the clock starts so a slow accessibility dump cannot consume it.
    x1, y1, x2, y2 = find("왼쪽 개찰구를 지나 손자국을 따라간다")
    upper = (str((x1 + x2) // 2), str((y1 + y2) // 2))
    capture("Gates")
    if right_path:
        global lower_button
        a, b, c, d = find("오른쪽 개찰구를 지나 정차 기록을 확인한다")
        lower_button = (str((a+c)//2), str((b+d)//2))
        adb("shell", "input", "tap", *lower_button)
    else:
        adb("shell", "input", "tap", *upper)
    arrived = await_state(lambda state: state["step"] == 1 and state["page"] == "link")
    assert "timeLeft" not in arrived
    assert arrived["flags"].get("zeroCount" if right_path else "handprint")
    find("정차 기록" if right_path else "마지막 손자국")
    assert "timeLeft" not in saved_state()
    capture("StopRecord" if right_path else "Handprint")
    if right_path:
        adb("shell","am","force-stop",PACKAGE)
        adb("shell","am","start","-W","-n",PACKAGE+"/.MainActivity")
        tap("이어하기")
        find("정차 기록")
        assert len(saved_state()["log"]) == 1
    tap("계속")
    find("모퉁이 너머의 안내 카운터")
    assert "하차 인원 0명" not in " ".join(n.get("text","") for n in ui_tree().iter("node"))
    a, b, c, d = find("계속")
    global shutter_start
    shutter_start = time.monotonic()
    adb("shell", "input", "tap", str((a+c)//2), str((b+d)//2))
    await_state(lambda state: state["step"] == 1 and "timeLeft" in state)
    return upper


adb("install", "-r", "AfterLastTrain-0.11.2.apk")
adb("install","-r","app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk")
engine = adb("shell","am","instrument","-w","-r","com.powerfulhimchan.escape.test/com.powerfulhimchan.escape.SceneChecks").decode()
assert "INSTRUMENTATION_CODE: -1" in engine and "11 memories" in engine, engine
print(engine, flush=True)
# Start the clean-install scenario after the instrumentation process has exited.
adb("shell", "pm", "clear", PACKAGE)
upper = reach_shutter(inspect_train=True)
time.sleep(.35)
capture("Shutter")
adb("shell", "input", "tap", *upper)
time.sleep(.55)
capture("Pickup")
chosen = await_state(lambda state: state["step"] == 2)
assert chosen["flags"].get("radio") and len(chosen["log"]) == 2
find("계속")
capture("CounterAfterPickup")
tap("소지품")
tap("무전기")
find("사용하려면 건전지가 필요하다.")
capture("Inventory")

# Use a fresh run to verify the unattended result on the same timed scene.
adb("shell", "pm", "clear", PACKAGE)
reach_shutter(right_path=True)
early = art_pixels()
time.sleep(3)
assert art_pixels() != early, "Shutter did not move inside the scene"
capture("Closing")
expired = await_state(lambda state: state["step"] == 2)
assert expired["flags"].get("detour") and not expired["flags"].get("radio")
capture("CounterAfterTimeout")
assert len(expired["log"]) == 2 and expired["log"][-1]["label"] == "시간 안에 고르지 못함"
adb("shell", "pm", "clear", PACKAGE)
reach_shutter()
# Both choice footers are anchored at the bottom. Read the lower button
# on the untimed gate scene in the earlier run, then tap it during the timer.
time.sleep(max(0, shutter_start + 7.25 - time.monotonic()))
adb("shell", "input", "tap", *lower_button)
time.sleep(.78)
capture("Run")
escaped = await_state(lambda state: state["step"] == 2)
assert escaped["flags"].get("ran") and not escaped["flags"].get("radio")
adb("shell", "pidof", PACKAGE)

time.sleep(1.5)
find("계속")
tap("계속")
capture("UpperKiosk")

# Start at the old staircase fork through a regular saved game. Both choices
# must play on the same landing and arrive at different chapter openings.
def resume_at(state):
    adb("shell", "am", "force-stop", PACKAGE)
    prefs = ET.Element("map")
    ET.SubElement(prefs, "string", name="story.save").text = json.dumps(
        {"state": state, "checkpoints": [None, None, None, state]})
    subprocess.run(["adb", "shell", "run-as", PACKAGE, "tee", "shared_prefs/escape.xml"],
                   input=ET.tostring(prefs), stdout=subprocess.DEVNULL, check=True)
    adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")
    tap("이어하기")



def staircase_fork(button, expected, screenshot):
    resume_at({"act": 4, "branch": 7, "step": 11, "page": "choice", "flags": {}, "log": []})
    x1, y1, x2, y2 = find(button)
    before = art_pixels()
    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
    time.sleep(1.25)
    capture(screenshot)
    chosen = await_state(lambda s: s["act"] == 5)
    assert chosen["branch"] == expected and chosen["departedView"] == 35
    find("계속")
    assert art_pixels() != before, "Arrival reused the departure scene"
    capture(screenshot + "Arrival")
    return art_pixels()


upper_landing = staircase_fork("계단 끝까지 올라가 직접 확인한다", 14, "Upstairs")
lower_landing = staircase_fork("현재 통로와 안내도를 대조해 돌아간다", 15, "Downstairs")
assert upper_landing != lower_landing, "Both stair exits showed the same destination"

resume_at({"act": 2, "branch": 1, "step": 0, "page": "intro", "flags": {}, "log": []})
find("대합실")
capture("HallScale")


def at(act, branch, step, page="choice", flags=None, log=None):
    resume_at({"act": act, "branch": branch, "step": step, "page": page,
               "flags": flags or {}, "log": log or []})


def visible_text():
    return " ".join(node.get("text", "") for node in ui_tree().iter("node"))


at(1, 0, 2)
tap("대합실 화살표를 따라 모퉁이를 돈다")
find("계속")
capture("KioskPassage")
at(1, 0, 3)
tap("발소리가 지나가면 조용히 계단을 오른다")
find("계속")
capture("SpeakerUpperLanding")
at(1, 0, 5)
tap("3번 기둥 왼쪽으로 돌아 길을 살핀다")
find("기둥 뒤의 계단")
tap("계속")
find("난간 곁에서")
tap("난간 옆에서 발소리가 지나가길 기다린다")
find("층계참의 갈림길")
tap("계속")
find("역무실 문을 열고 들어간다")
at(1, 0, 6, flags={"speaker": True})
tap("기둥 뒤에서 상대가 지나가길 기다린다")
find("계속")
capture("PillarWaiting")

at(1, 0, 4)
tap("안내판에 넣어 숨은 통로를 확인한다")
assert await_state(lambda s: s["page"] == "board")["flags"]["readBoard"]
find("불이 켜진 비상 안내판")
capture("LitRouteBoard")
tap("안내판을 보고 복도로 나간다")
find("기둥에서 갈라지는 길")
assert "안내판에서 본 3번 기둥" in visible_text()
at(1, 0, 4)
tap("건전지를 챙겨 둔다")
assert await_state(lambda s: s["step"] == 5)["page"] == "choice"
find("비품함을 떠나며")
tap("계속")
find("기둥에서 갈라지는 길")
assert "기둥에 붙은 작은 금속판에 ‘3번’" in visible_text()
assert "안내판에서 본 3번 기둥" not in visible_text()
tap("역무실 문 앞까지 가서 방송을 듣는다")
find("역무실 문 앞")
capture("OfficeSpeaker")
tap("계속")
find("등 뒤의 발소리")
tap("계속")
find("잠시 숨을 고른다")

at(1, 0, 7)
x1, y1, x2, y2 = find("역무실 문을 열고 들어간다")
adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
time.sleep(1.95)
capture("OfficeDoorOpening")
find("역무실 문 안쪽")
capture("OfficeThreshold")
tap("계속")
find("역무실")
tap("계속")
find("방송 장비")
tap("녹음된 안내 방송의 시작 시각을 확인한다")
assert await_state(lambda s: s["step"] == 1)["flags"]["clock"]

at(2, 1, 0)
tap("문이 잠금 해제되는 시각을 확인한다")
find("정류장의 소리")
tap("계속")
await_state(lambda s: s["step"] == 1 and "timeLeft" in s)
adb("shell", "input", "tap", *lower_button)
returned = await_state(lambda s: s["step"] == 2)
assert returned["flags"].get("hallWatch") and returned["flags"].get("proofTime")
tap("계속")
find("다시 00:11, 처음 내린 승강장")
assert "막차가 떠난 순간으로 되돌아와 있었다" in visible_text()
capture("HallReturn")

at(2, 0, 1)
# The upper choice always occupies the same footer slot. Avoid an accessibility
# dump during this nine-second decision, as in the shutter timing test above.
adb("shell", "input", "tap", *upper)
picked = await_state(lambda state: state["step"] == 2)
assert picked["log"][-1]["label"] == "안내도를 들고 간다", picked
tap("계속")
find("다시 00:11, 처음 내린 승강장")
passage = visible_text()
assert "안주머니" in passage, passage
capture("PlatformReset")
tap("계속")
find("컵에 남은 물")
capture("OfficeCup")
tap("수위를 찍고 물을 조금 덜어 둔다")
assert await_state(lambda s: s["step"] == 3)["flags"]["cupMeasured"]
at(2, 0, 9, flags={"cupMeasured": True})
passage = visible_text()
assert "사진 속 손잡이" in passage, passage
at(2, 0, 9)
assert "사진 속 손잡이" not in visible_text()

at(2, 0, 8)
tap("인터폰이 어디 있는지 확인한다")
find("계속")
assert "탁상등이 한 번 깜빡였다" in visible_text()
tap("계속")
find("다시 승강장, 00:11")
tap("계속")
tap("책상 끝에 펼쳐진 일지를 읽는다")
find("기록에 남은 여섯 분")
assert "역 폐쇄" in visible_text()

at(3, 0, 10)
tap("통로 끝으로 가서 민서와 만난다")
find("통로 끝에서 만난 민서")
capture("MeetingLanding")
tap("계속")
find("유리 앞의 거리")

# Both tag actions must record their own choice and remain reachable on the same save.
def action_frame(act, branch, step, label, name, delay, button=None):
    at(act, branch, step)
    if button is None:
        x1,y1,x2,y2 = find(label)
        button = (str((x1+x2)//2), str((y1+y2)//2))
    adb("shell", "input", "tap", *button)
    time.sleep(delay)
    capture(name)
    chosen = await_state(lambda state: state["step"] == step+1)
    assert chosen["log"][-1]["label"] == label, chosen

action_frame(2,0,5,"문밖의 모퉁이와 기둥 번호를 찍는다","TagSketch",.67)
action_frame(2,0,5,"돌아서서 방송이 시작된 시각을 찍는다","TagTime",.67)
action_frame(1,0,2,"매점 옆 통로로 가서 안내도를 줍는다","FloorMap",1.01)
action_frame(2,0,1,"안내도를 들고 간다","DeskMap",1.01,upper)

for flag, fragment in [("junctionPhoto","갈림길 사진을 열었다"),("broadcastPhoto","벽시계 사진을 열었다")]:
    at(3, 0, 4, flags={flag: True})
    assert fragment in visible_text()

# Read a 0.5 save with only its original choice label to recover the surviving note.
at(3, 0, 4, log=[{"act": 2, "label": "표찰 한 칸에 정차 시각을 쓴다"}])
passage = visible_text()
assert "기록표에 적어 둔 00:11" in passage, passage

def ending_cast(branch, button, ending_id, minseo, jian):
    at(5, branch, 8)
    tap(button)
    state = await_state(lambda s: s["page"] == "ending")
    assert state["ending"] == ending_id
    for _ in state["shots"]:
        tap("계속")
    find("원하는 막부터 다시 보기")
    prefs = ET.fromstring(adb("shell", "run-as", PACKAGE, "cat", "shared_prefs/escape.xml"))
    archives = [json.loads(n.text) for n in prefs.findall("string") if n.get("name") != "story.save"]
    record = next(a[ending_id][-1] for a in archives if ending_id in a)
    assert (record["withMinseo"], record["withJian"]) == (minseo, jian)

ending_cast(3, "둘을 방송실 쪽으로 안내한다", "broadcast", True, True)
ending_cast(13, "민서와 정차 기록을 갖고 함께 나간다", "receipt", True, False)
ending_cast(13, "지금 가진 자료만 들고 먼저 나간다", "receipt", False, False)

# Preserve discoveries across a new story. Touch the same cards a player uses.
at(5, 3, 8)
tap("둘을 방송실 쪽으로 안내한다")
await_state(lambda s: s["page"] == "ending")
tap("계속")
find("원하는 막부터 다시 보기")
tap("엔딩")
tap("다음 방송")
find("목록으로")
capture("EndingIllustration")
tap("목록으로")
find("미발견")
capture("EndingGallery")
tap("닫기")
tap("이전 선택으로")
await_state(lambda s: s["page"] == "choice" and s["step"] == 8)
adb("shell", "input", "keyevent", "4")
tap("새 이야기")
tap("처음부터")
tap("다음 방송 · 방송이 켜지기 전")
for heading in ["멈춰 선 막차","막차가 떠난 승강장","빈 창구"]:
    find(heading)
    tap("계속")
tap("인터폰으로 남은 사람에게 신호를 보낸다")
remembered = await_state(lambda s: s["page"] == "link" and s["step"] == 1)
assert remembered["flags"]["code"] and remembered["flags"]["signal"]
