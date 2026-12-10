# Дослідження: Збереження ставок аукціону

## Рішення та обґрунтування

### Java 21 і Maven

**Рішення**: компілювати з `maven-compiler-plugin` і властивістю `release=21`;
використовувати стандартні каталоги Maven та команди `mvn clean verify` і
`mvn exec:java`.

**Обґрунтування**: `--release` фіксує мовний рівень і доступні API, а
стандартна структура дає змогу Maven автоматично знаходити застосункові й
тестові джерела. Apache Maven 3.10.3 підтримує виконання на JDK 21.

**Розглянуті альтернативи**: залишити поточний каталог `src/` і вручну
викликати `javac`; відхилено, бо вимога прямо просить стандартний Maven-проєкт.
Використовувати Maven 4 preview; відхилено на користь стабільної версії 3.10.3.

### Google Guice та assisted injection

**Рішення**: Guice 7.0.0 створює сервіс із `Connection`, прив’язує
`IBidPersistenceService` до `SqliteBidPersistenceService` і встановлює
`FactoryModuleBuilder` для `LotFactory`. Конструктор `Lot` має `@Inject`;
`lotId`, `description` і `startingPrice` позначаються `@Assisted`.
`Main` одержує `LotFactory` через `injector.getInstance(...)` і передає її
продавцю вручну, щоб зберегти сигнатуру `Seller.createLot(...)` і не переводити
інші сервісні залежності на Guice.

**Обґрунтування**: Guice 7 документує фабричні методи, assisted-параметри,
`@Inject`-конструктор і встановлення `FactoryModuleBuilder` у модулі.
Фабрика поєднує значення з виклику з сервісом, отриманим з Injector.

**Розглянуті альтернативи**: передавати параметри лоту в Guice як глобальні
binding-и; відхилено, бо значення змінюються для кожного лоту. Створювати
`Lot` оператором `new`; відхилено вимогою assisted injection.

### SQLite JDBC

**Рішення**: використовувати `org.xerial:sqlite-jdbc:3.55.0.0` із URL
`jdbc:sqlite:target/onlineauction.db`. Усі SQL-операції виконувати в
`SqliteBidPersistenceService`; JDBC-ресурси закривати через
try-with-resources.

**Обґрунтування**: Xerial SQLite JDBC створює файл SQLite через JDBC URL і
постачає native-бібліотеки для основних настільних платформ у JAR.
Версія 3.55.0.0 є поточною стабільною версією на дату планування.

**Розглянуті альтернативи**: серверна база або окремий SQLite-сервер;
відхилено, бо локальний файл без сервера є явним обмеженням. Зберігання лише
в пам’яті; відхилено вимогою збереження у файл.

### Схема збереження, звіт і тестування

**Рішення**: під час запуску очистити попередні demo-рядки, потім зберігати
кожен прийнятий `Bid` окремим рядком з автокомітом. На помилці зберігання
залишити вже записані рядки, продовжити інші незалежні сценарії, не створювати
HTML і завершити роботу з кодом помилки. Генератор HTML отримує записи через
інтерфейс сховища, не виконує SQL, екранує значення клітинок і пише UTF-8.

**Обґрунтування**: це відповідає зафіксованій поведінці задачі 003: кожний
запуск показує лише свої дані, часткові DB-записи залишаються після помилки,
а застаріла сторінка не маскує невдалий запуск.

**Розглянуті альтернативи**: транзакція «все або нічого»; відхилено, бо
зафіксоване рішення вимагає лишати успішні записи нового запуску. Генерувати
звіт із часткових даних; відхилено, бо звіт має представляти повний результат.
Прямі SQL-запити з генератора; відхилено конституцією.

**Тестування**: JUnit Jupiter 6.1.3 із Surefire 3.6.1; тестувати сховище на
тимчасовому SQLite-файлі, генератор — на порожньому й заповненому наборі,
а запуск — на збереженні stdout, звіту та поведінки помилок.

## Джерела

- Apache Maven download та підтримка версії: <https://maven.apache.org/download.cgi>
- Apache Maven встановлення і `PATH`: <https://maven.apache.org/install.html>
- Стандартна структура каталогів: <https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html>
- Налаштування `release`: <https://maven.apache.org/maven2/plugins/maven-compiler-plugin/examples/set-compiler-release.html>
- Google Guice 7 `FactoryModuleBuilder`: <https://google.github.io/guice/api-docs/7.0.0/javadoc/com/google/inject/assistedinject/FactoryModuleBuilder.html>
- Xerial SQLite JDBC: <https://github.com/xerial/sqlite-jdbc>
- SQLite JDBC у Maven Central: <https://central.sonatype.com/artifact/org.xerial/sqlite-jdbc>
- Surefire 3.6.1: <https://maven.apache.org/surefire/maven-surefire-plugin/usage.html>
- Exec Maven Plugin 3.8.0: <https://www.mojohaus.org/exec-maven-plugin/usage.html>
- JUnit Jupiter 6.1.3: <https://central.sonatype.com/artifact/org.junit.jupiter/junit-jupiter>
