# Настройка PostgreSQL

1. Создайте пользователя и базу (в `psql` от администратора):

   ```sql
   CREATE USER warindustry WITH PASSWORD 'замените-на-свой-пароль';
   CREATE DATABASE warindustry OWNER warindustry;
   ```

2. В `plugins/WarIndustry/database.yml` укажите `type: POSTGRESQL`, хост, порт, базу и пользователя.
3. Пароль задайте переменной окружения `WARINDUSTRY_DB_PASSWORD` в скрипте запуска сервера
   (или полем `postgresql.password`).
4. Перезапустите сервер и выполните `/war admin db`.

Таблицы создаются миграциями Flyway автоматически. История миграций — в таблице
`warindustry_schema_history`.

Если PostgreSQL находится на другой машине, используйте `ssl-mode: require` или строже.

## Тест на настоящей базе

Используйте отдельную пустую базу:

```bash
export WARINDUSTRY_TEST_PG_DATABASE=warindustry_test
export WARINDUSTRY_TEST_PG_USER=warindustry
export WARINDUSTRY_TEST_PG_PASSWORD=ваш-пароль
./gradlew :war-database:test
```

Дополнительно: `WARINDUSTRY_TEST_PG_HOST`, `WARINDUSTRY_TEST_PG_PORT`.
