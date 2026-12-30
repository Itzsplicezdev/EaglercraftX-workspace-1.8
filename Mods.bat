@echo off
cd /d "%~dp0"
java hylex-tools/GenerateMods.java %*
pause