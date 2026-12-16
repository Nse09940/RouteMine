# RouteMine на трёх устройствах

**Mac запускает сервер. На Windows работает диспетчер. На Android работает курьер.** Оба клиента обращаются по Wi-Fi к одному и тому же адресу Mac. Заказы, пользователи и смены хранятся на сервере.

[Подготовка Windows](#windows) · [Телефон](#android) · [Сервер на Mac](#mac) · [Репетиция](#rehearsal) · [Если что-то сломалось](#help) · [Обновить ZIP и APK](#export)

```text
Windows · RouteMine Desktop ──┐
                              ├── http://192.168.1.42:8080 ── Mac · Operations
Android · RouteMine debug ────┘                               ├── Routing
                                                              └── Tracking
```

`192.168.1.42` здесь и ниже — пример. Подставь реальный IPv4 Mac. Все команды для Mac начинаются в корне `RouteMine/`, где лежат `compose.yaml` и `client/`. Команды для Windows выполняй в PowerShell.

> **До защиты.** По условию лабораторной для macOS предусмотрена iOS. Текущие цели проекта — Android и Desktop. Согласуй с преподавателем показ Windows как второй платформы. Для оценки отдельно уточни коэффициент. Сервер в локальной сети работает на твоём Mac.

## Что сделать заранее

| Устройство | Подготовка | Как убедиться, что готово |
| --- | --- | --- |
| Mac | Поднять Docker Compose в доверенной сети. Сохранить реквизиты тестового диспетчера. | Запрос к `/v3/api-docs` по Wi-Fi-адресу возвращает 200. |
| Windows | Перенести `dist/RouteMine-source.zip`, один раз собрать клиент с интернетом. | Открыть окно, закрыть его и запустить повторно без загрузки зависимостей. |
| Android | Установить `dist/RouteMine-debug.apk`. | Открыть приложение, войти под созданным на Windows курьером, открыть смену. |

**В день защиты** включи ту же сеть, проверь IP Mac, запусти [сервер](#mac) без пересборки. Открой подготовленный Desktop и APK. Заново укажи адрес Mac после перезапуска клиентов. Пройди [проверку связи](#rehearsal). Приготовь зарядки и оставь Mac с открытой крышкой.

Архив и APK — локальные файлы на Mac. Они исключены из Git. Если их ещё нет или код изменился, [собери свежие копии](#export). В ZIP есть исходники обеих сборок, тесты, инструкции и скриншоты. Данные PostgreSQL, пароли и история Git остаются на Mac.

<a id="windows"></a>

## 1. Windows — подготовить Desktop

### Распаковать и проверить JDK

Перенеси ZIP на флешке в «Загрузки» на Windows. Для примера используется стандартная папка `Downloads`. Если она перенесена, укажи фактический путь. Распакуй в пустую папку. Для следующей версии бери новую папку, чтобы старые файлы не смешались с новыми.

```powershell
$project = Join-Path $HOME 'RouteMine'
Expand-Archive -LiteralPath "$HOME\Downloads\RouteMine-source.zip" -DestinationPath $project
Set-Location "$project\client"
Test-Path .\gradlew.bat
Test-Path .\gradle\wrapper\gradle-wrapper.jar
java -version
javac -version
```

Ожидаются два `True` и версия 21 у обеих команд Java. Нужен **полный JDK 21**. Если его нет, установи через WinGet и открой новое окно PowerShell.

```powershell
winget install --id Microsoft.OpenJDK.21 --exact
```

Если WinGet недоступен, используй установщик JDK 21 для Windows от Microsoft или Eclipse Temurin. Для обычного ноутбука Intel/AMD выбери x64. Включи настройку `PATH` и `JAVA_HOME` при установке.

### Первый запуск с интернетом

```powershell
Set-Location "$HOME\RouteMine\client"
.\gradlew.bat --version
.\gradlew.bat :mobile:run
```

Убедись, что в `--version` Gradle использует Java 21. Откроется окно RouteMine. Не закрывай PowerShell во время работы. Первую загрузку Gradle, плагинов и библиотек выполни дома. Для открытия окна сервер пока не нужен.

В проекте **два Gradle Wrapper**. Внешний собирает сервер, для Desktop нужен именно `client\gradlew.bat`. Gradle отдельно устанавливать не требуется. На Windows ты запускаешь только JVM-цель. Docker, PostgreSQL, Kafka, Android-эмулятор и сборка APK здесь не нужны.

### Запуск в аудитории

Закрой первое окно RouteMine. Пока есть интернет, собери папку приложения **на Windows**. В ней будут исполняемый файл, библиотеки и собственная среда Java.

```powershell
Set-Location "$HOME\RouteMine\client"
.\gradlew.bat :mobile:createDistributable
.\mobile\build\compose\binaries\main\app\RouteMine\RouteMine.exe
```

Чтобы очистка сборки не удалила готовое приложение, скопируй папку `main\app\RouteMine` целиком в другое место. Внутри оставь `RouteMine.exe`, `app` и `runtime` вместе. Создай ярлык на скопированный EXE. Mac-сборка `.app` предназначена только для macOS.

**Запасной способ.** После первого успешного `:mobile:run` можно запустить Gradle без интернета. Используй тот же ноутбук, профиль пользователя и JDK.

```powershell
Set-Location "$HOME\RouteMine\client"
.\gradlew.bat --offline :mobile:run
```

Здесь `--offline` относится к скачиванию зависимостей Gradle. Для входа и работы с заказами нужна связь с Mac.

<a id="android"></a>

## 2. Android — установить клиент на телефон

Нужен Android 8.0 (API 26) или новее. Используй свой **debug APK**. В нём разрешён обычный HTTP для локальной демонстрации. В основном манифесте HTTP отключён.

**Вариант с файлом.** Перенеси `RouteMine-debug.apk` на телефон, открой в файловом менеджере и установи. Если система попросит, разреши установку из этого источника только на время установки. После установки верни ограничение.

**Вариант с USB на Mac.** Включи отладку по USB на своём телефоне, подключи кабелем с передачей данных, разблокируй экран и подтверди доверие к этому Mac. В командах ниже указан стандартный путь к Android SDK на Mac.

```bash
ADB="$HOME/Library/Android/sdk/platform-tools/adb"
"$ADB" devices -l
"$ADB" -d install -r dist/RouteMine-debug.apk
"$ADB" -d shell am start -n com.routemine.android/.MainActivity
```

Должен быть один физический USB-телефон в состоянии `device`. При нескольких телефонах замени `-d` на `-s СЕРИЙНЫЙ_НОМЕР` из списка. Ожидается `Success`. Можно отсоединить кабель и выключить отладку. На Android 17 и новее при входе разреши доступ к локальной сети, если появится запрос.

<a id="mac"></a>

## 3. Mac — запустить один сервер

### Сеть и Docker

Подключи все три устройства к одной **доверенной частной сети** с разрешённым обменом между устройствами. Гостевой Wi-Fi может изолировать клиентов. По HTTP логин, пароль и токен передаются без шифрования. Используй только демонстрационные данные и отдельные пароли. Не пробрасывай порт на роутере в интернет.

На этом Mac есть профиль Colima `routemine`. Если он остановлен, запусти его в Terminal.

```bash
cd "$HOME/Documents/ChatGPT/kotlin/RouteMine"
colima start routemine --activate=false --network-host-addresses
export DOCKER_CONTEXT=colima-routemine
docker info --format '{{.ServerVersion}}'
docker compose version
```

Флаг `--network-host-addresses` позволяет Colima пересылать порт на конкретный IP Mac. Для нового терминала заново задай `DOCKER_CONTEXT` и перейди в корень проекта. Если используешь Docker Desktop, запусти его с контекстом Docker Desktop и пропусти команды Colima и `export DOCKER_CONTEXT`.

### Настройки и адрес

При первом запуске создай локальный `.env`. Команда сохраняет имеющийся файл.

```bash
test -f .env || (umask 077 && cp .env.example .env)
nano .env
```

Замени значения из образца. Заполни `DB_PASSWORD` и `TRACKING_DB_PASSWORD` разными паролями, `JWT_SECRET` случайной строкой не короче 32 байт. Укажи `BOOTSTRAP_DISPATCHER_USERNAME` и `BOOTSTRAP_DISPATCHER_PASSWORD` для первого входа на Windows. Сохрани файл через Ctrl+O, Enter, Ctrl+X. Не показывай его на проекторе. Для существующей базы сохрани прежние значения. Изменение пароля в `.env` не меняет пароль уже созданного диспетчера.

Узнай имя интерфейса Wi-Fi в строке `Device` под `Hardware Port: Wi-Fi`. Обычно это `en0`. При необходимости подставь своё имя во вторую команду.

```bash
networksetup -listallhardwareports
ipconfig getifaddr en0
```

Подставь полученный IPv4 в `HTTP_BIND`. Значения действуют в этом окне Terminal и имеют приоритет над `.env`. Для показа долгой операции задай таймаут расчёта 5 секунд. Штатное значение проекта — 1,5 секунды.

```bash
export HTTP_BIND=192.168.1.42
export HTTP_PORT=8080
export GRPC_TIMEOUT_MS=5000
docker compose config --quiet
docker compose up --build --wait
docker compose ps
docker compose port operations 8080
curl -fsS -o /dev/null -w 'HTTP %{http_code}\n' "http://$HTTP_BIND:$HTTP_PORT/v3/api-docs"
```

Ожидай шесть работающих контейнеров и `HTTP 200`. Наружу опубликован только порт Operations. Проверяй именно IP Wi-Fi. При привязке к одному IP обращение к `localhost` может быть недоступно.

**При повторном старте без изменений кода** выполни те же настройки контекста и `export` для текущего IP. Вместо сборки выполни `docker compose up -d --wait --no-build`. При новом адресе Compose пересоздаст Operations с новой привязкой. Проверь `docker compose port operations 8080` и `curl` повторно. Если порт занят, установи `HTTP_PORT=18080` через `export` и замени внешний порт на обоих клиентах. Внутренний порт Operations остаётся 8080.

<a id="rehearsal"></a>

## 4. Проверка связи и репетиция

1. **Windows.** Проверь доступность API до ввода пароля. Подставь тот же адрес, что на Mac.

   ```powershell
   $server = 'http://192.168.1.42:8080'
   (Invoke-WebRequest -UseBasicParsing -Uri "$server/v3/api-docs" -TimeoutSec 5).StatusCode
   ```

   Ожидается `200`. На **телефоне** открой тот же `http://192.168.1.42:8080/v3/api-docs` в браузере. Должен появиться JSON с описанием API.

2. **Оба клиента.** На входе нажми «Подключение к серверу» и в поле «Адрес сервера» вставь только `http://192.168.1.42:8080`. Клиент сам подставляет `/api/v1`. На Windows `localhost` указывает на Windows. На Android `10.0.2.2` предназначен для эмулятора. После полного перезапуска приложения проверь адрес снова.
3. **Windows.** Войди под начальным диспетчером. В «Курьерах» создай курьера с уникальным логином, паролем от 8 символов и лимитом `10000` г.
4. **Телефон.** Войди как этот курьер, открой смену. На Windows обнови список курьеров. Статус «На смене» подтверждает, что устройства работают с общей базой.
5. **Оба устройства.** Для короткого показа пройди [сценарии 3–5](../USE_CASES.md) с одним заказом. На Windows создай заказ и назначь маршрут, на телефоне выполни доставку. После действий на другом устройстве нажимай «Обновить». Для полной проверки пройди все десять сценариев.

### Долгая операция с ошибкой

На своём тестовом стенде заполни форму расчёта на Windows. В том же терминале Mac выполни `docker compose pause routing`. Нажми «Рассчитать маршрут», дождись сообщения об ошибке и покажи сохранённый выбор. Сразу выполни `docker compose unpause routing`, даже если показ прервался. Нажми «Повторить расчёт». Появится черновик. Подтверди назначение и обнови смену на телефоне.

### После демонстрации

Если приостанавливал сервис, сначала возобнови его. Для остановки стенда используй тот же каталог и контекст Docker.

```bash
docker compose down
unset HTTP_BIND HTTP_PORT GRPC_TIMEOUT_MS
```

Команда сохраняет именованные тома с данными. Флаг `-v` удаляет их. Если для демонстрации запускал отдельный профиль Colima, его можно остановить командой `colima stop routemine`.

<a id="help"></a>

## Если что-то пошло не так

| Симптом | Что проверить первым |
| --- | --- |
| На Mac `Cannot connect to the Docker daemon` | Проверь `colima status routemine` и `docker context ls`. В текущем окне выбери правильный `DOCKER_CONTEXT`. |
| `Cannot assign requested address` или Mac не отвечает по Wi-Fi | Сверь IPv4 интерфейса с `HTTP_BIND`. После смены сети перезапусти выделенный профиль Colima с `--network-host-addresses` и снова подними Compose. |
| На Mac 200, на обоих клиентах таймаут | Проверь опубликованный IP. Если там `127.0.0.1`, задай `HTTP_BIND` и повтори запуск Compose. Проверь изоляцию Wi-Fi, VPN и входящие соединения Docker или Colima в брандмауэре Mac. Разрешай доступ только в доверенной сети. |
| На телефоне браузер работает, приложение выдаёт ошибку | Проверь адрес в форме, разрешение локальной сети и установку именно debug APK. |
| Windows сообщает об ошибке Java | Проверь `Get-Command java`, `$env:JAVA_HOME` и `.\gradlew.bat --version`. Для текущего окна укажи `$env:JAVA_HOME` равным каталогу JDK 21, содержащему `bin\java.exe`. |
| Gradle не видит SDK | Запускай `:mobile:run` из `client`. Если среда всё равно запрашивает SDK, установи через Android Studio SDK Platform 37.1 и Platform Tools. Для стандартного пути задай `$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"`. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Старая установка подписана другим ключом. Используй APK с прежней подписью. Удаление прежнего приложения сотрёт его локальные данные. |
| Вход отклонён, хотя API доступен | Проверь учётную запись в этой базе. Диспетчер создаётся при первом запуске, курьера создаёт диспетчер. |
| Курьер не видит маршрут | Проверь открытую смену, выбранного курьера, подтверждение назначения и обнови «Мою смену». Черновик видит диспетчер. |

<a id="export"></a>

## Приложение. Обновить комплект после правок на Mac

**Исходники для Windows.** Выполни в корне Git-репозитория `RouteMine`. Нужны Git и Python 3. Сначала посмотри `git status`, чтобы случайные личные файлы не попали в копию. Список включает новые файлы клиента. Обычный `git archive HEAD` пропустил бы незакоммиченные правки.

```bash
git status --short --untracked-files=all
mkdir -p dist
python3 - <<'PY'
from pathlib import Path
from subprocess import check_output
from zipfile import ZipFile, ZIP_DEFLATED

def files(flags):
    raw = check_output(["git", "ls-files", "-z", "--exclude-standard", flags])
    return {Path(name) for name in raw.decode().split("\0") if name}

paths = files("-co") - files("-ci")
with ZipFile("dist/RouteMine-source.zip", "w", ZIP_DEFLATED) as archive:
    for path in sorted(paths):
        if path.is_file() and not path.is_symlink() and ".git" not in path.parts:
            archive.write(path)
PY
unzip -tq dist/RouteMine-source.zip
```

**APK для телефона.** Нужны JDK 21 и Android SDK с платформой 37.1. Команды обновляют только локальный комплект в `dist/`.

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export ANDROID_HOME="$HOME/Library/Android/sdk"
mkdir -p dist
(cd client && ./gradlew :androidApp:assembleDebug) &&
  cp client/androidApp/build/outputs/apk/debug/androidApp-debug.apk dist/RouteMine-debug.apk
```

[Вернуться к README](../README.md) · [Сценарии](../USE_CASES.md)
