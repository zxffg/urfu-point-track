# Point track
Консольное Java-приложение для ведения академической успеваемости потока по предмету ООП.
Проект создан в рамках учебного задания. Предназначен для учета количества сданных задач и просмотра набранных баллов.

1. [Настройка переменных окружения](#настройка-переменных-окружения-и-форматирования-таблицы-readme-ext)
2. [Деплой](#деплой)

---

## Настройка переменных окружения и форматирования таблицы (README ext.)
1. [Сборка](#сборка)           
2. [Настройка API](#настройка-api)        
3. [Переменные окружения](#переменные-окружения) 
4. [Telegram: токен и админы](#telegram-токен-и-админы)


![](src/main/resources/3-task-structure.png)

### Сборка
1. Проверьте, что у вас JDK 26
2. `git clone https://github.com/zxffg/urfu-point-track`
3. `mvn compile` или используйте IDE IntelliJ
4. Настройте переменные окружения (см. раздел ниже) до запуска, иначе программа завершится с сообщением о недостающих переменных
5. Запустите класс `Main`

### Настройка API

1. Создай проект в [Google Cloud Console](https://console.cloud.google.com)
2. Включи Google Sheets API: в меню APIs & Services → Library, найди "Google Sheets API", нажми Enable
3. Создай Service Account: Credentials → Create Credentials → Service Account
4. Открой созданный Service Account → вкладка Keys → Add Key → Create new key → выбери JSON. Файл скачается автоматически (**обязательно добавь его в `.gitignore`, это фактически пароль**)
5. Открой нужную Google таблицу → кнопка "Настройки доступа" / Share → вставь email Service Account (вида `xxx@yyy.iam.gserviceaccount.com`, виден в настройках Service Account) → дай права "Редактор"

Без шага 5 API будет отвечать 403 Forbidden, даже если всё остальное настроено верно.

### Переменные окружения

Приложению нужны две переменные окружения:

| Переменная | Значение |
|---|---|
| `SHEETS_CREDENTIALS_PATH` | Полный путь до скачанного JSON-ключа Service Account |
| `SHEETS_SPREADSHEET_ID` | ID таблицы из её URL: `docs.google.com/spreadsheets/d/ВОТ_ЭТОТ_КУСОК/edit` |

**Через IntelliJ:** Run → Edit Configurations → выбери конфигурацию запуска `Main` → поле Environment variables → добавь обе переменные через точку с запятой:

```
SHEETS_CREDENTIALS_PATH=/полный/путь/до/credentials.json;SHEETS_SPREADSHEET_ID=твой_id_таблицы
```

**Через терминал (действует только на текущую сессию):**

```bash
export SHEETS_CREDENTIALS_PATH=/полный/путь/до/credentials.json
export SHEETS_SPREADSHEET_ID=твой_id_таблицы
```

Если переменные не заданы, программа выводит сообщение об этом и завершает работу, не пытаясь подключиться к API.

Названия всех диапазонов, листов и ячеек обьявлено в [`SheetLayout`](src/main/java/sheets/SheetLayout.java). Настроить вывод и взаимодействие с таблицей можно полностью через этот файл.

### Telegram: токен и админы

1. Создай бота у [@BotFather](https://t.me/BotFather) командой `/newbot` и скопируй токен.
2. Задай переменные окружения:

| Переменная | Значение |
|---|---|
| `TELEGRAM_BOT_TOKEN` | токен от BotFather |
| `TELEGRAM_ADMIN_IDS` | числовые Telegram ID админов через запятую, например `123456,789012` |

Свой ID можно узнать у [@userinfobot](https://t.me/userinfobot). Без `TELEGRAM_ADMIN_IDS` админ-команды (`/group`, `/recalculate`, `/add_submission`, `/delete_submission`) недоступны.

IntelliJ: Run → Edit Configurations → Environment variables:

```text
TELEGRAM_BOT_TOKEN=123456:AA...;TELEGRAM_ADMIN_IDS=123456,789012
```

Все константы, что отвечают за баллы, состав команды, парсинг дат находятся в пакете [`config/AppConfig`](src/main/java/config/AppConfig.java) (по аналогии с [`SheetLayout`](src/main/java/sheets/SheetLayout.java)).

---

## Деплой

Деплой выполняется через [Dockerfile](./Dockerfile) на платформе [Render](https://render.com/) (бесплатный тариф **Web Service** - подключается к GitHub-репозиторию и автоматически собирает образ).

### Настройка Render

1. Создай новый **Web Service** на Render и подключи репозиторий.
2. В разделе **Environment → Secret Files** добавь файл `credentials.json` (ключ Service Account для Google Sheets). Render сохранит его по пути `/etc/secrets/credentials.json`.
3. В разделе **Environment → Environment Variables** задай переменные:

| Переменная | Значение |
|---|---|
| `RUN_MODE` | `TELEGRAM_BOT` (отключает интерактивное консольное меню при старте) |
| `TELEGRAM_BOT_TOKEN` | Токен бота от `@BotFather` |
| `TELEGRAM_ADMIN_IDS` | Telegram ID админов через запятую |
| `SHEETS_SPREADSHEET_ID` | ID Google-таблицы |
| `SHEETS_CREDENTIALS_PATH` | `/etc/secrets/credentials.json` |

4. Переменную `PORT` Render подставляет автоматически (если она не задана локально, приложение использует порт `10000`).

### Особенности и ограничения бесплатного тарифа

* **Память (`512 МБ RAM`):** в [Dockerfile](./Dockerfile) для JVM задано ограничение кучи `-Xmx300m`, чтобы приложение гарантированно укладывалось в лимит контейнера
* **Keep-alive HTTP-сервер:** бот работает через Telegram Long Polling и сам по себе не требует входящих подключений, однако Render **Web Service** требует, чтобы сервис слушал `$PORT`, и усыпляет контейнер через 15 минут без входящих HTTP-запросов (а *Background Worker* доступен только на платных тарифах). Поэтому в [`Main`](src/main/java/Main.java) вместе с ботом поднимается лёгкий встроенный `HttpServer`, который отвечает `200 Ok` на `GET /`

### Пинг-воркер
Чтобы бот не засыпал, для регулярных запросов рекомендуется использовать онлайн воркер:
1. Зарегистрируйся на [cron-job.org](https://cron-job.org/)
2. Нажми **Create cronjob**
3. Заполни основные поля:
    * **Title:** любое название (например, `urfu-point-track`).
    * **URL:** адрес твоего сервиса на Render (например, `https://urfu-point-track.onrender.com/`).
    * **Execution schedule:** выбери **Every 10 minutes** (или **Every 5 minutes**).
    * **Request method (вкладка Advanced):** убедись, что стоит `GET` (выбран по умолчанию).
4. Сохрани задачу - сервис будет опрашивать `/` по расписанию и не даст Render усыпить контейнер.
