# Онлайн-аукціон

Локальний вебзастосунок Python для перегляду й керування ставками лоту
«Вінтажний годинник» за шаблоном MVC. Модель зберігає правила предметної
області та синхронізує ставки зі SQLite через протокол
`IBidPersistenceService`; `OnlineAuctionController` координує модель і
`OnlineAuctionWebView`; вигляд перетворює модельні результати на HTTP-відповіді.
Flask ізольований у `FlaskWebServer`, а SQL — у
`SqliteBidPersistenceService`.

## Налаштування та запуск

Для Windows і PowerShell потрібні Python 3.15 і доступ до команди `py`.

```powershell
py -3.15 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m onlineauction.main
```

Повна перевірка тестами:

```powershell
python -m pytest
```

Сервер працює на `http://localhost:8080/`. Дані зберігаються у
`data/onlineauction.db`; каталог `data/` не включається до Git.

## HTTP-маршрути

| Метод і шлях | Призначення | Успіх |
|---|---|---|
| `GET /api/onlineauction` | Повертає список ставок у JSON | `200` |
| `POST /api/onlineauction` | Додає ставку з JSON | `201` |
| `PUT /api/onlineauction/{id}` | Виправляє ставку за `bidId` | `200` |
| `DELETE /api/onlineauction/{id}` | Видаляє ставку за `bidId` | `200` |

Відповіді містять українське JSON-поле `message`. Невалідні дані повертають
`400`, відсутня ставка — `404`, заборонена зміна найвищої ставки — `409`,
помилка сховища — `500`.

## Правила ставок

- `bidId`, `bidderId` та `bidderName` обов’язкові й непорожні; `bidId`
  унікальний у базі даних.
- `amount` має бути числом, більшим за нуль і не нижчим за стартову ціну
  `100.00`.
- Час `submittedAt` створюється сервером і не змінюється під час виправлення.
- Виправляти можна лише суму та дані учасника; `bidId` незмінний.
- Найвищу ставку заборонено виправляти або видаляти.
- Після успішної зміни вебсторінка повторно завантажує список із сервера.

## Архітектура та документація

- **Модель**: `Lot`, `Bid`, `Bidder`, `IBidPersistenceService` і
  `BidOperationResult`; SQL — лише в `SqliteBidPersistenceService`.
- **Вигляд**: `OnlineAuctionWebView`, `OnlineAuctionWebResponse` і статичні
  `index.html`, `script.js`, `style.css`.
- **Контролер**: `OnlineAuctionController`.
- **Інфраструктура**: `WebServer`, `FlaskWebServer`,
  `SqliteBidPersistenceService` і модульний корінь `main`.

Java-джерела збережено лише як історичне джерело в `legacy-java/`.
Оновлені діаграми: `docs/class.mmd`, `docs/sequence.mmd`, `docs/state.mmd` і
`docs/component.puml`; CRC-картки наведено в `docs/crc.md`.
