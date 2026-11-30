# MedTrackRemind

![Tests](https://github.com/ShirinAis/MedTrackRemind/actions/workflows/tests.yml/badge.svg)

Дәрілердің үйлесімділігін тексеретін ақылды еске салғыш (Java ООП, 9-нұсқа, 2 студент).
Қолданушы дәрі қабылдау кестесін жүргізеді. Егер екі дәрі бір-біріне үйлеспесе, жүйе бірден дабыл береді.

## Мүмкіндіктер
- Дәрілерді, дозалау түрлерін (таблетка, инъекция, тамшы) және қабылдау кестесін SQLite базасында сақтау
- Үйлеспейтін дәрі жұптарының графы
- Фондық ағын базаны әр секунд сайын тексереді: жаңа қайшылық қосылса, дереу дабыл береді
- Екі дәрі де кестеде тұрса, «қауіпті» дабыл
- Дәрі қабылдайтын уақыт келгенде еске салу (фондық ағын)

## Архитектура
```
cli       Main                                     (консоль мәзірі)
reminder  ConflictMonitor, ReminderService,
          ReminderListener (Observer)              (фондық ағындар, дабыл)
graph     InteractionGraph: Map<Drug, Set<Drug>>   (қайшылық графы)
model     Drug (Builder), Dosage (Tablet/Injection/Drops), DosageFactory, ScheduleEntry
db        Database, DrugRepository, InteractionRepository, ScheduleRepository  (SQLite/JDBC)
```
Жоғарыдағы қабат төменгісін шақырады.

## Қолданылған технологиялар мен үлгілер
Java 17+, Maven, SQLite (JDBC), JUnit 5.
Үлгілер: Builder, Observer, Factory. Тақырыптар: инкапсуляция, полиморфизм, интерфейстер, коллекциялар (Map/Set), Stream/Lambda, көп ағындылық, JDBC.

## Рөлдер
| Студент | Бөлігі |
|---|---|
| 1-студент | `Drug` + Builder, `InteractionGraph`, SQLite/JDBC (`Database`, `DrugRepository`, `InteractionRepository`), `DrugAndGraphTest`, `DatabaseTest`, `Benchmark` |
| 2-студент | `Dosage` түрлері, `DosageFactory`, `ScheduleEntry`, `ScheduleRepository`, Observer (`ReminderListener`, `ConsoleNotifier`), `ReminderService`, `ConflictMonitor`, `Main`, `DosageTest`, `ConflictMonitorTest` |

## Іске қосу
Талап: JDK 17+ және Maven.
```
mvn test
mvn compile exec:java
```
Мәзірде: 1 дәрі қосу, 2 үйлеспейтін жұп қосу, 3 кестеге қосу, 4 кесте, 5 жұптар, 6 кестедегі қайшылықтарды тексеру.

### Веб нұсқа
```
mvn compile exec:java -Dexec.mainClass=medtrack.web.WebServer
```
Браузерде http://127.0.0.1:8765 ашыңыз. Сол базамен (`medtrack.db`) жұмыс істейді: кесте, қайшылықтар,
дәрілер мен жұптар бір бетте; фондық ағындардың дабылдары бетте жедел шығады (`WebNotifier`, Observer).
Сервер JDK-дағы `com.sun.net.httpserver` негізінде, қосымша тәуелділік жоқ; бет `src/main/resources/web/`.

## Тесттер
`mvn test`: 19 JUnit-тест (DrugAndGraphTest 6, DatabaseTest 5, DosageTest 4, ConflictMonitorTest 4).
Толық нәтиже: [TEST_RESULTS.md](TEST_RESULTS.md).

## Өнімділікті өлшеу
```
mvn compile exec:java -Dexec.mainClass=medtrack.Benchmark
java -XX:StartFlightRecording=duration=30s,filename=rec.jfr -cp target/classes medtrack.Benchmark
```
Бенчмарк графқа 100 000 жұп қосып, іздеу уақытын өлшейді.

## Қауіпсіздік
Барлық SQL сұрау `PreparedStatement` арқылы жүреді (SQL-инъекциядан қорғау тесттелген), ресурстар `try-with-resources` арқылы жабылады, кодта құпиясөз немесе API-кілт жоқ.

## Қорғау сценарийі
1. `mvn compile exec:java` арқылы бағдарламаны іске қосыңыз (мәзір ашық тұрады).
2. Оқытушы базаға жаңа үйлеспейтін жұп қосады (мәзірде 2-пункт немесе тікелей `INSERT INTO interactions(drug_a, drug_b) VALUES('aspirin','warfarin');`).
3. Фондық ағын ~1 секундта жаңа жұпты тауып, дабыл береді. Екі дәрі де кестеде тұрса, `[!!! ДАБЫЛ]`, әйтпесе `[ЕСКЕРТУ]`.

## Как запустить (на русском)

Docker не нужен: приложение запускается напрямую через Java, база `medtrack.db` (SQLite) создаётся сама в папке проекта.

### 1. Что установить
- **JDK 17 или новее.** Проверка: `java -version`.
- **Maven.** Проверка: `mvn -v`.
  - macOS: `brew install openjdk@17 maven`
  - Windows: установить JDK с https://adoptium.net и Maven с https://maven.apache.org/download.cgi, добавить их `bin` в `PATH`.
  - Linux (Ubuntu): `sudo apt install openjdk-17-jdk maven`

### 2. Веб-версия (в браузере)
В папке проекта выполните:
```
mvn compile exec:java -Dexec.mainClass=medtrack.web.WebServer
```
В Windows PowerShell параметр берётся в кавычки, иначе PowerShell режет его по точке и запускается консольная версия:
```
mvn compile exec:java "-Dexec.mainClass=medtrack.web.WebServer"
```
В терминале появится `MedTrackRemind: http://127.0.0.1:8765`. Откройте этот адрес в браузере.
На странице: расписание на сегодня, ближайший приём, конфликты в расписании, добавление лекарств,
несовместимых пар и записей в расписание. Тревоги фонового монитора всплывают на странице сразу.
Остановить сервер: `Ctrl+C` в терминале.

Если порт 8765 занят, появится ошибка `Address already in use`: закройте программу, которая его держит,
или поменяйте `PORT` в `src/main/java/medtrack/web/WebServer.java`.

### 3. Консольная версия (в терминале)
```
mvn compile exec:java
```
Меню: 1 добавить лекарство, 2 добавить несовместимую пару, 3 добавить в расписание, 4 расписание,
5 пары, 6 проверить конфликты в расписании, 0 выход.

Обе версии работают с одной базой `medtrack.db`: что добавлено в одной, видно в другой.

### 4. Тесты
```
mvn test
```
