#!/usr/bin/env bash
# Dec 13 batch: installs each app on the emulator, uses it, takes screenshots and checks for crashes.
source scripts/emu-lib.sh

# ---------- Weather Near Me ----------
if want weathernearme; then
P=com.suit.weathernearme
run_app weathernearme $P; adb shell am force-stop $P
start_demo $P --es demo "New\ York,\ US"; sleep 2; shot wx_1_demo; ui_texts 12
swipe_up; shot wx_2_days
adb shell input swipe 540 600 540 1500 300; sleep 1
# the unit switch: New York starts in °F by itself; a tap overrides, Auto goes back; the choice survives a restart
tap_id unitC; sleep 1; shot wx_3_other_unit; ui_texts 12
adb shell am force-stop $P; start_demo $P --es demo "New\ York,\ US"; sleep 2; shot wx_3b_kept_after_restart; ui_texts 12
tap_id unitF; sleep 1; shot wx_3c_f; ui_texts 12
tap_id unitAuto; sleep 1; shot wx_3d_auto_us; ui_texts 12
adb shell am force-stop $P; start_demo $P --es demo "Paris,\ FR"; sleep 2; shot wx_3e_auto_fr; ui_texts 12
dark yes; start_demo $P --es demo "New\ York,\ US"; shot wx_4_dark; dark no
adb shell am force-stop $P
# the real thing: a location fix and the live forecast
net_on
adb emu geo fix -74.00 40.71 >/dev/null 2>&1; adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 30
adb emu geo fix -74.00 40.71 >/dev/null 2>&1; sleep 10
shot wx_5_live; ui_texts 12
tap_id city; sleep 1; adb shell input text "Paris"; adb shell input keyevent 66; sleep 15; hide_kb
shot wx_6_city; ui_texts 12
adb logcat -d | grep -i "weathernearme" | grep -i "exception\| E " | head -10 >> $REPORT
net_off
crashcheck $P
fi

# ---------- Invisible Character ----------
if want invisiblechar; then
P=com.suit.invisiblecharacter
run_app invisiblechar $P; shot ic_1_start; ui_texts 12
adb shell input swipe 200 1010 800 1010 300 2>/dev/null; tap_text "Braille blank"; sleep 1
tap_text "Copy"; sleep 1; shot ic_2_copied; ui_texts 12
echo "  clipboard length (expect >0): $(adb shell cmd clipboard get-primary-clip 2>/dev/null | wc -c)" >> $REPORT
tap_id test; sleep 1; adb shell input text "ab"; sleep 1; hide_kb; shot ic_3_test; ui_texts 14
dark yes; sleep 2; shot ic_4_dark; dark no
crashcheck $P
fi

# ---------- Red Light Screen ----------
if want redlight; then
P=com.suit.redlightscreen
run_app redlight $P; shot rl_1_controls; ui_texts 6
adb shell input tap 540 500; sleep 2; tap_text "Got it"; sleep 2; shot rl_2_full
adb shell input tap 540 500; sleep 2
adb shell input swipe 1000 1500 500 1500 300 2>/dev/null; sleep 1; shot rl_3_changed; ui_texts 6
adb shell input tap 540 500; sleep 2; shot rl_4_deep_red
crashcheck $P
fi

# ---------- Compass with Coordinates ----------
if want compasscoords; then
P=com.suit.compasswithcoordinates
adb shell cmd location set-location-enabled true >/dev/null 2>&1
adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1
run_app compasscoords $P; adb emu geo fix 34.7818 32.0853 >/dev/null 2>&1; sleep 8; shot cp_1_start; ui_texts 12
adb emu sensor set magnetic-field 10:30:-40 >/dev/null 2>&1; sleep 3; shot cp_2_turned; ui_texts 4
swipe_up; shot cp_3_coordinates; tap_text "Copy"; sleep 1
dark yes; sleep 2; shot cp_4_dark; dark no
crashcheck $P
fi

# ---------- Color Picker from Camera ----------
if want colorpicker; then
P=com.suit.colorpickerfromcamera
run_app colorpicker $P; sleep 5; shot col_1_live; ui_texts 10
sleep 3; ui_texts 4
# flashlight button: only there when the camera has a flash
tap_any "Flashlight"; sleep 2; shot col_1b_light_on; tap_any "Flashlight"; sleep 1; shot col_1c_light_off
tap_text "Freeze"; sleep 1; shot col_2_frozen; ui_texts 8
tap_text "Copy HEX"; sleep 1
dark yes; sleep 3; shot col_3_dark; dark no
adb logcat -d | grep -i "colorpicker\|CameraDevice" | grep -i "exception\| E " | head -8 >> $REPORT
crashcheck $P
fi

# ---------- Extra Dim ----------
if want extradim; then
P=com.suit.extradim
layers() { adb shell dumpsys window windows | grep "Window{" | grep "$P" | grep -vc MainActivity; }
run_app extradim $P
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; sleep 1
shot ed_1_off; ui_texts 6
tap_id onSwitch; sleep 3; shot ed_2_on
echo "  dark layers while on (expect 1): $(layers)" >> $REPORT
adb shell input keyevent 3; sleep 3; shot ed_3_home_dimmed
adb shell am start -a android.settings.SETTINGS >/dev/null 2>&1; sleep 4; shot ed_4_settings_dimmed
adb shell input tap 540 900; sleep 3; echo "  after a tap under the dark layer:" >> $REPORT; ui_texts 5
adb shell input keyevent 3; sleep 100
echo "  dark layers after 100 s in the background (expect 1): $(layers)" >> $REPORT
echo "  service alive (expect 1 or more): $(adb shell dumpsys activity services $P | grep -c DimService)" >> $REPORT
shot ed_5_still_dimmed
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
adb shell input swipe 300 590 900 590 400; sleep 2; shot ed_6_darker; ui_texts 4
tap_id onSwitch; sleep 3; shot ed_7_off
echo "  dark layers after switching off (expect 0): $(layers)" >> $REPORT
adb shell appops set $P SYSTEM_ALERT_WINDOW deny; adb shell am force-stop $P
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
tap_id onSwitch; sleep 2; shot ed_8_needs_permission; ui_texts 8
dark yes; sleep 2; shot ed_9_dark; dark no
adb logcat -d | grep -i "extradim" | grep -i "exception\|not allowed" | head -8 >> $REPORT
crashcheck $P
fi

# ---------- eSIM Checker ----------
if want esimchecker; then
P=com.suit.esimchecker
run_app esimchecker $P; shot es_0_real; ui_texts 16
swipe_up; tap_text "Copy result"; sleep 2; shot es_0c_copied
echo "  clipboard length (expect >0): $(adb shell cmd clipboard get-primary-clip 2>/dev/null | wc -c)" >> $REPORT
tap_text "Open SIM settings"; sleep 4; shot es_0b_settings
echo "  after Open SIM settings, on top: $(adb shell dumpsys activity activities | grep -m1 -i 'topResumedActivity\|mResumedActivity' | tr -s ' ')" >> $REPORT
adb shell input keyevent 4; sleep 2
start_demo $P --es demo yes; shot es_1_yes; ui_texts 16
start_demo $P --es demo no; shot es_2_no; ui_texts 8
start_demo $P --es demo off; shot es_3_off; ui_texts 8
start_demo $P --es demo old; ui_texts 5
start_demo $P --es demo wifi; shot es_5_wifi; ui_texts 8
dark yes; start_demo $P --es demo yes; shot es_4_dark; dark no
crashcheck $P
fi

# ---------- 64 Bit Checker ----------
if want bit64checker; then
P=com.suit.bit64checker
run_app bit64checker $P; shot b64_0_real; ui_texts 18; swipe_up
echo "  emulator says: abilist=$(adb shell getprop ro.product.cpu.abilist | tr -d '\r') abilist32=$(adb shell getprop ro.product.cpu.abilist32 | tr -d '\r')" >> $REPORT
tap_text "Copy result"; sleep 2; shot b64_0c_copied
start_demo $P --es demo 64; shot b64_1_64; ui_texts 18
start_demo $P --es demo mixed; shot b64_2_mixed; ui_texts 10
start_demo $P --es demo 32; shot b64_3_32; ui_texts 10
start_demo $P --es demo 64only; shot b64_5_64only; ui_texts 10
dark yes; start_demo $P --es demo 64; shot b64_4_dark; dark no
crashcheck $P
fi

# ---------- Flashlight (the remake of Simple Flashlight) ----------
if want flashlight; then
P=$(echo "${PROPS:-}" | sed -n 's/.*-PflashlightAppId=\([^ ]*\).*/\1/p'); P=${P:-com.suit.flashlight}
A=$P/com.suit.flashlight.MainActivity
torch() { echo "  torch ($1): $(adb shell dumpsys media.camera 2>/dev/null | grep -i -m2 'torch' | tr -s ' ' | tr '\n' ';')" >> $REPORT; }
echo "  camera flash on this emulator: $(adb shell dumpsys media.camera 2>/dev/null | grep -i -m1 'flash.info.available' | tr -s ' ')" >> $REPORT
run_app flashlight $P; shot fl_1_open; ui_texts 12; torch "after opening"
echo "  installed as: $(adb shell dumpsys package $P | grep -m1 versionName | tr -d ' ') $(adb shell dumpsys package $P | grep -m1 versionCode | tr -s ' ')" >> $REPORT
echo "  permissions asked for: $(adb shell dumpsys package $P | grep -c 'android.permission')" >> $REPORT
tap_any "Turn off"; sleep 2; shot fl_2_after_button; ui_texts 6; torch "after the button"
tap_any "Turn on"; sleep 2; ui_texts 3
tap_text "SOS"; sleep 3; shot fl_3_sos; ui_texts 6
tap_text "Strobe"; sleep 3; shot fl_4_strobe; ui_texts 8
tap_text "Steady"; sleep 2; ui_texts 4
adb shell input keyevent 3; sleep 3; torch "after Home, steady light"
adb shell am broadcast -n $P/com.suit.flashlight.ToggleWidget -a com.suit.flashlight.TOGGLE >/dev/null 2>&1; sleep 2; torch "after the home-screen button"
adb shell am start -n $A >/dev/null 2>&1; sleep 4; shot fl_5_back; ui_texts 4
swipe_up; tap_text "Screen light"; sleep 3; shot fl_6_screen_white
tap_any "Warm"; sleep 1; shot fl_7_screen_warm
tap_any "Red"; sleep 1; shot fl_8_screen_red
tap_any "Close"; sleep 2; ui_texts 4
tap_id auto_on; sleep 1; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_9_auto_off_restart; ui_texts 4; torch "restart with auto-on switched off"
tap_id auto_on; sleep 1
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot fl_10_landscape; ui_texts 4
adb shell settings put system user_rotation 0; sleep 2
dark yes; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_11_dark; dark no
adb shell cmd locale set-app-locales $P --locales iw >/dev/null 2>&1; adb shell am force-stop $P; adb shell am start -n $A >/dev/null 2>&1; sleep 5; shot fl_12_hebrew; ui_texts 8
adb shell cmd locale set-app-locales $P --locales en >/dev/null 2>&1
crashcheck $P
fi

# ---------- Clock with Seconds: Hindi (added Dec 17) ----------
if want app; then
P=com.ClockwithSeconds.gigim.basicclockwithseconds
run_app app $P; shot cl_1_english; ui_texts 6
adb shell cmd locale set-app-locales $P --locales hi-IN >/dev/null 2>&1
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
shot cl_2_hindi; ui_texts 6
adb shell input keyevent 82; sleep 2; shot cl_3_hindi_menu; ui_texts 6; adb shell input keyevent 4
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
crashcheck $P
fi

# ---------- Ping Pong Score Keeper (Dec 20) ----------
if want pingpong; then
P=com.suit.pingpongscore
run_app pingpong $P; shot pp_0_start; ui_texts 14
# store pictures first, on a fresh install (default names, sides not swapped)
start_demo $P --es demo 11,0,1,0,0010110100101; shot pp_1_play; ui_texts 14
start_demo $P --es demo 11,0,1,1,01010101010101010101; shot pp_2_deuce; ui_texts 14
start_demo $P --es demo 11,0,1,1,0101010101010101010100; shot pp_3_win; ui_texts 14
start_demo $P --es demo 21,1,2,1,0101101101011010110; shot pp_4_to21; ui_texts 14
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot pp_5_landscape; ui_texts 14
adb shell input tap 500 600; sleep 1; shot pp_5b_landscape_tap; ui_texts 8
adb shell settings put system user_rotation 0; sleep 2
dark yes; start_demo $P --es demo 11,0,1,0,0010110100101; shot pp_6_dark; dark no
adb shell cmd locale set-app-locales $P --locales iw-IL >/dev/null 2>&1; start_demo $P --es demo 11,0,1,0,0010110100101; shot pp_7_hebrew; ui_texts 10
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
# then the buttons
start_demo $P --es demo 11,0,0,0,; ui_texts 6
for i in 1 2 3; do adb shell input tap 270 1100; sleep 1; done
for i in 1 2; do adb shell input tap 810 1100; sleep 1; done
shot pp_8_3_2; ui_texts 14
tap_text "Undo"; sleep 1; ui_texts 12
tap_text "Player 1"; sleep 2; adb shell input text "Dana"; sleep 1; tap_text "OK"; sleep 2; ui_texts 6
tap_text "Swap sides"; sleep 1; shot pp_8b_swapped; ui_texts 12
tap_text "Reset match"; sleep 2; shot pp_8c_reset_q; tap_text "OK"; sleep 2; ui_texts 12
tap_text "Game to 11"; sleep 1; tap_text "Change server"; sleep 1; shot pp_8d_21; ui_texts 12
start_demo $P --es demo 11,0,1,1,0101010101010101010100; tap_text "Next game"; sleep 1; ui_texts 12
crashcheck $P
fi

# ---------- Sensor Test (Dec 20) ----------
if want sensortest; then
P=com.suit.sensortest
# real sensors of the emulator first. The numbers change all the time, so the screen is never
# "idle" and ui_texts (uiautomator dump) cannot read it: pictures only here.
run_app sensortest $P; sleep 3; shot st_0_real
swipe_up; shot st_0b_real_scrolled
adb shell input keyevent 3; sleep 2; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4; shot st_0c_real_back
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot st_0d_real_landscape
adb shell settings put system user_rotation 0; sleep 2
echo "  running after real-sensor steps: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
# store pictures: fixed readings of a phone lying on a table
start_demo $P --es demo 1; shot st_1_demo; ui_texts 40
swipe_up; shot st_2_demo_scrolled; ui_texts 40
dark yes; start_demo $P --es demo 1; shot st_3_dark; dark no
adb shell cmd locale set-app-locales $P --locales iw-IL >/dev/null 2>&1; start_demo $P --es demo 1; shot st_4_hebrew; ui_texts 12
adb shell cmd locale set-app-locales $P --locales ar >/dev/null 2>&1; start_demo $P --es demo 1; shot st_5_arabic; ui_texts 8
adb shell cmd locale set-app-locales $P --locales de-DE >/dev/null 2>&1; start_demo $P --es demo 1; shot st_6_german; ui_texts 12
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system user_rotation 1; sleep 3; shot st_7_demo_landscape; adb shell settings put system user_rotation 0; sleep 2
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
crashcheck $P
fi

# ---------- Time Zone Converter (Dec 23) ----------
if want timezone; then
P=com.suit.timezoneconverter
run_app timezone $P; shot tz_0_first; ui_texts 24
echo "  start time: $(adb logcat -d | grep -m1 "Displayed $P" | sed 's/.*Displayed//' | tr -d '\r')" >> $REPORT
D="America/New_York,Asia/Tokyo"
start_demo $P --es demo $D; shot tz_1_demo; ui_texts 60
swipe_up; shot tz_2_chart; ui_texts 60
start_demo $P --es demo $D; tap_id swap; sleep 1; shot tz_3_swapped; ui_texts 16
tap_id copy; sleep 1; shot tz_3b_copied
tap_id time; sleep 2; shot tz_4_time_picker; adb shell input keyevent 4; sleep 1
tap_id date; sleep 2; shot tz_4b_date_picker; adb shell input keyevent 4; sleep 1
# picker: list, search by abbreviation, country, English city name, nothing found
start_demo $P --es demo $D; tap_id toPlace; sleep 2; shot tz_5_picker; ui_texts 24
tap_id search; adb shell input text "pst"; sleep 2; shot tz_6_search_pst; ui_texts 16
for i in 1 2 3; do adb shell input keyevent 67; done; adb shell input text "india"; sleep 2; ui_texts 10
for i in 1 2 3 4 5; do adb shell input keyevent 67; done; adb shell input text "zzzz"; sleep 2; ui_texts 6
for i in 1 2 3 4; do adb shell input keyevent 67; done; adb shell input text "los%sang"; sleep 2; ui_texts 8
hide_kb; tap_id rowCity; sleep 2; shot tz_7_picked; ui_texts 16
# choices are remembered in normal use
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
tap_id toPlace; sleep 2; tap_id search; adb shell input text "manila"; sleep 2; hide_kb; tap_id rowCity; sleep 2; ui_texts 14
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5; echo "  after restart:" >> $REPORT; ui_texts 14
dark yes; start_demo $P --es demo $D; shot tz_8_dark; tap_id fromPlace; sleep 2; shot tz_8b_dark_picker; dark no
adb shell cmd locale set-app-locales $P --locales iw-IL >/dev/null 2>&1; start_demo $P --es demo $D; shot tz_9_hebrew; ui_texts 18; tap_id toPlace; sleep 2; shot tz_9b_hebrew_picker; tap_id search; adb shell input text "tel"; sleep 2; ui_texts 8
adb shell cmd locale set-app-locales $P --locales ar >/dev/null 2>&1; start_demo $P --es demo $D; shot tz_10_arabic; ui_texts 12
adb shell cmd locale set-app-locales $P --locales de-DE >/dev/null 2>&1; start_demo $P --es demo $D; shot tz_11_german; ui_texts 16
adb shell cmd locale set-app-locales $P --locales th-TH >/dev/null 2>&1; start_demo $P --es demo $D; ui_texts 14
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
start_demo $P --es demo $D
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot tz_12_landscape; tap_id toPlace; sleep 2; shot tz_12b_landscape_picker; adb shell settings put system user_rotation 0; sleep 2
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
crashcheck $P
fi

# ---------- Microphone Test (Dec 23) ----------
if want mictest; then
P=com.suit.microphonetest
run_app mictest $P; shot mt_0_first; ui_texts 12
echo "  start time: $(adb logcat -d | grep -m1 "Displayed $P" | sed 's/.*Displayed//' | tr -d '\r')" >> $REPORT
# the permission question: refuse twice (Android then stops asking and the button opens the settings), then allow
adb shell am force-stop $P; adb shell pm revoke $P android.permission.RECORD_AUDIO; adb shell pm clear-permission-flags $P android.permission.RECORD_AUDIO user-set user-fixed >/dev/null 2>&1
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
deny() { for t in "Don’t allow" "Don't allow" "Deny"; do local xy; xy=$(xy_of "$t"); if [ -n "$xy" ]; then adb shell input tap $xy; echo "  denied with $t" >> $REPORT; return; fi; done; echo "  no deny button" >> $REPORT; }
tap_id start; sleep 2; shot mt_1_question; ui_texts 8; deny; sleep 2; shot mt_1b_refused; ui_texts 12
tap_id start; sleep 2; ui_texts 8
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
if grep -qi "ask again" /tmp/ui.xml; then tap_text "Don't ask again"; sleep 1; fi
deny; sleep 2; shot mt_1c_refused_twice; ui_texts 12
tap_id start; sleep 4; shot mt_1d_settings; echo "  in front: $(adb shell dumpsys activity activities | grep -m1 -E 'mResumedActivity|topResumedActivity' | tr -d '\r' | cut -c1-140)" >> $REPORT
adb shell input keyevent 4; sleep 1
adb shell pm grant $P android.permission.RECORD_AUDIO; adb shell am force-stop $P
# a real recording: the emulator has no microphone, so this shows what a silent or generated input looks like
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5
tap_id start; sleep 1; shot mt_2_running; ui_texts 12; sleep 4; shot mt_2b_five_seconds; ui_texts 12
sleep 8; shot mt_2c_finished; ui_texts 12
tap_id play; sleep 1; shot mt_2d_playing; ui_texts 12; sleep 11; ui_texts 12
# stop early, start again, leave the app in the middle of a test and come back
tap_id start; sleep 1; tap_id start; sleep 2; ui_texts 12
tap_id start; sleep 1; adb shell input keyevent 3; sleep 3
echo "  microphone use after leaving (expect no 'running'): $(adb shell cmd appops get $P RECORD_AUDIO | tr -d '\r' | paste -sd' ')" >> $REPORT
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4; shot mt_3_back; ui_texts 12
start_demo $P --es demo works; shot mt_4_works; ui_texts 12
start_demo $P --es demo listening; shot mt_5_listening; ui_texts 12
start_demo $P --es demo silent; shot mt_6_silent; ui_texts 12
dark yes; start_demo $P --es demo works; shot mt_7_dark; dark no
for l in iw-IL ar de-DE ja-JP th-TH ru-RU; do
adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; start_demo $P --es demo silent; shot mt_8_$l; ui_texts 12
done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system font_scale 1.5; start_demo $P --es demo silent; shot mt_9_big_font; adb shell settings put system font_scale 1.0
start_demo $P --es demo works
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot mt_10_landscape; adb shell settings put system user_rotation 0; sleep 2
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
crashcheck $P
fi

# ---------- Feet and Inches Calculator (Dec 27) ----------
if want feetinch; then
P=com.suit.feetinchescalculator
fi_demo() { adb shell am force-stop $P; adb shell "am start -n $P/.MainActivity --es demo '$1'" >/dev/null 2>&1; sleep 4; }
fi_out() { ui_texts 4; }
run_app feetinch $P; shot fi_0_first; ui_texts 50
for k in 5 ft 3 1/2 + 2 ft 8 in; do tap_key "$k"; done; sleep 1; shot fi_1_sum; echo "  want 7 ft 11 1/2 in:" >> $REPORT; fi_out
tap_key "="; for k in "×" 2; do tap_key "$k"; done; echo "  want 15 ft 11 in:" >> $REPORT; fi_out
tap_key "⌫"; tap_key "⌫"; tap_key "⌫"; echo "  back to the sum:" >> $REPORT; fi_out
tap_id copy; sleep 1; shot fi_2_copied
sleep 1; adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5; echo "  after restart:" >> $REPORT; fi_out
tap_key "⌫"; tap_key "C"; sleep 1; tap_key "5"; tap_key "+"; tap_key "7"; tap_key "ft"; echo "  a unit is missing:" >> $REPORT; fi_out; tap_key "C"
fi_demo "12 ft 6 in * 10 ft 3 in"; shot fi_3_area; echo "  want 128.125 sq ft:" >> $REPORT; fi_out
fi_demo "20 ft * 10 ft * 4 in"; shot fi_4_volume; echo "  want 66.667 cu ft, 2.469 cu yd:" >> $REPORT; fi_out
fi_demo "8 ft : 3 - 3/4 in"; shot fi_5_divide; echo "  want 2 ft 7 1/4 in:" >> $REPORT; fi_out
fi_demo "10 ft : 7"; echo "  rounded:" >> $REPORT; fi_out; for i in 1 2 3; do tap_id round; sleep 1; fi_out; done; tap_id round; tap_id round
fi_demo "5 ft : 0"; fi_out
fi_demo "3 ft 4 1/2 in + 2 ft 7 3/8 in + 11 15/16 in + 6 ft 2 in - 4 ft 5 1/4 in + 1 ft 8 in + 9 5/8 in - 7/8 in"; shot fi_6_long; fi_out
dark yes; fi_demo "5 ft 3 1/2 in + 2 ft 8 in"; shot fi_7_dark; dark no
for l in iw-IL ar de-DE ja-JP; do adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; fi_demo "5 ft 3.5 in + 2 ft 8 in"; shot fi_8_$l; fi_out; tap_key "C"; sleep 1; shot fi_8b_$l; done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system font_scale 1.3; fi_demo "5 ft 3 1/2 in + 2 ft 8 in"; shot fi_9_bigfont; adb shell settings put system font_scale 1.0; sleep 2
fi_demo "5 ft 3 1/2 in + 2 ft 8 in"
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot fi_10_landscape; fi_out; adb shell settings put system user_rotation 0; sleep 2; fi_out
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
crashcheck $P
fi

# ---------- Random Letter Generator (Dec 27) ----------
if want randomletter; then
P=com.suit.randomlettergenerator
run_app randomletter $P; shot rl_0_first; ui_texts 24
tap_id next; sleep 1; ui_texts 3; tap_id letters; sleep 1; ui_texts 3; tap_id next; sleep 1; ui_texts 3
start_demo $P --es demo Q; shot rl_1_one
tap_id copy; sleep 1; shot rl_1b_copied
tap_id more; tap_id more; tap_id more; tap_id more; tap_id next; sleep 1; echo "  five:" >> $REPORT; ui_texts 6
tap_text Vowels; tap_id next; sleep 1; echo "  vowels:" >> $REPORT; ui_texts 3
tap_text Consonants; tap_id small; tap_id next; sleep 1; echo "  small consonants:" >> $REPORT; ui_texts 3; shot rl_2_small
tap_text All; tap_id small; tap_id no_repeats; tap_id next; tap_id next; tap_id next; tap_id next; tap_id next; sleep 1; echo "  no repeats, 25 drawn:" >> $REPORT; ui_texts 14
tap_id next; sleep 1; ui_texts 14; tap_id next; sleep 1; echo "  starts again:" >> $REPORT; ui_texts 14
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5; echo "  after restart (settings kept):" >> $REPORT; ui_texts 14
tap_id no_repeats; sleep 1
start_demo $P --es demo R,M,S,T; shot rl_3_four
start_demo $P --es demo A,K,E,R,T,O,N,S,L,P; shot rl_4_ten
dark yes; start_demo $P --es demo G; shot rl_5_dark; dark no
for l in iw-IL ru-RU ar ja-JP; do adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 5; tap_id next; sleep 1; shot rl_6_$l; ui_texts 14; tap_id alphabet; sleep 1; ui_texts 14; tap_id alphabet; done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system font_scale 1.3; start_demo $P --es demo Q,W; shot rl_7_bigfont; adb shell settings put system font_scale 1.0; sleep 2
start_demo $P --es demo B,H,Z
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; shot rl_8_landscape; ui_texts 6; adb shell settings put system user_rotation 0; sleep 2; ui_texts 3
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
crashcheck $P
fi

# ---------- Headphone Alarm ----------
if want headphonealarm; then
M=headphonealarm; P=com.suit.headphonealarm
# how many sounds of this app are playing now
playing() { local u; u=$(adb shell dumpsys package $P | grep -m1 -o "userId=[0-9]*\|appId=[0-9]*" | grep -o "[0-9]*"); adb shell dumpsys audio | tr -d '\r' > /tmp/audio.txt; echo "  $1: $(grep "u/pid:$u/" /tmp/audio.txt | grep -c "state:started")" >> $REPORT; [ -n "${2:-}" ] && grep "u/pid" /tmp/audio.txt | head -4 | sed 's/^/    /' >> $REPORT; return 0; }
run_app $M $P
if adb shell dumpsys window | grep -q "Application Error"; then tap_text "Close app"; sleep 2; fi
shot ha_0_start
tap_id time; sleep 2; tap_text "OK"; sleep 2; shot ha_1_on
# the test button: start, stop by hand, quick on/off taps, then let it end by itself
tap_id test; sleep 2; echo "  uid $(adb shell dumpsys package $P | grep -m2 -o "userId=[0-9]*" | tr "\n" " ")" >> $REPORT; playing "test sound on (expect 1)" show; shot ha_2_test
tap_id test; sleep 1; playing "stopped by hand (expect 0)"
tap_id test; tap_id test; tap_id test; tap_id test; sleep 1; playing "after quick taps (expect 0)"
tap_id test; sleep 9; playing "ended by itself (expect 0)"
tap_id test; sleep 1; adb shell input keyevent 3; sleep 2; playing "left the app (expect 0)"
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
# the alarm itself, on the speaker so that a sound really plays
tap_id fallbackSpeaker; sleep 1; shot ha_3_speaker
ID=$(adb shell dumpsys alarm | grep -c "$P.RING"); echo "  alarms set: $ID" >> $REPORT
adb shell am broadcast -n $P/.AlarmReceiver -a com.suit.headphonealarm.RING --ei id 1 >/dev/null 2>&1; sleep 4; shot ha_4_ringing
echo "  ringing service: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT; playing "alarm sound on (expect 1)"
tap_id snooze; sleep 2; shot ha_5_snoozed; playing "after snooze (expect 0)"
echo "  ringing after snooze: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT
adb shell am broadcast -n $P/.AlarmReceiver -a com.suit.headphonealarm.RING --ei id 1 >/dev/null 2>&1; sleep 4; playing "second ring (expect 1)"
tap_id stop; sleep 2; playing "after Stop (expect 0)"; shot ha_6_stopped
echo "  ringing after Stop: $(adb shell dumpsys activity services $P | grep -c RingService)" >> $REPORT
# choosing a sound
own() { echo "  $1: $(adb shell dumpsys media.player 2>/dev/null | grep -c "own_sound")" >> $REPORT; }
tap_id sound; sleep 2; shot ha_7_list; ui_texts 16
for n in Chime Bells Marimba Harp "Music box" Birds "Digital beep" Classic; do tap_text "$n"; sleep 1; playing "$n (expect 1)"; done
tap_text Harp; sleep 1; tap_text Cancel; sleep 2; playing "cancelled (expect 0)"; echo "  still Classic:" >> $REPORT; ui_texts 14
tap_id sound; sleep 1; tap_text Marimba; sleep 1; tap_text OK; sleep 2; playing "kept (expect 0)"; echo "  now Marimba:" >> $REPORT; ui_texts 14; shot ha_8_marimba
tap_id test; sleep 1; playing "test sound (expect 1)"; tap_id test; sleep 1
# a sound from the phone
adb push headphonealarm/testdata/mysong.mp3 "/sdcard/Download/My morning song.mp3" >/dev/null 2>&1; adb push headphonealarm/testdata/notasound.mp3 /sdcard/Download/notasound.mp3 >/dev/null 2>&1
for f in "My%20morning%20song" notasound; do adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file:///sdcard/Download/$f.mp3" >/dev/null 2>&1; done
adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null 2>&1; sleep 3
choose() { tap_id sound; sleep 2; tap_text "My own sound…"; sleep 5; shot ha_9_picker_$2; ui_texts 20; tap_text Download; sleep 3; shot ha_9_folder_$2; ui_texts 12; tap_text "$1"; sleep 3; }
choose "My morning song.mp3" a; playing "own sound plays when picked (expect 1)"; own "own file open (expect 1 or more)"; shot ha_10_own; ui_texts 14; sleep 8
adb shell rm -f "'/sdcard/Download/My morning song.mp3'"
tap_id test; sleep 1; own "original deleted, own file still open"; playing "own test (expect 1)"; tap_id test; sleep 1
choose "notasound.mp3" b; shot ha_11_refused; playing "not a sound (expect 0)"; echo "  still My morning song:" >> $REPORT; ui_texts 14
tap_id sound; sleep 2; shot ha_12_list_own; ui_texts 16; tap_text Cancel; sleep 1
ring() { adb shell am broadcast -n $P/.AlarmReceiver -a com.suit.headphonealarm.RING --ei id 1 >/dev/null 2>&1; sleep 4; }
ring; playing "alarm with own sound (expect 1)"; own "own file open"; tap_id stop; sleep 2
# the real alarm at 7:00 with the app closed: the clock is moved to just before it, a day later each time
adb shell settings put global auto_time 0; tap_id repeat; sleep 1; tap_id onSwitch; sleep 1; shot ha_13_daily
real() { adb shell input keyevent 3; sleep 1; adb shell am kill $P; adb shell "date 01${1}06592027.45" >/dev/null 2>&1; sleep 25; echo "  clock $(adb shell date +%H:%M:%S | tr -d '\r')" >> $REPORT; }
quiet() { adb shell am startservice -n $P/.RingService -a com.suit.headphonealarm.service.STOP >/dev/null 2>&1; sleep 2; playing "stopped (expect 0)"; }
real 12; playing "real alarm, own sound (expect 1)"; own "own file open (expect 1 or more)"; shot ha_14_real; quiet
# the copy is damaged, then gone: the alarm must still sound
D=/data/data/$P/files/own_sound; adb shell "echo broken > $D"; real 13; playing "damaged file (expect 1)"; own "own file open (expect 0)"; quiet
adb shell "rm -f $D"; real 14; playing "missing file (expect 1)"; quiet
adb shell settings put global auto_time 1
adb shell am start -n $P/.MainActivity >/dev/null 2>&1; sleep 3; echo "  back to Classic:" >> $REPORT; ui_texts 14
for l in iw-IL de-DE ru-RU vi-VN ja-JP; do adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; sleep 3; tap_id sound; sleep 2; shot ha_l_$l; ui_texts 16; adb shell input keyevent 4; sleep 1; shot ha_m_$l; done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1; sleep 2
adb shell settings put system font_scale 1.3; sleep 2; tap_id sound; sleep 2; shot ha_f_bigfont; adb shell input keyevent 4; adb shell settings put system font_scale 1.0; sleep 2
dark yes; sleep 2; tap_id sound; sleep 2; shot ha_d_dark; adb shell input keyevent 4; sleep 1; shot ha_d_main; dark no
echo "  running at the end: $(adb shell pidof $P | tr -d '\r')" >> $REPORT
adb logcat -d | grep -i "headphonealarm" | grep -i "exception\|ANR in\|StrictMode" | head -10 >> $REPORT
crashcheck $P
fi

# ---------- Keyboard Tester ----------
if want keyboardtester; then
P=com.suit.keyboardtester
run_app keyboardtester $P; shot kt_0_start; ui_texts 10
DEV=$(adb shell getevent -lp 2>/dev/null | tr -d '\r' | awk '/add device/{d=$4} /KEY_Q /{print d; exit}')
echo "  keyboard device: $DEV" >> $REPORT; [ -z "$DEV" ] && adb shell getevent -lp 2>&1 | head -30 >> $REPORT
down() { local s; for s in "$@"; do adb shell "sendevent $DEV 1 $s 1; sendevent $DEV 0 0 0"; done; }
up() { local s; for s in "$@"; do adb shell "sendevent $DEV 1 $s 0; sendevent $DEV 0 0 0"; done; }
press() { local s; for s in "$@"; do down $s; up $s; done; sleep 1; }
front() { echo "  in front: $(adb shell dumpsys window | grep -m1 mCurrentFocus | grep -c $P)" >> $REPORT; }
# real key presses with scan codes: Q A Z Space, then Enter, Esc and Tab, which must not press a button or leave the app
press 16; ui_texts 6; press 30 44 57 28 1 15; echo "  expect 7 tested:" >> $REPORT; ui_texts 8; front
down 31 32 33; sleep 1; echo "  three held:" >> $REPORT; ui_texts 8; shot kt_1_held; up 31 32 33; sleep 1; shot kt_1b_released
press 103 108 105 106 104 109 102 107 110 111 69 98 71 79 82 96; echo "  right-hand keys:" >> $REPORT; ui_texts 8
press 86; echo "  the European key:" >> $REPORT; ui_texts 8; shot kt_2_iso
press 115 114 164; echo "  volume and play:" >> $REPORT; ui_texts 9; shot kt_3_other
press 158; echo "  Back key of the keyboard:" >> $REPORT; ui_texts 9; front
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 4; shot kt_4_landscape; echo "  turned (same numbers):" >> $REPORT; ui_texts 9
press 21; ui_texts 9; adb shell settings put system user_rotation 0; sleep 4; echo "  turned back:" >> $REPORT; ui_texts 9; shot kt_4b_back
tap_id reset; sleep 1; echo "  start again:" >> $REPORT; ui_texts 9; shot kt_5_reset
# the Windows key belongs to Android: the app must survive it and not show a key as held afterwards
down 125; sleep 1; up 125; sleep 2; front; adb shell input keyevent 3; sleep 1; adb shell am start -n $P/.MainActivity >/dev/null 2>&1; sleep 3; press 17; ui_texts 9; shot kt_6_after_win
# no keyboard: the phone's own keyboard
adb shell settings put secure show_ime_with_hard_keyboard 1
start_demo $P --es demo none; shot kt_7_none; ui_texts 10
tap_id phone_keyboard; sleep 4; shot kt_8_phone; echo "  phone keyboard open: $(adb shell dumpsys input_method | grep -c "mInputShown=true")" >> $REPORT
adb shell input tap 540 1400; sleep 1; adb shell input tap 300 1520; sleep 1; adb shell input tap 540 1400; sleep 1; shot kt_9_phone_typed; ui_texts 10
hide_kb; sleep 1; shot kt_10_phone_closed; ui_texts 10
adb shell input text "hello"; sleep 1; ui_texts 10
adb shell input keyevent 4; sleep 2; echo "  phone's Back leaves (expect 0):" >> $REPORT; front
adb shell settings put secure show_ime_with_hard_keyboard 0
# store pictures
A="Esc,F1,F2,F3,F4,1,2,3,4,5,Tab,Q,W,E,R,T,Caps Lock,A,S,D,F,Left Shift,Z,X,C,V,Left Ctrl,Left Alt,Space"
start_demo $P --es demo "'$A;G'"; shot kt_s1_press; ui_texts 9
start_demo $P --es demo "'!L,F9,Numpad 5;Right'"; shot kt_s2_dead; ui_texts 9
start_demo $P --es demo "'$A;J,K,L,U,I,O'"; shot kt_s3_atonce; ui_texts 9
dark yes; start_demo $P --es demo "'$A;Enter'"; shot kt_s4_dark; dark no
adb shell settings put system user_rotation 1; sleep 2; start_demo $P --es demo "'!L,F9,Numpad 5;P'"; shot kt_s5_wide; adb shell settings put system user_rotation 0; sleep 2
for l in iw-IL ru-RU de-DE ja-JP; do adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; start_demo $P --es demo none; shot kt_l_$l; ui_texts 10; start_demo $P --es demo "'$A;Space'"; shot kt_m_$l; ui_texts 10; done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system font_scale 1.3; start_demo $P --es demo none; shot kt_f_none; start_demo $P --es demo "'$A;Page Down'"; shot kt_f_bigfont; adb shell settings put system font_scale 1.0
crashcheck $P
fi

# ---------- Vibration Test ----------
if want vibrationtest; then
P=com.suit.vibrationtest
# Android's own record of vibrations: the last ones of this app
vib() { echo "  $1" >> $REPORT; for s in vibrator_manager vibrator; do adb shell dumpsys $s 2>/dev/null | tr -d '\r' | grep "$P" | sed 's/^ */    /' | tail -2 | cut -c1-330 >> $REPORT; done; }
front() { echo "  in front: $(adb shell dumpsys window | grep -m1 mCurrentFocus | grep -c $P)" >> $REPORT; }
run_app vibrationtest $P; shot vt_0_start; ui_texts 14
tap_id go; shot vt_1_buzz; sleep 3; echo "  after one buzz:" >> $REPORT; ui_texts 14; shot vt_2_ask; vib "one buzz:"
tap_id yes; sleep 1; echo "  yes:" >> $REPORT; ui_texts 14; shot vt_3_yes
tap_id pulses; tap_id go; sleep 4; vib "pulses:"; tap_id no; sleep 1; echo "  no:" >> $REPORT; ui_texts 14; shot vt_4_no
tap_id settings; sleep 3; echo "  sound settings open (expect 0):" >> $REPORT; front; adb shell input keyevent 4; sleep 2; front
tap_id nonstop; tap_id go; sleep 3; echo "  non-stop:" >> $REPORT; ui_texts 14; shot vt_5_nonstop; vib "non-stop, still running:"
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 3; echo "  turned while running:" >> $REPORT; ui_texts 14; shot vt_6_landscape; adb shell settings put system user_rotation 0; sleep 3
tap_id go; sleep 1; echo "  stopped:" >> $REPORT; ui_texts 14; vib "stopped:"
tap_id go; sleep 2; adb shell input keyevent 3; sleep 2; vib "left the app while running:"; adb shell am start -n $P/.MainActivity >/dev/null 2>&1; sleep 3; echo "  back in the app:" >> $REPORT; ui_texts 14
for x in run ask yes no none; do start_demo $P --es demo $x; shot vt_s_$x; ui_texts 14; done
# an emulator without a motor still gets the real order here: it must not crash on older Android versions
start_demo $P --es demo ask; for m in buzz pulses nonstop; do tap_id $m; tap_id go; sleep 4; done; echo "  ordered on any phone (now, Stop):" >> $REPORT; ui_texts 14; tap_id go; sleep 1; ui_texts 14
dark yes; start_demo $P --es demo run; shot vt_s_dark; start_demo $P --es demo yes; shot vt_s_dark_yes; dark no
for l in iw-IL ru-RU de-DE ja-JP tr-TR; do adb shell cmd locale set-app-locales $P --locales $l >/dev/null 2>&1; start_demo $P --es demo ask; shot vt_l_$l; ui_texts 14; start_demo $P --es demo no; shot vt_m_$l; done
adb shell cmd locale set-app-locales $P --locales "" >/dev/null 2>&1
adb shell settings put system font_scale 1.3; start_demo $P --es demo ask; shot vt_f_ask; start_demo $P --es demo no; shot vt_f_no; adb shell settings put system font_scale 1.0
crashcheck $P
fi

cat $REPORT
