# Перевірка Python-версії

Інструкція призначена для PowerShell у корені репозиторію після реалізації.
Тести не використовують постійний файл `data/onlineauction.db`.

## Середовище й тести

```powershell
python --version
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m pytest
```

Очікується Python 3.15.3, встановлення Flask 3.1.3 та pytest 9.2.0 і успішний
запуск тестового набору. Тести сховища створюють тимчасову або in-memory
SQLite-базу; їхній результат не залежить від користувацьких даних.

## Одноразове перенесення бази

Перед першим запуском перевірте старий і новий шляхи:

```powershell
Test-Path .\target\onlineauction.db
Test-Path .\data\onlineauction.db
```

Якщо існує лише `target/onlineauction.db`, під час реалізації одноразово
перемістіть його до `data/onlineauction.db` без зміни вмісту. Якщо наявні
обидва файли, не змінюйте й не зливайте їх; зупиніть перенесення та повідомте
розробника. Python-застосунок не виконує автоматичного переміщення чи злиття.

## Запуск та ручна перевірка

```powershell
python -m onlineauction.main
```

Очікується повідомлення про запуск на `http://localhost:8080/`. Відкрийте
сторінку, перевірте список, додавання, виправлення й видалення ставки. Для
ручної перевірки API:

```powershell
$base = 'http://localhost:8080'
Invoke-RestMethod "$base/api/onlineauction"

$body = '{"bidId":"bid-001","amount":125.00,"bidderId":"bidder-001","bidderName":"Олена"}'
Invoke-RestMethod -Uri "$base/api/onlineauction" -Method Post `
  -ContentType 'application/json; charset=utf-8' -Body $body

Invoke-RestMethod "$base/api/onlineauction"
```

Переконайтеся, що сума у відповіді є JSON-числом, час подання — ISO-рядком
без часового поясу, а GET зберігає порядок додавання. Перевірте також кожен
маршрутний код відмови й текст повідомлення за
[HTTP-контрактом](contracts/http-api.md), відсутність змін стану після відмов,
віддачу незмінених статичних файлів та запуск тестів без постійної бази.
