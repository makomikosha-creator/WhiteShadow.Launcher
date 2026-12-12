@echo off
cd /d "%~dp0"
echo === WhiteShadow Launcher: build EXE ===
where python >nul 2>nul
if errorlevel 1 (
  echo Python 3.10+ not found. Install it from python.org and tick "Add python.exe to PATH".
  pause & exit /b 1
)
python -m pip install --upgrade pip
python -m pip install -r requirements.txt || goto :err
python -m PyInstaller --noconfirm --clean --onefile --windowed --name WhiteShadowLauncher --icon icon.ico --collect-all customtkinter --collect-all minecraft_launcher_lib --add-data "mods;mods" launcher.py || goto :err
echo.
echo DONE: dist\WhiteShadowLauncher.exe
pause
exit /b 0
:err
echo BUILD FAILED
pause
exit /b 1
