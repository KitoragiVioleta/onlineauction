# Feature Specification: Python Migration for Online Auction

**Feature Branch**: `individual`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: перенести проєкт «onlineauction» з Java на Python зі збереженням поведінки, документації та автоматизованих перевірок.

## Clarifications

### Session 2026-12-14

- Q: Якщо під час міграції знайдеться стара база `target/onlineauction.db`, як перенести її до `data/onlineauction.db`? → A: Перенесення є одноразовою дією під час реалізації: якщо старий файл існує, перемістити його до нового шляху без зміни вмісту; якщо існують обидва файли, нічого не змінювати й повідомити розробника. Не додавати в застосунок код автоматичного перенесення чи злиття; Python-застосунок працює лише з `data/onlineauction.db`.
- Q: Які типи й формати використовувати для грошових сум у Python, SQLite та JSON? → A: У Python використовувати `decimal.Decimal` як відповідник Java
  `BigDecimal`; суму з JSON-запиту розбирати без перетворення на `float`;
  у SQLite зберігати текстом у стовпці `amount`, як Java
  `BigDecimal.toPlainString()`; у JSON-відповіді повертати суму числом.
- Q: Як установлювати й подавати час ставки? → A: Час подання ставки
  встановлює сервер через `datetime.now()` у поточному локальному часі та
  зберігає й повертає в ISO-форматі без часового поясу, як Java
  `LocalDateTime.toString()`.
- Q: У якому порядку `GET /api/onlineauction` повертає ставки? → A: У порядку
  додавання, використовуючи `ORDER BY row_id`, як у Java-версії.
- Q: Яке мінімальне покриття відмов потрібно для перевірок даних і HTTP-маршрутів? → A: Для кожного правила перевірки даних достатньо одного тесту відмови з
  перевіркою повідомлення та незмінності стану моделі й сховища; для кожного
  маршруту потрібен тест успіху й тест для кожного коду відмови з перевіркою
  коду стану та тексту повідомлення.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Використати аукціон без зміни поведінки (Priority: P1)

Користувач переглядає, додає, виправляє та видаляє ставки через локальну
вебсторінку. Доменні правила, українські повідомлення та результати запитів
відповідають поточній Java-версії.

**Why this priority**: Поведінкова сумісність є головною метою перенесення.

**Independent Test**: Перевірити всі чотири HTTP-маршрути на успішний запит і
відмову, а потім пройти доменні сценарії з контрольованими даними.

**Acceptance Scenarios**:

1. **Given** порожнє або заповнене сховище, **When** користувач відкриває
   сторінку, **Then** він бачить актуальний список або повідомлення про його
   відсутність.
2. **Given** валідні або невалідні дані ставки, **When** користувач виконує
   CRUD-операцію, **Then** результат, повідомлення, HTTP-код і стан даних
   відповідають поведінці поточної Java-версії.
3. **Given** доменний сценарій торгів, **When** він виконується з тими самими
   даними, **Then** стани, результати та українські повідомлення збігаються з
   Java-версією.

### User Story 2 - Запустити й перевірити Python-версію (Priority: P1)

Розробник встановлює залежності, запускає локальний сервер і виконує весь
автоматизований набір тестів однією командою, не покладаючись на наявність
файлу бази даних.

**Why this priority**: Відтворюваний запуск і незалежні перевірки потрібні,
щоб підтвердити сумісність перенесеної системи.

**Independent Test**: У чистому середовищі виконати інструкції README, запустити
тестову команду без попередньо створеної бази та перевірити сервер на
`http://localhost:8080/`.

**Acceptance Scenarios**:

1. **Given** середовище Python і файл залежностей, **When** розробник виконує
   задокументовані команди, **Then** застосунок запускається без Java або IDE.
2. **Given** тестовий набір і відсутній файл бази, **When** розробник запускає
   тестову команду, **Then** усі тести проходять, а реальні користувацькі дані
   не потрібні.
3. **Given** зайнятий порт 8080, **When** застосунок запускається, **Then** він
   виводить наявне українське повідомлення про помилку й завершується з
   ненульовим кодом, не змінюючи сховище.

### User Story 3 - Перевірити походження й відповідність документації (Priority: P2)

Розробник або рецензент зіставляє реалізацію з Java-джерелом, виконаними
специфікаціями та оновленою документацією, не змінюючи архівоване Java-дерево.

**Why this priority**: Простежуваність поведінки потрібна для приймання
міграції та подальшого супроводу.

**Independent Test**: Перевірити таблицю відповідності, контрольні суми
перенесених Java-файлів і статичних вебресурсів, а також діаграми й CRC-таблицю.

**Acceptance Scenarios**:

1. **Given** Java-вихідні файли та `pom.xml`, **When** їх переносять до
   `legacy-java`, **Then** їхній вміст залишається незмінним і доступним лише
   як джерело поведінки.
2. **Given** документація задач 001–004 та Java-код, **When** вони
   суперечать одне одному, **Then** поведінку визначає Java-код, а виявлена
   розбіжність записана в цій специфікації.
3. **Given** наявні діаграми й CRC-картки, **When** Python-версію
   задокументовано, **Then** оновлено визначені UML-діаграми та створено
   `docs/crc.md`, але `docs/crc.xlsx` і `docs/usecase.puml` не змінено.

### Edge Cases

- Перший запуск без файлу бази створює сховище в `data/`; тестам не потрібен
  наявний користувацький файл.
- Перенесення наявного `target/onlineauction.db` виконується один раз під час
  реалізації. Якщо існує лише старий файл, його переміщують до
  `data/onlineauction.db` без зміни вмісту. Якщо наявні обидва файли, їх не
  змінюють і повідомляють розробника; автоматичного злиття немає.
- Порт зайнятий до ініціалізації бази: дані не змінюються.
- Некоректний JSON, неправильні типи полів, відсутній або повторний `bidId`,
  невалідні суми та недозволені операції повертають ті самі відмови, що й
  Java-версія.
- Грошові значення використовують `decimal.Decimal`; сума запиту не
  перетворюється на `float`, у SQLite значення `amount` зберігається текстом
  як `BigDecimal.toPlainString()`, а у JSON-відповіді подається числом.
- Час подання ставки встановлюється сервером через `datetime.now()` у
  локальному часі та зберігається й повертається як ISO-рядок без часового
  поясу; `GET /api/onlineauction` повертає ставки за порядком додавання.
- Рівні суми, однакові часові мітки та порядок додавання зберігають чинне
  правило вибору найвищої ставки.
- Поточний Java-застосунок не запускає демонстраційних консольних сценаріїв і
  не формує HTML-звіт. Старі сценарії з попередніх задач не відновлюються.
- Для порожньої причини `Moderator.reject(...)` Java-код спершу додає аукціон
  до `reviewedAuctions`, а потім кидає виняток. Ця поведінка зберігається й
  перевіряється окремо, попри загальне правило тестувати відмови без побічних
  змін.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Базовою виконаною задачею MUST бути специфікація з найбільшим
  номером у `specs/`; на момент створення цієї специфікації це задача **004**,
  `specs/004-mvc-bid-management/`.
- **FR-002**: Робота MUST залишатися в поточній гілці `individual`; нову гілку
  Git MUST NOT створювати.
- **FR-003**: Каталоги `src/` і наявний `pom.xml` MUST бути переміщені до
  `legacy-java/` без зміни вмісту. Після переміщення вони MUST бути лише
  читаним джерелом поведінки й MUST NOT змінюватися в межах міграції.
- **FR-004**: Вимоги попередніх задач MUST залишатися в їхніх специфікаціях.
  Ця специфікація MUST посилатися на `specs/001-uml-diagrams-crc-cards/`,
  `specs/002-online-auction-prototype/`,
  `specs/003-sqlite-auction-persistence/` і
  `specs/004-mvc-bid-management/`, описуючи лише перенесення та потрібні
  відповідності.
- **FR-005**: Java-код у `legacy-java/` MUST бути джерелом поведінки за
  конфлікту з документацією. Кожне знайдене розходження MUST бути занесене до
  розділу «Виявлені розбіжності джерел» і враховане в таблиці відповідності.
- **FR-006**: Назви доменних класів, MVC-класів, протоколів
  `IBidPersistenceService` і `WebServer`, а також їхніх реалізацій MUST
  зберігатися, крім явно визначеної заміни `JavalinWebServer` на
  `FlaskWebServer`. Guice-специфічні `SqliteModule` і `LotFactory` MUST NOT
  переноситися; їхні ролі виконує корінь композиції в головному модулі.
  Інших нових класів застосунку MUST NOT створювати.
- **FR-007**: Назви методів, атрибутів і файлів Python MUST відповідати
  конвенціям Python. Усі наявні українські повідомлення користувачеві,
  HTTP-відповідях і доменних сценаріях MUST зберігати текст Java-версії.
- **FR-008**: Реалізація MUST використовувати Python і лише засоби та
  бібліотеки, дозволені `.specify/memory/constitution.md`. Віртуальне
  середовище MUST створюватися через `venv`, залежності застосунку й тестів
  MUST перелічуватися у `requirements.txt` і встановлюватися через `pip`.
  `Flask` і `pytest` MUST бути єдиними зовнішніми бібліотеками, якщо реалізація
  не доводить потреби ще в одній дозволеній конституцією бібліотеці.
  `sqlite3` і `typing.Protocol` MUST використовуватися зі стандартної
  бібліотеки; `dependency-injector` та інші DI-бібліотеки MUST NOT додаватися.
- **FR-009**: Головний модуль Python MUST бути єдиним коренем композиції:
  вручну зв’язувати протоколи з реалізаціями, створювати `Lot` і передавати
  залежності через конструктори. `LotFactory` не переноситься; його роль
  створення `Lot` виконує головний модуль. SQL MUST залишатися лише в
  `SqliteBidPersistenceService`.
- **FR-010**: SQLite MUST зберігати дані в `data/onlineauction.db`; каталог
  `data/` MUST бути виключений у `.gitignore` замість використання `target/`
  для бази. Існуюча таблиця `bids`, її дані, унікальність `bid_id` і наявні
  правила сумісного оновлення схеми MUST зберігатися. Нові таблиці MUST NOT
  додаватися. Грошові суми MUST представлятися в Python типом `decimal.Decimal`.
  У наявній таблиці `bids` значення суми MUST зберігатися текстом у стовпці
  `amount` у форматі Java `BigDecimal.toPlainString()`. Якщо
  `target/onlineauction.db` існує, його переміщення до `data/onlineauction.db`
  MUST виконуватися одноразово під час реалізації, без зміни вмісту файлу;
  Python-застосунок MUST NOT виконувати таке перенесення автоматично й MUST
  працювати лише з новим шляхом. Якщо обидва файли вже існують, їх MUST
  залишити незмінними й повідомити розробника до продовження роботи;
  автоматичне злиття чи перезапис MUST NOT виконуватися.
- **FR-011**: Локальний вебсервер MUST слухати `localhost:8080` і зберігати
  маршрути `GET /api/onlineauction`, `POST /api/onlineauction`,
  `PUT /api/onlineauction/{id}` та `DELETE /api/onlineauction/{id}` з
  поточними JSON-форматами, статусами й повідомленнями. Сума JSON-запиту MUST
  розбиратися як `decimal.Decimal` без проміжного перетворення на `float`, а
  у JSON-відповіді MUST повертатися числом. Час подання ставки MUST
  встановлюватися сервером через `datetime.now()` у поточному локальному часі
  та зберігатися й повертатися в ISO-форматі без часового поясу, як Java
  `LocalDateTime.toString()`. `GET /api/onlineauction` MUST повертати ставки в
  порядку додавання, використовуючи `ORDER BY row_id`.
- **FR-012**: Наявні статичні `index.html`, `script.js` і `style.css` MUST
  бути перенесені з Java-ресурсів без жодної зміни вмісту. Якщо Python-сервер
  не відповідає контракту сторінки, MUST виправлятися сервер, а не ці файли.
- **FR-013**: Python-застосунок MUST одразу запускати вебсервер, не запускати
  демонстраційні сценарії та не генерувати старий HTML-звіт. Дозволені лише
  наявні повідомлення запуску й помилки; поведінка при зайнятому порту MUST
  залишатися незмінною.
- **FR-014**: Автоматизовані тести MUST запускатися однією командою
  `python -m pytest` і MUST NOT залежати від наявності чи вмісту
  `data/onlineauction.db`. Тести сховища MUST використовувати ізольоване
  тимчасове або in-memory сховище.
- **FR-015**: Для кожного правила перевірки даних MUST існувати тест, який
  підтверджує відмову моделі, відповідне повідомлення та незмінність стану
  моделі й сховища. Достатньо одного такого тесту на кожне правило. Виняток
  для `Moderator.reject(...)` із порожньою причиною MUST відтворювати фактичну
  Java-поведінку й окремо перевіряти додавання до `reviewedAuctions` перед
  винятком.
- **FR-016**: Для кожного HTTP-маршруту MUST бути щонайменше один тест
  успішного запиту та окремий тест для кожного наявного коду відмови. Тести
  відмов MUST перевіряти HTTP-статус і текст повідомлення.
- **FR-017**: Для `IBidPersistenceService` MUST бути тест, у якому `Lot`
  працює з підставною реалізацією протоколу без SQLite.
- **FR-018**: Нових доменних класів, таблиць, HTTP-маршрутів і правил
  перевірки даних MUST NOT додавати. Наявні класи, правила й API переносяться
  без розширення поведінки; тестові підставні об'єкти не є класами застосунку.
- **FR-019**: Кореневий `README.md` MUST зберегти наявні розділи, звірити їх
  із Python-кодом і замінити Java-команди командами створення середовища,
  встановлення залежностей, запуску (`python -m onlineauction.main`) й
  тестування (`python -m pytest`).
- **FR-020**: Після реалізації MUST бути актуалізовані `docs/class.mmd`,
  `docs/sequence.mmd`, `docs/state.mmd` і `docs/component.puml` зі збереженням
  їхньої нотації. CRC-картки MUST бути подані таблицею
  «клас — обов’язки — співвиконавці» у новому `docs/crc.md`.
  `docs/crc.xlsx` і `docs/usecase.puml` MUST залишитися незмінними.
- **FR-021**: Ця специфікація MUST містити таблицю відповідності з окремими
  рядками для доменних класів, кожного маршруту, кожного правила перевірки та
  кожної заміни Java-засобу. Кожен рядок MUST посилатися на файл
  `specs/` або `docs/`, що описує відповідну поведінку, і визначати місце
  реалізації та спосіб перевірки.

### Виявлені розбіжності джерел

- Специфікації задач 002 і 003 описують консольні демонстрації та HTML-звіт,
  але задача 004 і `legacy-java/src/main/java/onlineauction/Main.java`
  прибрали їх: програма запускає лише вебсервер. Для міграції чинним є стан
  задачі 004; старі сценарії та звіт не відновлюються.
- Документація вказує `target/onlineauction.db`; чинний Java-код також
  використовує цей шлях, але ця міграція переносить файл до `data/`.
- `specs/004-mvc-bid-management/contracts/http-api.md` наводить для повторного
  `bidId` текст «Ідентифікатор ставки вже використовується», тоді як
  `legacy-java/src/main/java/onlineauction/Lot.java` повертає «Ставка з таким
  ідентифікатором уже існує». Python-версія MUST зберегти текст із коду.
- Контракт задачі 004 наводить для HTTP-відмов узагальнені приклади
  «Ставку з указаним ідентифікатором не знайдено» та «Найвищу ставку змінювати
  або видаляти заборонено», тоді як
  `legacy-java/src/main/java/onlineauction/Lot.java` повертає «Ставку не
  знайдено», «Найвищу ставку не можна виправити» або «Найвищу ставку не можна
  видалити» залежно від операції. Python-версія MUST зберегти тексти з Java-коду.
- `specs/002-online-auction-prototype/spec.md` і `docs/state.mmd` пов’язують
  закриття аукціону із завершенням часу, але `Auction.close()` у коді перевіряє
  лише стан `ACTIVE` і не перевіряє `endTime`. Зберігається фактична перевірка
  Java-коду; додаткової перевірки часу не вводити.
- `specs/002-online-auction-prototype/spec.md` описує порядок відмов ставки
  як стан, час, сума; `Auction.placeBid()` у коді спершу перевіряє наявність
  учасника, потім стан, час і суму. Порядок Java-коду визначає перше
  повідомлення про відмову.
- `docs/sequence.mmd`, `docs/component.puml` і UML-класова діаграма
  відображають Java-залежності, що під час перенесення замінюються згідно з
  таблицею нижче. `docs/usecase.puml` не редагується.
- `Moderator.reject(auction, reason)` додає аукціон до `reviewedAuctions`
  до перевірки непорожньої причини. Це підтверджено Java-кодом і явно
  погоджено розробником як поведінка, яку треба зберегти.

### Ключові сутності

- **Аукціон**: учасники, лот, ставки, статус, часові межі, мінімальний крок,
  переможець і підсумкова ціна.
- **Ставка**: незмінний ідентифікатор, сума, час подання й учасник; у вебверсії
  також пов’язана з лотом у сховищі.
- **Лот**: власник колекції ставок і межа модельних операцій читання та CRUD.
- **Результат операції**: успіх або типізована відмова з українським
  повідомленням; HTTP-статус додає вигляд.
- **Запис ставки**: дані, що зберігаються в наявній таблиці `bids`.

### Таблиця відповідності поведінки та перевірок

#### Доменні класи

| Поведінка Java-версії та джерело | Де реалізувати в Python | Чим перевірити |
|---|---|---|
| `AuctionParticipant`: спільні ідентифікатор та ім’я; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd`, `docs/crc.xlsx` | `onlineauction/auction_participant.py` | `tests/test_auction_participant.py` |
| `Seller`: власні лоти, створення аукціону, подання на модерацію та зняття; `specs/002-online-auction-prototype/spec.md`, `docs/crc.xlsx` | `onlineauction/seller.py` | `tests/test_seller.py` |
| `Bidder`: делегування ставки аукціону й історія власних ставок; `specs/002-online-auction-prototype/spec.md`, `docs/crc.xlsx` | `onlineauction/bidder.py` | `tests/test_bidder.py` |
| `Moderator`: перевірка, схвалення й відхилення; `specs/002-online-auction-prototype/spec.md`, `docs/crc.xlsx` | `onlineauction/moderator.py` | `tests/test_moderator.py` |
| `ITradingRules`: контракт `canPerform` для ролей; `docs/class.mmd`, `docs/crc.xlsx` | `onlineauction/trading_rules.py` (`typing.Protocol`) | `tests/test_trading_rules.py` |
| `IAcquiringService` і `AcquiringService`: абстракція та симуляція оплати повідомленням; `specs/002-online-auction-prototype/spec.md`, `docs/usecase.puml`, `docs/crc.xlsx` | `onlineauction/acquiring_service.py` | `tests/test_acquiring_service.py` |
| `AuctionStatus`: ті самі сім станів та українські мітки; `specs/002-online-auction-prototype/spec.md`, `docs/state.mmd` | `onlineauction/auction_status.py` | `tests/test_auction_status.py` |
| `Auction`: переходи станів, перевірка ставок, `minimumIncrement` і фінальна ціна типу `decimal.Decimal`, визначення переможця та симульована оплата; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | `tests/test_auction.py` |
| `Lot`: композиція зі ставками, правила CRUD, найвища ставка та залежність від сховища; `startingPrice` має тип `decimal.Decimal`; `specs/003-sqlite-auction-persistence/spec.md`, `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | `tests/test_lot.py` |
| `Bid`: ідентифікатор, сума типу `decimal.Decimal`, час і учасник; час вебставки встановлюється сервером через `datetime.now()` і подається як ISO без часового поясу; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | `onlineauction/bid.py` | `tests/test_bid.py`, `tests/test_web_routes.py` |

#### MVC, сховище та класи-значення

| Поведінка Java-версії та джерело | Де реалізувати в Python | Чим перевірити |
|---|---|---|
| `BidRecord` та `BidOperationResult`/`Failure`: запис з сумою `decimal.Decimal`, часовою міткою ISO без часового поясу й модельний результат без HTTP-коду; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py`, `onlineauction/bid_operation_result.py` | `tests/test_bid_record.py`, `tests/test_bid_operation_result.py` |
| `IBidPersistenceService`: той самий контракт очищення, читання, перевірки ID, збереження, оновлення й видалення; `specs/003-sqlite-auction-persistence/spec.md`, `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_persistence_service.py` (`typing.Protocol`) | `tests/test_lot.py` із підставним сервісом |
| `SqliteBidPersistenceService`: єдина межа SQL і та сама таблиця/схема; суму зберігає текстом у `amount` як `BigDecimal.toPlainString()`, час — в ISO без часового поясу, ставки читає за `row_id`; `specs/003-sqlite-auction-persistence/spec.md`, `specs/004-mvc-bid-management/data-model.md` | `onlineauction/sqlite_bid_persistence_service.py` | Тест ізольованого сховища перевіряє точний текст суми, час і порядок читання |
| `BidPersistenceException`: явне повідомлення про помилки сховища; `specs/003-sqlite-auction-persistence/spec.md` | `onlineauction/bid_persistence_exception.py` | `tests/test_sqlite_bid_persistence_service.py` |
| `OnlineAuctionController`: делегує модельні операції вигляду; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/data-model.md` | `onlineauction/online_auction_controller.py` | `tests/test_online_auction_controller.py` |
| `OnlineAuctionWebView` і `OnlineAuctionWebResponse`: мапують результати на ті самі коди та JSON-поля; `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/online_auction_web_view.py`, `onlineauction/online_auction_web_response.py` | `tests/test_online_auction_web_view.py` |
| `WebServer`: контракт запуску контролера на порту; `specs/004-mvc-bid-management/spec.md` | `onlineauction/web_server.py` (`typing.Protocol`) | `tests/test_web_server.py` |
| `JavalinWebServer` перейменовано на `FlaskWebServer`: ті самі маршрути, JSON і статичні файли; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/flask_web_server.py` | `tests/test_web_routes.py`, `tests/test_static_assets.py` |
| `WebServerStartupException`: повідомляє про невдалий запуск сервера; `specs/004-mvc-bid-management/spec.md`, `legacy-java/src/main/java/onlineauction/Main.java` | `onlineauction/web_server_startup_exception.py` | `tests/test_main_startup.py` |
| `AddBidRequest`, `UpdateBidRequest`, `BidView`, `Message`: ті самі поля й транспортні ролі; суми `Decimal` надходять без перетворення на `float` і повертаються в JSON числами; `specs/004-mvc-bid-management/contracts/http-api.md`, `docs/class.mmd` | Відповідні наявні типи в `onlineauction/` із назвами класів без змін | `tests/test_web_routes.py` перевіряє точне числове значення JSON |
| Консольні демонстраційні сценарії відсутні в поточному `Main`; їх видалення зафіксовано в задачі 004, `specs/004-mvc-bid-management/spec.md` | Не відновлювати; запуск сервера залишається в `onlineauction/main.py` | `tests/test_main_startup.py` підтверджує запуск без демонстрацій |
| `SqliteModule` і `LotFactory`: Guice-прив’язки та assisted-створення `Lot`; на підставі уточнення розробника ці класи не переносяться | Ролі виконуються вручну в `onlineauction/main.py`; `Lot` отримує залежність через конструктор | `tests/test_main_startup.py`, `tests/test_lot.py` |
| `Main`: перевіряє порт до роботи зі сховищем, створює залежності та запускає сервер; `specs/004-mvc-bid-management/tasks.md`, `specs/004-mvc-bid-management/quickstart.md` | `onlineauction/main.py` — єдиний корінь композиції | `tests/test_main_startup.py` |

#### Заміни Java-засобів

| Поведінка Java-версії та джерело | Де реалізувати в Python | Чим перевірити |
|---|---|---|
| Maven керує збиранням/залежностями; `specs/003-sqlite-auction-persistence/quickstart.md`, `README.md` | `venv`, `pip`, `requirements.txt`; команди Python у `README.md` | Виконати README-команди в чистому середовищі |
| Google Guice та `SqliteModule` прив’язують сервіс і вебсервер; `specs/004-mvc-bid-management/tasks.md`, `docs/sequence.mmd` | Ручне зв’язування `typing.Protocol` з реалізаціями лише в `onlineauction/main.py`; без DI-бібліотеки | Запуск застосунку й тести підставних залежностей |
| Guice assisted injection і `LotFactory` створюють `Lot`; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | Створення `Lot` головним модулем із передаванням сховища через конструктор | `tests/test_main_startup.py`, `tests/test_lot.py` |
| Javalin та `JavalinWebServer` обслуговують HTTP; `specs/004-mvc-bid-management/contracts/http-api.md` | Flask у `FlaskWebServer`, зберігаючи адресу, маршрути й контракти | `tests/test_web_routes.py` |
| Jackson перетворює JSON без втрати числової точності для сум; `specs/004-mvc-bid-management/contracts/http-api.md`, `docs/sequence.mmd` | Flask обробляє JSON-запити й відповіді; суми розбираються як `decimal.Decimal` без `float` та повертаються JSON-числами | Тести точного значення `Decimal`, текстового збереження `amount` та числового типу суми у відповіді |
| JDBC забезпечує доступ до SQLite; `specs/003-sqlite-auction-persistence/data-model.md` | Стандартний модуль `sqlite3` у `SqliteBidPersistenceService` | Тести схеми та CRUD на тимчасовому сховищі |
| JUnit запускає перевірки; `specs/004-mvc-bid-management/tasks.md` | `pytest`, залежність тестів у `requirements.txt` | Одна команда `python -m pytest` |
| `target/onlineauction.db` є локальним сховищем; `README.md`, `specs/004-mvc-bid-management/quickstart.md` | `data/onlineauction.db`, `data/` у `.gitignore` | Тест шляху/створення ізольованого сховища та ручна перевірка `.gitignore` |

#### HTTP-маршрути

| Поведінка Java-версії та джерело | Де реалізувати в Python | Чим перевірити |
|---|---|---|
| `GET /api/onlineauction`: повертає всі ставки або `[]` у порядку додавання (`ORDER BY row_id`), успіх `200`; `specs/004-mvc-bid-management/contracts/http-api.md` | `FlaskWebServer` → `OnlineAuctionController` → `Lot` | Тест успіху для порожнього й заповненого сховища з перевіркою порядку та тест кожного коду відмови з HTTP-статусом і текстом |
| `POST /api/onlineauction`: додає ставку, успіх `201`; невалідні дані `400`; суму розбирає як `Decimal`, час задає сервер; `specs/004-mvc-bid-management/contracts/http-api.md` | Той самий MVC-потік через `Lot.addBid` | Тест успіху перевіряє точну суму й ISO-час без часового поясу у сховищі та відповіді; тести відмов перевіряють код і текст |
| `PUT /api/onlineauction/{id}`: виправляє дозволені поля, успіх `200`; відмови `400/404/409` з повідомленнями `Lot.java`; `specs/004-mvc-bid-management/contracts/http-api.md` | Той самий MVC-потік через `Lot.updateBid` | Тест успіху й окремий тест кожного коду відмови з HTTP-статусом і текстом |
| `DELETE /api/onlineauction/{id}`: видаляє дозволену ставку, успіх `200`; відмови `404/409` з повідомленнями `Lot.java`; `specs/004-mvc-bid-management/contracts/http-api.md` | Той самий MVC-потік через `Lot.deleteBid` | Тест успіху й окремий тест кожного коду відмови з HTTP-статусом і текстом |

#### Правила перевірки даних і відмови моделі

| Поведінка Java-версії та джерело | Де реалізувати в Python | Тест (один на правило): відмова, повідомлення й незмінність моделі/сховища |
|---|---|---|
| `AuctionParticipant.participantId` не може бути порожнім; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction_participant.py` | Тест відмови конструктора |
| `AuctionParticipant.displayName` не може бути порожнім; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction_participant.py` | Тест відмови конструктора |
| `AcquiringService.merchantId` не може бути порожнім; `docs/crc.xlsx`, `docs/class.mmd` | `onlineauction/acquiring_service.py` | Тест конструктора |
| `Lot.lotId` не може бути порожнім; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | Тест конструктора |
| `Lot.description` не може бути порожнім; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | Тест конструктора |
| `Lot.startingPrice` типу `decimal.Decimal` є обов’язковою й не може бути від’ємною; нуль дозволений; `specs/004-mvc-bid-management/data-model.md`, `docs/class.mmd` | `onlineauction/lot.py` | Тест відмови конструктора |
| Залежність `IBidPersistenceService` у `Lot` обов’язкова; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | Тест конструктора без залежності |
| `Auction.auctionId` не може бути порожнім; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест конструктора |
| `Auction.lot` обов’язковий; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест конструктора |
| `Auction.startTime` обов’язковий; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест конструктора |
| `Auction.endTime` обов’язковий; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест конструктора |
| `Auction.startTime` має бути раніше `endTime`; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тести рівних і зворотних меж |
| `Auction.minimumIncrement` типу `decimal.Decimal` обов’язковий і не від’ємний; нуль дозволений; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест відмови конструктора |
| `Auction.acquiringService` обов’язковий; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py` | Тест конструктора |
| `Bid.bidId` не може бути порожнім; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | `onlineauction/bid.py` | Тест конструктора |
| `Bid.amount` типу `decimal.Decimal` обов’язкова й не від’ємна; нуль дозволений для об’єкта домену; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | `onlineauction/bid.py` | Тест відмови конструктора |
| `Bid.submittedAt` обов’язковий; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | `onlineauction/bid.py` | Тест конструктора |
| `Bid.bidder` обов’язковий; `specs/003-sqlite-auction-persistence/spec.md`, `docs/class.mmd` | `onlineauction/bid.py` | Тест конструктора |
| `BidRecord.bidId` непорожній; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidRecord.lotId` не null; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidRecord.amount` не null; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidRecord.submittedAt` не null; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidRecord.bidderId` не null; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidRecord.bidderName` не null; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_record.py` | Тест запису |
| `BidOperationResult` вимагає ненульові `failure` і `message` та узгоджену причину успіху/відмови; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/bid_operation_result.py` | Тест відмови для некоректного результату |
| `Seller` створює аукціон, подає на модерацію або знімає лише власний лот; `specs/002-online-auction-prototype/spec.md`, `docs/crc.xlsx` | `onlineauction/seller.py` | Тест відмови для правила власності лоту |
| `Bidder.placeBid` вимагає аукціон; `Auction.placeBid` вимагає учасника; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/bidder.py`, `onlineauction/auction.py` | Тест відмови з перевіркою незмінності стану |
| Ставка приймається лише в `ACTIVE`; інший стан не змінюється; `specs/002-online-auction-prototype/spec.md`, `docs/state.mmd` | `onlineauction/auction.py` | Тест відмови для неактивного стану |
| Час ставки обов’язковий і включає обидві межі `startTime` та `endTime`; `specs/002-online-auction-prototype/spec.md`, `docs/state.mmd` | `onlineauction/auction.py` | Тест відмови для часу поза межами |
| Перша ставка не нижча за стартову, наступна — за найвищу плюс `minimumIncrement`; `specs/002-online-auction-prototype/spec.md`, `docs/state.mmd` | `onlineauction/auction.py` | Тест відмови з незмінністю колекції |
| `Seller`/`Moderator` не виконують операцію для відсутнього лоту; `specs/002-online-auction-prototype/spec.md`, `docs/crc.xlsx` | `onlineauction/seller.py`, `onlineauction/moderator.py` | Тести відмови без зміни історії |
| Причина відхилення аукціону не може бути порожньою; `specs/002-online-auction-prototype/spec.md`, `docs/class.mmd` | `onlineauction/auction.py`, `onlineauction/moderator.py` | Тест винятку й погодженої зміни `reviewedAuctions` |
| `Lot.addBid` вимагає наявну ставку й учасника; `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | Тести відмови без запису у сховище/колекцію |
| Web-додавання вимагає непорожній `bidId`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` | Тест відмови; API повертає `400` |
| Web-додавання вимагає непорожній `bidderId`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` | Тест відмови; API повертає `400` |
| Web-додавання вимагає непорожній `bidderName`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` | Тест відмови; API повертає `400` |
| Web-додавання вимагає числову суму `amount > 0` і `amount >= startingPrice`; `specs/004-mvc-bid-management/spec.md`, `README.md` | `onlineauction/lot.py` | Тест відмови з повідомленням і незмінністю моделі/сховища |
| Web-додавання відхиляє повторний `bidId`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` та сервіс | Тест дубліката з незмінністю обох рівнів стану |
| Виправлення/видалення вимагають наявний `bidId`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` | Тест відмови `NOT_FOUND` з незмінністю стану |
| Найвищу ставку не можна виправити чи видалити; за рівності захищається ставка, обрана `getHighestBid()`; `specs/004-mvc-bid-management/spec.md`, `specs/004-mvc-bid-management/data-model.md` | `onlineauction/lot.py` | Тест відмови без змін SQLite та колекції |
| Виправлення змінює лише суму й учасника; `bidId` і `submittedAt` незмінні; `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/lot.py` | Успішний тест із порівнянням незмінних полів |
| Невалідний JSON, зайві поля та неправильні JSON-типи відхиляються; `specs/004-mvc-bid-management/contracts/http-api.md` | `onlineauction/flask_web_server.py` | Тести `400` і відсутності побічних змін |

### Success Criteria *(mandatory)*

#### Measurable Outcomes

- **SC-001**: У 100% перевірених сценаріїв результат доменної операції,
  український текст повідомлення та стан аукціону/ставок відповідають
  зафіксованій поведінці Java-коду.
- **SC-002**: Кожен із 4 наявних HTTP-маршрутів має тест успіху та тест кожного
  коду відмови з перевіркою HTTP-статусу й тексту повідомлення.
- **SC-003**: Кожне правило перевірки з таблиці має один тест відмови з
  перевіркою повідомлення та незмінності стану моделі й сховища, крім окремо
  задокументованої поведінки `Moderator.reject(...)`.
- **SC-004**: Увесь автоматизований набір запускається однією задокументованою
  командою за відсутності постійного файлу даних.
- **SC-005**: Користувач може виконати всі наявні сценарії перегляду та
  керування ставками без зміни текстів повідомлень і поведінки сторінки.

## Assumptions

- Найбільший наявний номер специфікації — 004; міграція оформлюється як задача
  005, не змінюючи завершені специфікації 001–004.
- На момент створення специфікації файлів `target/onlineauction.db` і
  `data/onlineauction.db` немає. Якщо до реалізації з’явиться лише старий файл,
  розробник одноразово переміщує його до нового шляху без зміни вмісту; код
  застосунку не містить логіки міграції чи злиття баз.
- Нинішня Java-версія не має активних консольних демонстраційних сценаріїв:
  `Main` запускає лише сервер, тому їх не додають назад.
- Уточнення розробника: зберігаються доменні, MVC-класи, сервісні протоколи й
  реалізації; `JavalinWebServer` перейменовується на `FlaskWebServer`, а
  `SqliteModule` і `LotFactory` не переносяться.
- Уточнення розробника: для порожньої причини `Moderator.reject(...)`
  зберігається фактична Java-послідовність зі зміною `reviewedAuctions`
  перед винятком.
- Ізольовані тести можуть створювати тимчасові SQLite-файли або використати
  in-memory SQLite; жоден тест не залежить від файлу `data/onlineauction.db`.
