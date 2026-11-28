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
