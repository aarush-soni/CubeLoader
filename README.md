# CubeLoader

A launcher and manager for Minecraft (Bedrock Edition) on Android.
It uses the Minecraft you already have installed. It does not contain or download the game.

## Features
- Landscape layout with side navigation and an opening animation
- Detects the installed Minecraft and shows its version, one-tap launch
- Library: add .mcworld / .mcpack / .mcaddon / .mctemplate files, filter by type, see real world and pack names
- Import files into Minecraft, save copies anywhere (export), delete with confirmation
- Game info: device and Minecraft details with a copyable report
- Clone lab (beta): checks whether Minecraft can run inside CubeLoader
- In-app update check: compares with the latest GitHub release, asks before downloading

## Build
Push a version tag (see `release.sh`). GitHub Actions builds the APK and publishes a Release.
For signed builds that update cleanly, follow `SIGNING.md` once.

## Disclaimer
NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
