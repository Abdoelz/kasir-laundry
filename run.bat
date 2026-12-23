@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist out mkdir out
echo Mengompilasi aplikasi Kasir Laundry (FlatLaf + MySQL JDBC)...
javac -encoding UTF-8 -cp "lib/*" -d out ^
  src/id/laundry/model/*.java ^
  src/id/laundry/util/*.java ^
  src/id/laundry/storage/*.java ^
  src/id/laundry/service/*.java ^
  src/id/laundry/ui/*.java ^
  src/id/laundry/Main.java

if errorlevel 1 (
  echo Gagal compile. Pastikan JDK sudah terpasang dan ada di PATH.
  pause
  exit /b 1
)

echo Menjalankan Kasir Laundry...
java -cp "out;lib/*" id.laundry.Main "%~dp0"
