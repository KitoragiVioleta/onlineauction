# Дослідження для плану задачі 004

## Рішення

### Javalin 6

- **Рішення**: використати Javalin 6 у єдиному `JavalinWebServer`, який
  налаштовує `localhost`, порт 8080, маршрути CRUD та classpath static files із
  `/public`. Усі Javalin API-типи лишаються в цьому класі.
- **Обґрунтування**: Javalin 6 документує маршрутизацію HTTP-методів і
  параметрів шляху, налаштування `defaultHost`/`defaultPort` та статичні файли
  з `Location.CLASSPATH`. Це відповідає ізоляції вебфреймворку з принципу X.
- **Альтернативи**: інший вебфреймворк не потрібен; ручна реалізація HTTP
  сервера додала б більше коду й не відповідала б обраному стеку.
- **Джерело**: [Javalin 6 documentation archive](https://javalin.io/archive/docs/v6.X.html)

### JSON із Jackson

- **Рішення**: застосувати `jackson-databind` 2.x `ObjectMapper` тільки в
  `JavalinWebServer`; JSON-запити читати в простий DTO, відповіді серіалізувати
  з транспортних DTO вигляду. `submittedAt` у JSON передавати рядком
  ISO-8601, а не об'єктом `LocalDateTime`.
- **Обґрунтування**: це зберігає Jackson у дозволеній межі та не додає
  `jackson-datatype-jsr310`. Для Jackson 2 підтримка `java.time` надається
  окремим Java 8 date/time module; рядок ISO-8601 відповідає наявному
  `LocalDateTime.toString()` у SQLite.
- **Альтернативи**: додати JSR-310 модуль можна, але він не потрібен для
  малого API й розширює залежності; використання JSON-бібліотеки клієнтом не
  потрібне.
- **Джерела**: [Jackson databind](https://github.com/FasterXML/jackson-databind),
  [Jackson Java 8 date/time module](https://github.com/FasterXML/jackson-modules-java8/tree/2.x/datetime)

### Логування

- **Рішення**: додати `slf4j-simple` 2.0.x як provider для SLF4J API, до якого
  прив'язаний обраний Javalin 6 артефакт; не додавати паралельний logging
  backend.
- **Обґрунтування**: офіційний посібник SLF4J визначає `slf4j-simple` як
  provider і вимагає узгодженої версії provider та `slf4j-api`. Вивід у
  локальну консоль задовольняє вимогу журналу без зовнішніх сервісів.
- **Альтернативи**: Logback і Log4j не потрібні для навчального локального
  застосунку.
- **Джерела**: [SLF4J manual](https://www.slf4j.org/manual.html),
  [SimpleLogger API](https://www.slf4j.org/api/org/slf4j/simple/SimpleLogger.html)

### Стиль вебсторінки

- **Рішення**: варіант A — без CSS/JavaScript-бібліотеки; стиль «Офіційний»
  реалізувати у `style.css`, клієнт — vanilla JavaScript.
- **Обґрунтування**: користувач погодив відсутність бібліотеки. Це найменше
  розширює наявний стек і не створює потреби завантажувати CDN-ресурс, що
  суперечив би принципу III конституції.
- **Альтернативи**: Bootstrap або Tailwind локально були б допустимі, але не
  дають необхідної функціональності цій сторінці; CDN не використовувати.

## Висновки щодо реалізації

- Додати лише Javalin, Jackson databind і сумісний `slf4j-simple`; нові
  UI-бібліотеки, сервери та таблиці не потрібні.
- `JavalinWebServer` перетворює JSON/HTTP, але не визначає повідомлення чи
  правила предметної області; статус і тіло отримує від `OnlineAuctionWebView`.
- `Main` перевіряє зайнятість порту до створення `Lot` і першого звернення до
  SQLite, аби збій запуску не спричинив міграцію чи зміну записів; startup
  error завершує `Main` з ненульовим кодом. Після успішного запуску
  ініціалізація не очищає наявні ставки.
