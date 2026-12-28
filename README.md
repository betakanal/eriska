<p align="center"><a href="https://t.me/zewilar"><img src="https://img.shields.io/badge/Owner-%40zewilar-545a92?style=flat&labelColor=3c4279" alt="Owner %40zewilar"></a> <img src="https://img.shields.io/badge/Android-11%2B-5862c4?style=flat&labelColor=3c4279" alt="Android 11%2B"> <img src="https://img.shields.io/badge/UI-Material%203-545a92?style=flat&labelColor=3c4279" alt="UI Material%203"> <a href="https://github.com/betakanal/eriska/releases/latest"><img src="https://img.shields.io/github/v/release/betakanal/eriska?label=Release&color=5862c4&labelColor=3c4279" alt="Release"></a></p>

<p align="center"><img src="docs/intro.svg" width="288" alt="eriska"></p>

<p align="center"><picture><source media="(max-width: 600px) and (prefers-color-scheme: dark)" srcset="docs/ru-hero-mobile-dark.svg"><source media="(max-width: 600px)" srcset="docs/ru-hero-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="docs/ru-hero-dark.svg"><img src="docs/ru-hero-light.svg" width="840" alt="eriska · Android"></picture></p>

<p align="center"><a href="https://github.com/betakanal/eriska/releases/latest"><b>Скачать APK</b></a> · <a href="#install">Установка</a> · <a href="#update">Обновления</a> · <a href="https://t.me/zewilar">@zewilar</a> · <a href="README_EN.md">English</a></p>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/bots-dark.svg"><img src="docs/bots-light.svg" width="840" alt="lafix · ratko · heroku"></picture></p>

Запускай один из трёх юзерботов прямо на телефоне. eriska устанавливает Arch Linux через PRoot в своём хранилище. Root-доступ не нужен.

<a id="install"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/ru-install-dark.svg"><img src="docs/ru-install-light.svg" width="840" alt="install"></picture></p>

Нужны Android 11 или новее, 64-битный процессор ARM и от 4 ГБ свободного места.

1. Открой [последний релиз](https://github.com/betakanal/eriska/releases/latest) и установи файл `eriska-*.apk`.
2. Выбери юзербота и нажми **Установить**. Доступ ко всем файлам можно пропустить.
3. Если сервер пакетов недоступен, выбери другое зеркало и нажми **Повторить загрузку**.

<a id="login"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/ru-login-dark.svg"><img src="docs/ru-login-light.svg" width="840" alt="login"></picture></p>

Получи API ID и API Hash на [my.telegram.org](https://my.telegram.org). Для **lafix** откроется локальная страница входа. Для **ratko** и **heroku** следуй подсказкам в приложении.

После запуска можно свернуть eriska. Состояние сервиса видно в уведомлении. Android может ограничить работу в фоне.

<a id="terminal"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/ru-terminal-dark.svg"><img src="docs/ru-terminal-light.svg" width="840" alt="terminal"></picture></p>

**Терминал** открывает Bash в домашней папке Arch Linux (`/root`). Коснись экрана терминала, чтобы открыть два ряда клавиш. Доступны стрелки, Tab, Esc, Ctrl+C и масштаб текста. Закрытие терминала оставляет бота запущенным.

**Журнал запуска** показывает вывод процесса с момента старта. Проверь журнал перед отправкой другим людям.

<a id="update"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/ru-update-dark.svg"><img src="docs/ru-update-light.svg" width="840" alt="update"></picture></p>

При открытии eriska проверяет GitHub Releases. Если появилась новая подписанная сборка, нажми **Обновиться** и подтверди установку в Android. При необходимости разреши установку из этого источника. Если окно не открылось после обновления, запусти eriska вручную.

Не удаляй приложение перед обновлением. Удаление стирает локальную систему и данные входа.

<a id="build"></a>

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/ru-build-dark.svg"><img src="docs/ru-build-light.svg" width="840" alt="build"></picture></p>

Windows · PowerShell 7 · JDK 17 · Android SDK 35 и Build Tools 35.0.0 · Node.js · Python 3. Задай `JAVA_HOME` и `ANDROID_HOME`.

```powershell
npm ci
./build.ps1
```

[APK](https://github.com/betakanal/eriska/releases/latest) · [NOTICE](app/assets/NOTICE.txt) · [@zewilar](https://t.me/zewilar)

Для выпуска увеличь versionCode и versionName, сделай коммит в main и запусти ./publish.ps1 -Notes 'Что изменилось'. Нужны GH_TOKEN и ERISKA_SIGN_DIR с исходным ключом подписи. Храни их вне репозитория.
