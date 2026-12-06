@echo off
setlocal
where adb >nul 2>nul
if errorlevel 1 (
  echo ADB не найден. Установи Android Platform Tools и добавь adb в PATH.
  pause
  exit /b 1
)
adb start-server
adb devices
echo Подтверди USB debugging на магнитоле, если появится запрос.
set OUT=Dargo_ADB_Report
if not exist "%OUT%" mkdir "%OUT%"
adb shell getprop > "%OUT%\getprop.txt" 2>&1
adb shell service list > "%OUT%\service_list.txt" 2>&1
adb shell dumpsys -l > "%OUT%\dumpsys_services.txt" 2>&1
adb shell dumpsys audio > "%OUT%\audio.txt" 2>&1
adb shell dumpsys media.audio_flinger > "%OUT%\audio_flinger.txt" 2>&1
adb shell pm list packages -f > "%OUT%\packages.txt" 2>&1
adb shell ls -la /vendor/aptiv /vendor/aptiv/audio /vendor/lib /vendor/lib64 /vendor/bin > "%OUT%\aptiv_paths.txt" 2>&1
adb shell ps -A > "%OUT%\processes.txt" 2>&1
echo Готово. Отчёт: %OUT%
pause
