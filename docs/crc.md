# CRC-картки Python-версії

| Клас | Обов’язки | Співвиконавці |
|---|---|---|
| AuctionParticipant | Зберігати спільні дані учасника та перевіряти непорожні значення | Bidder, Seller, Moderator |
| Seller | Керувати власними лотами та аукціонними операціями | Lot, Auction |
| Bidder | Зберігати історію ставок і подавати ставки | Auction, Bid |
| Moderator | Схвалювати або відхиляти аукціони | Auction, Lot |
| ITradingRules | Описувати перевірку можливості операції | Moderator |
| IAcquiringService | Описувати симульоване списання коштів | Auction, AcquiringService |
| AcquiringService | Виводити повідомлення про симульоване списання | Bidder |
| AuctionStatus | Описувати наявні стани аукціону | Auction |
| Auction | Керувати життєвим циклом і правилами ставок | Lot, Bidder, IAcquiringService |
| Lot | Керувати ставками та звертатися до сховища | Bid, Bidder, IBidPersistenceService |
| Bid | Зберігати незмінні дані ставки | Bidder |
| BidRecord | Переносити дані ставки між шарами | Bid, Lot |
| BidOperationResult | Описувати модельний успіх або відмову | Lot, Controller |
| IBidPersistenceService | Описувати CRUD-контракт сховища | Lot, SqliteBidPersistenceService |
| BidPersistenceException | Описувати помилку сховища | SqliteBidPersistenceService |
| OnlineAuctionController | Делегувати операції моделі та вигляду | Lot, OnlineAuctionWebView |
| OnlineAuctionWebView | Перетворювати модельні результати на HTTP-відповіді | OnlineAuctionController |
| OnlineAuctionWebResponse | Зберігати HTTP-код і тіло | WebView |
| WebServer | Описувати запуск локального сервера | FlaskWebServer |
| FlaskWebServer | Оголошувати маршрути, JSON і статичні ресурси | Controller, Flask |
| SqliteBidPersistenceService | Виконувати SQL і сумісну ініціалізацію SQLite | sqlite3.Connection, BidRecord |
| Main | Створювати й вручну зв'язувати всі залежності | Lot, SQLite, Controller, FlaskWebServer |
