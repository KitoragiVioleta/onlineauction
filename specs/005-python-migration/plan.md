# Implementation Plan: Python Migration for Online Auction

**Branch**: `individual` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Migration specification for the Java online-auction application.

## Summary

Перенести поведінку Java-застосунку в Python-пакет `onlineauction`, зберігши
межі MVC, наявні доменні класи й HTTP-контракт. Локальний Flask-сервер
працюватиме на `localhost:8080`, використовуватиме SQLite через стандартний
`sqlite3`, ручне зв'язування `typing.Protocol` у `main.py` та віртуальне
середовище `venv`. Під час реалізації Java-джерела будуть переміщені до
`legacy-java/` без зміни вмісту; їхні статичні файли будуть скопійовані
незмінними в `onlineauction/static/`. Спочатку фіксуються рішення в
`research.md`, далі — модель даних, HTTP-контракт і quickstart для перевірки.
Після реалізації буде звірено кореневий `README.md`, оновлено визначені UML-
діаграми та створено `docs/crc.md`; `docs/crc.xlsx` і `docs/usecase.puml`
залишаться незмінними.

## Technical Context

**Language/Version**: Python 3.15.3 (стабільний випуск станом на 2026-12-14)

**Primary Dependencies**: Flask 3.1.3; pytest 9.2.0. Стандартна бібліотека:
`sqlite3`, `decimal`, `json`, `typing.Protocol`, `venv`.

**Storage**: SQLite у `data/onlineauction.db`; поточна схема `bids` з
`amount TEXT`, ISO-часом у `submitted_at` та порядком читання за `row_id`.

**Testing**: `python -m pytest`; тести сховища використовують тимчасову або
in-memory SQLite, не постійну базу застосунку.

**Target Platform**: локальний запуск через Python; команди та інструкції
quickstart орієнтовані на PowerShell у Windows. Сервер доступний лише через
`localhost:8080`.

**Project Type**: локальний вебзастосунок з одним Python-пакетом, SQLite та
статичними ресурсами сторінки.

**Performance Goals**: у специфікації не визначені; нові цілі продуктивності
не вводяться.

**Constraints**: зберегти поведінку Java-коду, повідомлення, маршрути й назви
класів; не додавати бібліотеки поза конституційним стеком, нові класи
застосунку, таблиці, маршрути чи правила перевірки. Legacy-код і три статичні
ресурси не змінювати. Одноразове перенесення старої бази не реалізовувати в
коді застосунку.

**Scale/Scope**: локальний навчальний застосунок з наявним лотом і
функціональністю задач 001–004; масштабування чи багатокористувацьке
розгортання не задані.

## Constitution Check

**Перед Phase 0**: PASS. **Після Phase 1**: PASS.

| Принцип / обмеження | Перевірка плану |
|---|---|
| I. Мінімальна складність | Один пакет і наявні класи; жодних непотрібних шарів чи залежностей. |
| II. Єдина відповідальність | Модель, контролер, вигляд і Flask-адаптер залишаються розділеними; SQL лише в сервісі SQLite. |
| III. Симуляція зовнішніх операцій | Зовнішні виклики не додаються; локальний вебсервер та симуляція еквайрингу зберігаються. |
| IV. Python і локальна база | Python 3.15.3, `venv`, `pip`, `requirements.txt`, Flask, pytest і стандартний `sqlite3`. |
| V. Впровадження залежностей | `typing.Protocol` вручну зв'язуються в `main.py`; об'єкти отримують залежності через конструктори. |
| VI. Ідентифікатори й пояснення | Python-ідентифікатори англійською, нова документація українською. |
| VII. Текстові UML | Оновлюються лише визначені текстові діаграми зі збереженням нотації. |
| VIII. Україномовна специфікація | Нові планові артефакти та документація українською. |
| IX. MVC | Модель не залежить від HTTP; вигляд формує статус і JSON; контролер без SQL та Flask. |
| X. Межа вебфреймворку | Flask використовується лише в `FlaskWebServer`; протокол зв'язується в `main.py`. |
| XI. Вебклієнт | HTML/CSS/JS не змінюються; правила й обробка ставок лишаються на сервері. |
| XII. Запуск вебінтерфейсу | Запуск одразу підіймає локальний сервер на порту 8080. |
| Додаткові обмеження | Java-код лише для читання; нових класів, схем, маршрутів і правил немає; DI-бібліотек немає. |

Порушень, що потребують винятку або запису в Complexity Tracking, немає.
Вимірювані нефункціональні цілі не визначені специфікацією й не є блокером
для локальної міграції.

## Project Structure

### Documentation (this feature)

```text
specs/005-python-migration/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── http-api.md
```

### Source Code (repository root)

```text
legacy-java/
├── pom.xml
└── src/                         # Java tree moved byte-for-byte; read-only

onlineauction/
├── __init__.py
├── main.py                      # composition root and startup
├── acquiring_service.py
├── auction.py
├── auction_participant.py
├── auction_status.py
├── bid.py
├── bid_operation_result.py
├── bid_persistence_exception.py
├── bid_record.py
├── bidder.py
├── flask_web_server.py          # only Flask-dependent adapter
├── lot.py
├── moderator.py
├── online_auction_controller.py
├── online_auction_web_response.py
├── online_auction_web_view.py
├── seller.py
├── sqlite_bid_persistence_service.py
├── trading_rules.py
├── web_server.py                # typing.Protocol
├── web_server_startup_exception.py
└── static/
    ├── index.html               # copied unchanged
    ├── script.js                # copied unchanged
    └── style.css                # copied unchanged

tests/
├── test_*.py                    # focused unit, storage and route tests
requirements.txt                 # pinned Flask and pytest
data/                            # runtime SQLite; excluded by .gitignore
```

`tests/` is new because the Java test tree remains inside `legacy-java/`.
Transport records already present in the Java design remain in their mapped
Python modules; no new application classes are introduced. The Seller lot
creation callback, where needed by existing domain scenarios, is supplied by
the composition root as a callable rather than a new factory class. The Flask
adapter serves the package's `static/` directory at the root-relative URLs
already used by `index.html`; `/` continues to serve that same file. The four
existing `/api/onlineauction` routes remain unchanged.

**Structure Decision**: one Python package matches the Java package and
preserves the MVC/service boundaries. `legacy-java/` archives the source,
resources and Maven descriptor; `data/` replaces `target/` for the runtime
database and is ignored by Git.

## Класи за частинами програми

Таблиця перелічує класи застосунку й вкладені типи перенесеної версії.
`WebPage` і `Main` позначені для простежуваності, але реалізуються як статичні
ресурси та модульна функція відповідно, а не як нові Python-класи.

| Частина програми | Клас | Файл / модуль Python | Обов'язки |
|---|---|---|---|
| model | `AuctionParticipant` | `onlineauction/auction_participant.py` | Спільні `participant_id`, `display_name` і правила непорожніх даних учасника. |
| model | `Seller` | `onlineauction/seller.py` | Володіє лотами; створює лот та аукціон, подає на модерацію й знімає лише власний аукціон. Створювач лоту передає корінь композиції як callable. |
| model | `Bidder` | `onlineauction/bidder.py` | Учасник торгів, історія ставок і делегування подання ставки аукціону. |
| model | `Moderator` | `onlineauction/moderator.py` | Перевіряє, схвалює й відхиляє аукціони; зберігає історію розгляду. |
| model | `ITradingRules` | `onlineauction/trading_rules.py` | `typing.Protocol` для перевірки можливості операції з лотом. |
| model | `IAcquiringService` | `onlineauction/acquiring_service.py` | `typing.Protocol` для операції списання коштів. |
| model | `AcquiringService` | `onlineauction/acquiring_service.py` | Симулює еквайринг повідомленням у консолі. |
| model | `AuctionStatus` | `onlineauction/auction_status.py` | Сім наявних станів аукціону та їхні українські мітки. |
| model | `Auction` | `onlineauction/auction.py` | Життєвий цикл аукціону, перевірка ставки, вибір переможця та фінальна ціна. |
| model | `Lot` | `onlineauction/lot.py` | Склад ставок, бізнес-перевірки, захист найвищої ставки та синхронізація зі сховищем. |
| model | `Bid` | `onlineauction/bid.py` | Незмінні ідентифікатор і час ставки, `Decimal`-сума та учасник. |
| model | `BidRecord` | `onlineauction/bid_record.py` | Запис ставки для передавання між сервісом, моделлю та виглядом. |
| model | `BidOperationResult` | `onlineauction/bid_operation_result.py` | Результат моделі: успіх/відмова, причина, повідомлення й значення без HTTP-статусу. |
| model | `Failure` (enum усередині `BidOperationResult`) | `onlineauction/bid_operation_result.py` | Наявні типи результату `NONE`, `INVALID_DATA`, `NOT_FOUND`, `CHANGE_FORBIDDEN`, `STORAGE_ERROR`. |
| model | `IBidPersistenceService` | `onlineauction/bid_persistence_service.py` | `typing.Protocol` для читання, збереження, оновлення й видалення ставок. |
| model | `BidPersistenceException` | `onlineauction/bid_persistence_exception.py` | Явна помилка операції сховища. |
| controller | `OnlineAuctionController` | `onlineauction/online_auction_controller.py` | Координує операції `Lot` і перетворення результатів виглядом. |
| view | `OnlineAuctionWebView` | `onlineauction/online_auction_web_view.py` | Перетворює результати моделі на ті самі HTTP-статуси й JSON-тіла. |
| view | `BidView` (record усередині `OnlineAuctionWebView`) | `onlineauction/online_auction_web_view.py` | Поля ставки для JSON-відповіді GET; розташований у модулі вигляду, як у Java. |
| view | `Message` (record усередині `OnlineAuctionWebView`) | `onlineauction/online_auction_web_view.py` | JSON-об'єкт повідомлення успіху або відмови; розташований у модулі вигляду, як у Java. |
| view | `OnlineAuctionWebResponse` | `onlineauction/online_auction_web_response.py` | HTTP-код і тіло відповіді, без залежності від Flask. |
| view | `WebPage` (статичні ресурси, не Python-клас) | `onlineauction/static/index.html`, `script.js`, `style.css` | Незмінена сторінка, що надсилає JSON-запити й відображає відповіді. |
| infrastructure | `WebServer` | `onlineauction/web_server.py` | `typing.Protocol` для запуску сервера з контролером і портом. |
| infrastructure | `FlaskWebServer` | `onlineauction/flask_web_server.py` | Єдиний Flask-адаптер: наявні маршрути, JSON, статичні ресурси й запуск на localhost. |
| infrastructure | `AddBidRequest` (record усередині Java `JavalinWebServer`) | `onlineauction/flask_web_server.py` | Поля наявного POST-запиту; лишається в модулі реалізації вебсервера. |
| infrastructure | `UpdateBidRequest` (record усередині Java `JavalinWebServer`) | `onlineauction/flask_web_server.py` | Поля наявного PUT-запиту; лишається в модулі реалізації вебсервера. |
| infrastructure | `WebServerStartupException` | `onlineauction/web_server_startup_exception.py` | Повідомляє про невдалий запуск вебсервера. |
| infrastructure | `SqliteBidPersistenceService` | `onlineauction/sqlite_bid_persistence_service.py` | Єдине місце SQL, ініціалізації чинної таблиці та перетворення SQLite-записів. |
| infrastructure | `sqlite3.Connection` (тип стандартної бібліотеки) | `sqlite3` (стандартна бібліотека; об'єкт створює `main.py`) | З'єднання з `data/onlineauction.db`, передане сервісу SQLite. |
| корінь композиції | `Main` (модульний entrypoint, не Python-клас) | `onlineauction/main.py` | Перевіряє порт, створює з'єднання й об'єкти, вручну зв'язує протоколи, запускає сервер. |

`AddBidRequest` і `UpdateBidRequest` залишаються в модулі Flask-сервера,
аналогічно вкладеним record-типам `JavalinWebServer`; `BidView` і `Message`
залишаються в модулі вигляду, аналогічно вкладеним record-типам
`OnlineAuctionWebView`. `Failure` лишається в модулі `BidOperationResult`.
`SqliteModule`, `LotFactory` та типи Guice не переносяться й не замінюються
новими класами.

## Корінь композиції

`onlineauction/main.py` виконує кроки в порядку `Main.java`. Спершу він
налаштовує UTF-8 для консолі, як Java-версія; далі:

1. Перевіряє доступність `localhost:8080` до відкриття бази. Якщо порт зайнято,
   виводить наявне повідомлення про недоступний порт, завершується з кодом 1
   і не торкається сховища.
2. Переконується, що каталог `data/` існує, і створює SQLite-з'єднання з
   `data/onlineauction.db` через стандартний `sqlite3`.
3. Створює `SqliteBidPersistenceService(connection)`; сервіс ініціалізує
   наявну таблицю за чинними правилами.
4. Створює `Lot` з Java-значеннями `lot_id="lot-1"`,
   `description="Вінтажний годинник"`, `starting_price=Decimal("100.00")`
   і передає сервіс через конструктор.
5. Створює `OnlineAuctionWebView`.
6. Створює `OnlineAuctionController(lot, web_view)`.
7. Створює `FlaskWebServer`, вручну зв'язуючи ним протокол `WebServer`.
8. Викликає `web_server.start(controller, 8080)` на `localhost`; після
   успішного запуску виводить наявне повідомлення про адресу вебсервера.

## Complexity Tracking

Немає відхилень від конституції.
