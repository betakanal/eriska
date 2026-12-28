<p align="center"><a href="https://t.me/zewilar"><img src="https://img.shields.io/badge/Owner-%40zewilar-545a92?style=flat&labelColor=3c4279" alt="Owner %40zewilar"></a> <img src="https://img.shields.io/badge/Android-11%2B-5862c4?style=flat&labelColor=3c4279" alt="Android 11%2B"> <img src="https://img.shields.io/badge/UI-Material%203-545a92?style=flat&labelColor=3c4279" alt="UI Material%203"> <a href="https://github.com/betakanal/eriska/releases/latest"><img src="https://img.shields.io/github/v/release/betakanal/eriska?label=Release&color=5862c4&labelColor=3c4279" alt="Release"></a></p>

<p align="center"><img src="docs/intro.svg" width="288" alt="eriska"></p>

<p align="center"><picture><source media="(max-width: 600px) and (prefers-color-scheme: dark)" srcset="docs/en-hero-mobile-dark.svg"><source media="(max-width: 600px)" srcset="docs/en-hero-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="docs/en-hero-dark.svg"><img src="docs/en-hero-light.svg" width="840" alt="eriska · Android"></picture></p>

<p align="center"><a href="https://github.com/betakanal/eriska/releases/latest"><b>Download APK</b></a> · <a href="#install">Installation</a> · <a href="#update">Updates</a> · <a href="https://t.me/zewilar">@zewilar</a> · <a href="README.md">Русский</a></p>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/bots-dark.svg"><img src="docs/bots-light.svg" width="840" alt="lafix · ratko · heroku"></picture></p>

Run one Telegram userbot directly on your phone. eriska installs Arch Linux in private app storage with PRoot. No root access required.

<a id="install"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/en-install-dark.svg"><img src="docs/en-install-light.svg" width="840" alt="install"></picture></p>

Use Android 11 or later on a 64-bit ARM device with at least 4 GB free.

1. Install the APK from [Releases](https://github.com/betakanal/eriska/releases/latest).
2. Pick a userbot and tap **Install**. All-files access is optional.
3. If a package server fails, choose another mirror and retry.

<a id="login"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/en-login-dark.svg"><img src="docs/en-login-light.svg" width="840" alt="login"></picture></p>

Get your API ID and API Hash from [my.telegram.org](https://my.telegram.org). **lafix** uses a local browser page. **ratko** and **heroku** use in-app prompts. Android may limit the foreground service.

<a id="terminal"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/en-terminal-dark.svg"><img src="docs/en-terminal-light.svg" width="840" alt="terminal"></picture></p>

**Terminal** opens Bash in the Arch Linux home directory (`/root`). Tap the terminal for two rows of keys. Use arrows, Tab, Esc, Ctrl+C and text zoom. Closing the terminal keeps the bot running. **Startup log** shows process output. Review logs before sharing.

<a id="update"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/en-update-dark.svg"><img src="docs/en-update-light.svg" width="840" alt="update"></picture></p>

Open eriska to check GitHub Releases. Tap **Update** and approve the signed APK in Android. Reopen eriska if needed. Do not uninstall first. Uninstalling removes local data.

<a id="build"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/en-build-dark.svg"><img src="docs/en-build-light.svg" width="840" alt="build"></picture></p>

Windows · PowerShell 7 · JDK 17 · Android SDK 35 and Build Tools 35.0.0 · Node.js · Python 3. Set `JAVA_HOME` and `ANDROID_HOME`.

```powershell
npm ci
./build.ps1
```

[APK](https://github.com/betakanal/eriska/releases/latest) · [NOTICE](app/assets/NOTICE.txt) · [@zewilar](https://t.me/zewilar)
