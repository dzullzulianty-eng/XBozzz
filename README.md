# XBozzz Shell

XBozzz Shell is an Android terminal project designed to grow into a full mobile development and Linux workspace.

## Current stage

Stage 1 provides:
- A dark terminal-style Android interface.
- A local Android shell command runner using the app process identity.
- A private working directory inside the app sandbox.
- Basic working-directory navigation, command output, clear and stop controls.
- Command execution on a background thread with a time limit.

Important: this first stage uses Android's built-in shell and system utilities. It is not yet a complete GNU/Linux distribution, and apt/pkg, Python, Git, SSH, or proot are not bundled in this stage.

## Planned modules

1. Terminal engine: PTY-backed interactive sessions, tabs, persistent sessions, ANSI/VT terminal rendering.
2. Linux runtime: ARM64 bootstrap and an unprivileged proot-based distribution.
3. Package manager: package search, install, update, remove, repository and storage controls.
4. Developer tools: Python, C/C++, Git, editors, build tools and language runtimes.
5. Remote tools: SSH/SFTP and secure connection profiles.
6. Device workspace: file manager, archive tools, system information, process and storage monitor.
7. Network diagnostics: Wi-Fi/IP/DNS inspection and authorized host/port diagnostics only.

## Build

Open this repository in Android Studio and build the app module, or run the manually dispatched GitHub Actions workflow named Android Debug APK.

Requirements:
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.7.3
- Gradle 8.9

## Safety and permissions

The initial app does not request root access or broad storage permissions. Shell commands run with the app's Android UID and are subject to Android sandbox restrictions. Network testing features, when added, are intended only for devices and systems the user owns or has permission to assess.

## Project status

This is an early development foundation, not a finished Termux replacement. Linux bootstrap, a real PTY terminal, package management and the additional modules remain future implementation work.

XBozzz Shell is an independent project and is not affiliated with the Termux project.
