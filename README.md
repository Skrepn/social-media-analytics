# Аналитика аккаунтов и сообществ

Учебный проект по теме «Работа сервиса аналитики социальных сетей» (учебная практика, РТУ МИРЭА, 2026).

Программа читает выгруженные публикации и снимки числа подписчиков, приводит записи ВКонтакте и Телеграма к одному виду, убирает повторы и для каждой страницы считает:

- ER, ER view, ERR, LR и TR;
- прирост и спад подписчиков за период;
- три лучшие публикации;
- лучшее время выхода публикаций.

Задача решена два раза: процедурно на Python и объектно-ориентированно на Java. На одних и тех же данных обе версии выдают одинаковый результат, это проверяют тесты. Данные хранятся в базе PostgreSQL, физическая модель лежит в папке `db`.

## Структура

```
social_analytics/            процедурная версия на Python
  analytics.py
  data/
    posts.json               тестовые публикации (31 запись, одна повторяется)
    followers.json           снимки числа подписчиков за октябрь 2026
  tests/
    test_analytics.py        тесты pytest
    expected_output.txt      эталонный вывод для обеих версий
social_analytics_java/       объектно-ориентированная версия на Java
  src/analytics/             классы программы
  test/analytics/            тесты JUnit 5
  lib/                       Gson и JUnit
db/                          база данных PostgreSQL
  create_db.sql              роль и база (выполняется под postgres)
  schema.sql                 таблицы, ключи, индексы, представление
  seed.sql                   справочники и демонстрационный проект
  load_data.py               загрузка тестовых данных в базу
  connection.env.example     пример параметров подключения
docs/                        схемы: IDEF0, модели данных, блок-схемы, UML
pyproject.toml               настройки pytest, coverage и pylint
requirements-dev.txt         пакеты для тестов и базы
```

## Запуск версии на Python

Нужен Python 3.10 или новее, для самой программы сторонние пакеты не нужны.

```
cd social_analytics
python analytics.py
```

## Запуск версии на Java

Нужна Java 11 или новее. Java-версия берет данные из папки `social_analytics/data`.

```
cd social_analytics_java
javac -encoding UTF-8 -cp lib/gson-2.11.0.jar -d out src/analytics/*.java
java -cp "out;lib/gson-2.11.0.jar" analytics.Main
```

В Linux и macOS в параметре `-cp` вместо `;` ставится `:`.

## Тесты и проверка качества

```
pip install -r requirements-dev.txt
python -m pytest -v
python -m pytest --cov
python -m pylint social_analytics/analytics.py db/load_data.py
```

Тесты Java:

```
cd social_analytics_java
javac -encoding UTF-8 -Xlint:all -cp "lib/gson-2.11.0.jar;lib/junit-platform-console-standalone-1.11.4.jar" -d out src/analytics/*.java test/analytics/*.java
java -jar lib/junit-platform-console-standalone-1.11.4.jar execute --include-engine=junit-jupiter --details=tree -cp "out;lib/gson-2.11.0.jar" --select-package analytics
```

При каждой отправке на GitHub те же проверки запускаются автоматически (`.github/workflows/tests.yml`).

## База данных

1. Под пользователем postgres выполнить `db/create_db.sql`.
2. Задать параметры подключения как в `db/connection.env.example` (переменные PGHOST, PGPORT, PGDATABASE, PGUSER, PGPASSWORD).
3. Создать таблицы и загрузить данные:

```
psql -f db/schema.sql
psql -f db/seed.sql
python db/load_data.py
psql -c "SELECT * FROM page_metrics"
```

Повторный запуск `load_data.py` ничего не дублирует: повторы отсекает уникальный ключ (страница, номер записи). Представление `page_metrics` считает показатели прямо в базе, они совпадают с выводом программы.

## Пример вывода

```
Загружено публикаций: 31, удалено повторов: 1

Страница cafe_vk: подписчики 5000 -> 5204 (прирост +210, спад -6)
  Публикаций: 16, ER = 1.31 %, ER view = 3.34 %, ERR = 2.64 %
  LR = 1.10 %, TR = 0.153 %
  Лучшие публикации: №100 (1.92 %), №111 (1.90 %), №112 (1.77 %)
  Лучшее время: вт 9:00, средний ER 1.34 % (2 публ.)

Страница rival_tg: подписчики 3800 -> 3883 (прирост +99, спад -16)
  Публикаций: 14, ER = 1.55 %, ER view = 3.23 %, ERR = нет данных
  LR = 1.32 %, TR = 0.105 %
  Лучшие публикации: №501 (2.50 %), №504 (2.14 %), №510 (2.11 %)
  Лучшее время: вс 20:00, средний ER 2.02 % (2 публ.)
```
