# Дослідження для плану задачі 004

## Рішення

### Версії залежностей із Maven Central

Стабільні версії перевірено за Maven Central metadata станом на 2026-12-13:

| Артефакт | Вибрана версія | Перевірка |
|---|---:|---|
| `io.javalin:javalin` | `6.7.0` | Найвища стабільна версія в лінії 6.x; загальна остання версія вже 7.x. |
| `com.fasterxml.jackson.core:jackson-databind` | `2.23.1` | Найвища стабільна версія в лінії 2.x. |
| `org.slf4j:slf4j-simple` | `2.0.20` | Найвища стабільна версія в лінії 2.0.x; 2.1 у metadata позначена alpha. |

У `javalin-parent:6.7.0` SLF4J API керується як `2.0.17`; явно узгодити
`slf4j-api` і `slf4j-simple` на `2.0.20`, щоб версії API та provider збігалися.
Jackson databind задається прямо на `2.23.1`, оскільки версія Jackson у BOM
Javalin є опційною та старшою.

- [Javalin Maven metadata](https://repo1.maven.org/maven2/io/javalin/javalin/maven-metadata.xml)
- [Javalin 6.7.0 POM](https://repo1.maven.org/maven2/io/javalin/javalin/6.7.0/javalin-6.7.0.pom)
- [Javalin parent 6.7.0 POM](https://repo1.maven.org/maven2/io/javalin/javalin-parent/6.7.0/javalin-parent-6.7.0.pom)
- [Jackson databind Maven metadata](https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/maven-metadata.xml)
- [SLF4J Simple Maven metadata](https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/maven-metadata.xml)

### Javalin 6

- **Рішення**: використати Javalin `6.7.0` у єдиному `JavalinWebServer`, який
  налаштовує `localhost`, порт 8080, маршрути CRUD та classpath static files із
  `/public`. Усі Javalin API-типи лишаються в цьому класі.
- **Обґрунтування**: Javalin 6 документує маршрутизацію HTTP-методів і
  параметрів шляху, налаштування `defaultHost`/`defaultPort` та статичні файли
  з `Location.CLASSPATH`. Це відповідає ізоляції вебфреймворку з принципу X.
- **Альтернативи**: інший вебфреймворк не потрібен; ручна реалізація HTTP
  сервера додала б більше коду й не відповідала б обраному стеку.
- **Джерело**: [Javalin 6 documentation archive](https://javalin.io/archive/docs/v6.X.html)

### JSON із Jackson

- **Рішення**: застосувати `jackson-databind` `2.23.1` `ObjectMapper` тільки в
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

- **Рішення**: додати `slf4j-simple` `2.0.20` як provider і явно вирівняти
  `slf4j-api` на `2.0.20`; не додавати паралельний logging backend.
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

Палітра: фон сторінки `#F3F4F6`, основний текст `#1F2937`, заголовки `#16324F`,
рамки `#526579`, фон заголовка таблиці `#DCE5EE`; основна кнопка `#1D4ED8` з
білим текстом, видалення `#B91C1C` з білим текстом. Успіх оформити тлом
`#E8F5E9`, текстом `#1B5E20` і рамкою `#2E7D32`; відмову — тлом `#FDECEC`,
текстом `#8A1C1C` і рамкою `#B3261E`. Заголовки — `Georgia, "Times New Roman",
serif`; інший текст — `Arial, Helvetica, sans-serif`. Контраст усіх текстових
пар від 6.47:1 або вище; пари і розраховані значення наведені в
[плані](plan.md#палітра-і-типографіка-офіційний).

## Висновки щодо реалізації

- Додати Javalin, Jackson databind і `slf4j-simple`, вирівнявши
  `slf4j-api` з provider; нові UI-бібліотеки, сервери та таблиці не потрібні.
- `JavalinWebServer` перетворює JSON/HTTP, але не визначає повідомлення чи
  правила предметної області; статус і тіло отримує від `OnlineAuctionWebView`.
- `Main` перевіряє зайнятість порту до створення `Lot` і першого звернення до
  SQLite, аби збій запуску не спричинив міграцію чи зміну записів; startup
  error завершує `Main` з ненульовим кодом. Після успішного запуску
  ініціалізація не очищає наявні ставки.
