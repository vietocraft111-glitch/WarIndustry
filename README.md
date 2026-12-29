# WarIndustry

Плагин военной промышленности и государств для Paper 26.1.2 (сеттинг — 1990 год).

**Сейчас реализован этап 1 из 11** — см. [docs/STATUS.md](docs/STATUS.md).

## Сборка

Нужны JDK 25 (например, Eclipse Temurin) и интернет при первой сборке.

| Где | Команда |
|---|---|
| Windows | `scripts\build.bat` |
| Linux / macOS | `bash scripts/build.sh` |
| GitHub | загрузите проект в репозиторий: Actions соберёт JAR (артефакт `WarIndustry`) |

Результат: `build/libs/WarIndustry.jar`. Сборка запускает тесты и проверяет содержимое JAR.

## Установка

1. Сервер Paper 26.1.2 на Java 25.
2. Скопируйте `WarIndustry.jar` в `plugins/`.
3. Запустите сервер. В `plugins/WarIndustry/` появятся конфигурации и база `warindustry.db`.
4. В консоли должна быть строка `База данных готова`.

## Первый запуск

| Команда | Что делает | Право |
|---|---|---|
| `/war`, `/war help` | состояние и справка | `warindustry.use` (все) |
| `/war reload` | перечитывает конфигурацию | `warindustry.admin.reload` (OP) |
| `/war admin db` | тип БД, версия схемы, отклик | `warindustry.admin.diagnostics` (OP) |
| `/war admin diag` | диагностика | то же |
| `/war admin audit` | последние административные действия | то же |

`/war reload` применяет только `integrations.yml`. Изменения `config.yml` и `database.yml`
требуют перезапуска.

Предупреждение о ядерной интеграции при запуске — нормально, пока она не настроена.

## Настройка

- Рабочая база данных: [docs/POSTGRESQL.md](docs/POSTGRESQL.md)
- Внешний ядерный плагин: [docs/NUCLEAR_INTEGRATION.md](docs/NUCLEAR_INTEGRATION.md)
- Resource Pack и веб-панель ещё не созданы (этапы 7 и 10).
