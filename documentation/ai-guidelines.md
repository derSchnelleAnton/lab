# AI Guidelines – Das verrückte Labyrinth (Gruppe 3)

Stand 15.12.2026. Regeln für Code, Tests und den Einsatz von KI. Gilt für alle Teammitglieder und für die Agenten Planner, Coder, Reviewer und Quality Assurance.
Jede Regel hat eine ID. Befunde und Rückfragen nennen immer diese ID.

## Projektstruktur und Quellen

| Bereich | Ort im Repository | Paket |
|---|---|---|
| Messaging | `common/` | `edu.mci.labgroup3.common.protocol.messages` |
| Domain | `common/` | `edu.mci.labgroup3.common.domain`, `edu.mci.labgroup3.common.model` |
| Spielserver | `gameserver/` | `edu.mci.labgroup3.gameserver` |
| Client | `player-client/` | `edu.mci.labgroup3.player_client` |

| Quelle | Pfad |
|---|---|
| Schnittstelle WebSocket | `lab-protocol/api/asyncapi.yaml` (Git-Submodule, vorher `git submodule update --init`) |
| Schnittstelle REST (Verzeichnisserver) | `lab-protocol/api/openapi.yaml` |
| Integrationshinweise und Versionswechsel | `lab-protocol/api/INTEGRATION.md` |
| Pflichtenheft | `documentation/pflichtenheft_2026-10-25.pdf` |
| Architekturdiagramme | `documentation/diagram_*.md` |

Stack: Java 25, Spring Boot 4, Maven (Multi-Modul), Vaadin 25, Jackson 3, Lombok, JUnit 5.

## 0 Geltung und Vorrang (GEN)

- **GEN-01** Bei Widersprüchen gilt: 1. Schnittstellendokumentation in `lab-protocol/api/`, 2. Pflichtenheft, 3. diese Guidelines, 4. Vorschläge eines Agenten.
- **GEN-02** Code, Konfiguration, Tests, Logs, Commits und Eingaben an externe KI-Dienste enthalten keine Zugangsdaten, Tokens oder vertraulichen Daten. Das Repository ist öffentlich.
- **GEN-03** Der Team-Key für den Verzeichnisserver (`X-API-Key`) wird nur über eine Umgebungsvariable gelesen. Er steht in keiner Datei im Repository, auch nicht in `application.properties`.
- **GEN-04** Neue Abhängigkeiten in einer `pom.xml` werden nur nach Teamentscheidung aufgenommen.
- **GEN-05** Sprachstand ist Java 25 ohne Preview-Features.
- **GEN-06** Kann eine Regel nicht eingehalten werden, bricht der Agent ab und meldet Regel-ID und Grund. Er umgeht die Regel nicht.
- **GEN-07** Befunde von Reviewer und Quality Assurance haben das Format `[REGEL-ID] Datei:Zeile – Befund – Änderungsvorschlag`.

## 1 Benennung (NAM)

- **NAM-01** Bezeichner, Kommentare, Javadoc und Testbeschreibungen sind englisch. Namen aus der Schnittstellendokumentation werden unverändert übernommen.
- **NAM-02** Klassen, Interfaces, Enums und Records: UpperCamelCase, Substantiv (`Board`, `GameServer`). Interfaces tragen kein Präfix `I`.
- **NAM-03** Methoden: lowerCamelCase, beginnen mit einem Verb und benennen, was sie tun.
- **NAM-04** Boolesche Methoden, Felder und Variablen beginnen mit `is`, `has`, `can` oder `should`.
- **NAM-05** Konstanten (`static final`, unveränderlich): UPPER_SNAKE_CASE.
- **NAM-06** Pakete: Kleinbuchstaben, Wortgrenzen mit Unterstrich (`player_client`, `ws_server`).
- **NAM-07** Keine Abkürzungen außer `id`, `dto`, `url`, `json`, `ai`, `ws`, `rest`, `rows`/`cols`. Ein-Buchstaben-Namen nur als Schleifenindex und in einzeiligen Lambdas.
- **NAM-08** Nachrichtenklassen: Klassenname = Nachrichtentyp in UpperCamelCase (`PUSH_TILE` → `PushTile`), Konstante `TYPE` mit dem Typ-String, Nutzdaten als verschachtelte Klasse `<Name>Data`. Jede neue Nachricht wird in `@JsonSubTypes` von `WSClientSendable` bzw. `WSServerSendable` eingetragen.

```java
// Wrong (NAM-03, NAM-07)
void spielSim(Game g) { … }
boolean valid(Move m) { … }

// Right
void advanceToNextPlayer(Game game) { … }
boolean isValidMove(Move move) { … }
```

## 2 Formatierung (FMT)

- **FMT-01** Einrückung: 4 Leerzeichen, keine Tabs.
- **FMT-02** Maximale Zeilenlänge: 120 Zeichen.
- **FMT-03** Geschweifte Klammern stehen am Ende der öffnenden Zeile und werden auch bei einzeiligen `if`, `else`, `for` und `while` gesetzt.
- **FMT-04** Eine Anweisung pro Zeile. Eine Top-Level-Klasse pro Datei.
- **FMT-05** Keine Wildcard-Imports, keine ungenutzten Imports. Reihenfolge der Import-Blöcke: statische Imports, `java.*`, Drittbibliotheken, `edu.mci.labgroup3.*`, je durch eine Leerzeile getrennt.
- **FMT-06** Dateien sind UTF-8-kodiert, haben Zeilenende LF und enden mit einem Zeilenumbruch.
- **FMT-07** Reihenfolge in einer Klasse: Konstanten, Felder, Konstruktoren, öffentliche Methoden, private Methoden.

## 3 Kommentare und Dokumentation (DOC)

- **DOC-01** Jede öffentliche Klasse und jede öffentliche Methode hat Javadoc mit Zweck sowie `@param`, `@return` und `@throws`, soweit zutreffend. Ausgenommen sind Methoden mit `@Override`, von Lombok erzeugte Methoden und Testklassen.
- **DOC-02** Kommentare erklären, warum etwas so gelöst ist, nicht was der Code tut.
- **DOC-03** Auskommentierter Code wird nicht committet.
- **DOC-04** `TODO` nur mit Jira-Ticket: `// TODO(SCRUM-47): description`.
- **DOC-05** Setzt eine Klasse oder Methode eine Anforderung um, nennt das Javadoc die Anforderungs-ID (`Implements FA-02.`).

## 4 Fehlerbehandlung (ERR)

- **ERR-01** Kein leerer `catch`-Block. Jede gefangene Exception wird behandelt, geloggt oder mit Ursache weitergeworfen.
- **ERR-02** Beim Weiterwerfen bleibt die Ursache erhalten: `throw new XyzException("…", e)`.
- **ERR-03** `Exception`, `RuntimeException` und `Throwable` werden nur an Systemgrenzen gefangen: Eingang einer WebSocket- oder REST-Nachricht und Einstiegspunkt eines Threads.
- **ERR-04** Ungültige Argumente: `IllegalArgumentException`. Aufruf im falschen Zustand: `IllegalStateException`. Ein Regelverstoß, der beim Client als Nachricht `ERROR` ankommt, wird als Exception mit dem passenden `ErrorCode` aus `edu.mci.labgroup3.common.model` signalisiert.
- **ERR-05** Auf ungültige Spielzüge und Protokollverstöße reagiert der Spielserver genau so, wie `asyncapi.yaml` es festlegt (Fehlercode, Nachricht, ggf. Trennung). Der Spielzustand bleibt dabei unverändert, der Prozess läuft weiter (RA-04, SA-01).
- **ERR-06** Ausfall, Rauswurf oder Abbruch eines Clients beendet nicht die Partie der übrigen Spieler.
- **ERR-07** Methoden geben für Collections nie `null` zurück, sondern eine leere Collection. Ein möglicherweise fehlender Einzelwert wird als `Optional<T>` zurückgegeben.
- **ERR-08** Eingaben werden an der Modulgrenze validiert: bei der Deserialisierung, bei Benutzernamen (Länge, erlaubte Zeichen, Doppelungen) und bei Konfigurationswerten.

```java
// Wrong (ERR-01, ERR-03 inside game logic)
try {
    board.push(push);
} catch (Exception e) {
}

// Right (system boundary: incoming message)
try {
    moveHandler.handle(playerId, message);
} catch (RuleViolationException e) {
    log.warn("Move rejected: player={}, type={}, code={}", playerId, message.getType(), e.getErrorCode());
    sender.sendError(playerId, e.getErrorCode());
}
```

## 5 Logging (LOG)

- **LOG-01** Geloggt wird nur über SLF4J, per Lombok `@Slf4j`. `System.out`, `System.err` und `printStackTrace()` werden nicht verwendet.
- **LOG-02** Log-Meldungen verwenden Platzhalter `{}`, keine String-Verkettung.
- **LOG-03** Level: ERROR = Fehler, der eine Partie oder den Prozess beeinträchtigt. WARN = abgelehnte oder verworfene Eingabe. INFO = Spielaktion und Lebenszyklus. DEBUG = Details zur Fehlersuche.
- **LOG-04** Jede Spielaktion, auch ein abgelehnter Spielzug, erzeugt einen Logeintrag mit Zeit, Spieler, Aktion und Ergebnis (SA-01, SA-09).
- **LOG-05** Der Spielverlauf jeder Partie wird in einer eigenen Logdatei protokolliert.
- **LOG-06** Kennungstokens für die Wiederanmeldung und der Team-Key werden nie geloggt.

## 6 Tests (TST)

- **TST-01** Unit-Tests: Klassenname endet auf `Test`, Ausführung mit `mvn test` (Surefire). Integrationstests: Klassenname endet auf `IT`, Ausführung mit `mvn verify` (Failsafe). Das Suffix `Tests` wird nicht verwendet.
- **TST-02** Testframework ist JUnit 5. Mocks werden ausschließlich mit Mockito erstellt.
- **TST-03** Definition of Done: Eine Funktion ist erst fertig, wenn begleitende Unit-Tests existieren und bestanden sind.
- **TST-04** Jeder Test nennt in `@DisplayName` zuerst die Anforderungs-ID und beschreibt dann das erwartete Verhalten: `@DisplayName("FA-02: board rejects even dimensions")`.
- **TST-05** Tests prüfen das Verhalten, das die Anforderung beschreibt, nicht die eigene Implementierung. Erwartete Werte stammen aus der Anforderung oder der Schnittstellendokumentation, nie aus einem Lauf des Codes.
- **TST-06** Jeder Test prüft genau ein Verhalten und enthält mindestens eine Assertion. Vorbereitung, Ausführung und Prüfung sind durch Leerzeilen getrennt.
- **TST-07** Pro Anforderung werden mindestens der Normalfall, die Grenzwerte und ein ungültiger Fall getestet. Gleichartige Fälle stehen als `@ParameterizedTest` mit `@CsvSource` oder `@MethodSource`.
- **TST-08** Unit-Tests nutzen kein Netzwerk und kein `Thread.sleep`.
- **TST-09** Zeitkritische Anforderungen (LA-01 bis LA-04, PA-01 bis PA-06) werden in Millisekunden gemessen und gegen den Schwellenwert der Anforderung geprüft.
- **TST-10** Tests und Implementierung einer Anforderung entstehen in einem gemeinsamen Branch `feature/…` mit einem Ticket (TDD). Zuerst committet ein Mensch die Tests in Commits vom Typ `test`, die nur Dateien unter `src/test/` ändern. Die Implementierung folgt in eigenen Commits, die keine Datei unter `src/test/` ändern. Muss ein Test danach geändert werden, geschieht das wieder in einem eigenen `test`-Commit eines Menschen, begründet in der PR-Beschreibung. Ein Commit, der Dateien unter `src/test/` und außerhalb davon zugleich ändert, ist nicht zulässig. Nach den Test-Commits ist die CI des Branches erwartungsgemäß rot; grün sein muss sie vor dem Merge (GIT-05).
  Übergang: In `feature/domain-brett` und `feature/domain-konfiguration` wurden die Tests durch Mergen der früheren Branches `test/domain-brett` und `test/domain-konfiguration` übernommen. Für diese beiden Branches gilt TST-10, nur die Reihenfolge von Test- und Implementierungs-Commits wird nicht geprüft. Die beiden `test/…`-Branches werden nach dem Merge gelöscht.
- **TST-11** Agenten ändern, löschen oder deaktivieren keine Tests (auch nicht per `@Disabled`), um einen Build grün zu bekommen. Ist ein Test vermutlich falsch, bricht der Agent ab und meldet Testklasse und Anforderungs-ID (GEN-06).
- **TST-12** Produktivcode enthält keine Sonderbehandlung für Testfälle und keine fest eingetragenen Erwartungswerte aus Tests.
- **TST-13** Coverage-Ziel: mindestens 70 % in unkritischen und 90 % in kritischen Bereichen (Messaging, Zugvalidierung). Dort gilt zusätzlich die PIT-Schwelle aus der CI.

```java
// Wrong (TST-04, TST-05: no ID, expectation taken from the implementation)
@Test
void test1() {
    assertEquals(board.computeSpare(), board.computeSpare());
}

// Right
@ParameterizedTest(name = "{0} x {1}")
@CsvSource({"1, 7", "7, 1", "17, 7"})
@DisplayName("FA-02: board rejects dimensions outside 3 to 15")
void rejectsOutOfRangeDimensions(int rows, int cols) {
    assertThrows(IllegalArgumentException.class, () -> Board.createInitial(rows, cols));
}
```

## 7 Architektur und Modulgrenzen (ARC)

- **ARC-01** Zuständigkeiten: Messaging = Nachrichtenklassen und Serialisierung. Domain = Spielmodell und Spiellogik, gemeinsam für Client und Spielserver. Spielserver = Spielablauf, Regeldurchsetzung, Verbindungen, Anmeldung am Verzeichnisserver. Client = Vaadin-Oberfläche und KI-Spieler.
- **ARC-02** `gameserver` und `player-client` hängen nur von `common` ab, nie voneinander. `common` hängt von keinem anderen Modul ab. Zugriff erfolgt nur über öffentliche Typen und definierte Schnittstellen.
- **ARC-03** Spielregeln werden ausschließlich auf dem Spielserver durchgesetzt (SA-03, SA-10). Der Client darf Züge vorab prüfen; verbindlich ist nur die Entscheidung des Servers.
- **ARC-04** Nachrichtenformate, Endpunkt `/game` und Abläufe entsprechen exakt `asyncapi.yaml` und `openapi.yaml`. Es gibt keine eigenen Nachrichtentypen, Felder oder Endpunkte (KA-01, KA-02).
- **ARC-05** JSON läuft ausschließlich über Jackson 3: Databind aus `tools.jackson.*`, Annotationen aus `com.fasterxml.jackson.annotation.*`. Imports aus `com.fasterxml.jackson.databind` werden nicht verwendet.
- **ARC-06** Spring-Abhängigkeiten werden per Konstruktor-Injection übergeben (Lombok `@RequiredArgsConstructor` erlaubt). Feld-Injection mit `@Autowired` wird nicht verwendet.
- **ARC-07** Jede Aktion wird serverseitig genau einem Spieler zugeordnet. Schatzkarten eines Spielers werden nur an diesen Spieler gesendet, nie als Broadcast.

```java
// Wrong (ARC-06)
@Autowired
private MoveValidator validator;

// Right
@Service
@RequiredArgsConstructor
public class MoveHandler {
    private final MoveValidator validator;
}
```

## 8 Git (GIT)

- **GIT-01** Branch-Präfixe: `feature/`, `chore/`, `docs/`, `hotfix/`. Branches mit dem Präfix `test/` werden nicht mehr angelegt (TST-10). Name: `<präfix>/<BEREICH>_SCRUM_<nr>_<Kurzbeschreibung>`, z. B. `feature/DOMAIN_SCRUM_47_Board`. BEREICH ist `MESSAGING`, `DOMAIN`, `SERVER` oder `CLIENT`.
- **GIT-02** Commit-Nachricht: `<typ>: <BEREICH> - SCRUM-<nr> - <Beschreibung>`, z. B. `test: DOMAIN - SCRUM-46 - Unit tests for board model`. `<typ>` entspricht dem Branch-Präfix ohne Schrägstrich. Ausnahme: Commits mit Tests haben auf `feature/…`-Branches den Typ `test` (TST-10).
- **GIT-03** Auf `main` wird nur per Pull Request gemergt. Kein direkter Push, kein Force-Push auf `main`.
- **GIT-04** Vor jedem Merge wird der aktuelle `main` in den Arbeitsbranch gepullt. Konflikte werden im Arbeitsbranch gelöst.
- **GIT-05** Gemergt wird nur bei grüner CI und erteilten Freigaben: Code-Review durch eine zweite Person, bei Änderungen unter `src/test/` zusätzlich die QA-Freigabe eines Code-Owners.
- **GIT-06** Die PR-Beschreibung nennt die Anforderungs-IDs, das Jira-Ticket sowie das eingesetzte KI-Werkzeug und Modell.
- **GIT-07** `.env`-Dateien, lokale Konfiguration mit Secrets und Build-Artefakte (`target/`) werden nicht committet.

## 9 KI-Einsatz (AI)

- **AI-01** Ablauf pro Anforderung: 1. Ein Ticket, Branch `feature/…` vom aktuellen `main`. 2. Planner erstellt den Plan mit Testfällen, ein Mensch bestätigt ihn. 3. Ein Mensch schreibt die Tests und committet sie (TST-10). 4. Coder implementiert gegen diese Tests, bis `mvn verify` grün ist, ohne eine Datei unter `src/test/` zu ändern. 5. Reviewer-Agent, danach Code-Review durch eine zweite Person und QA-Freigabe. 6. Merge nach GIT-05.
- **AI-02** Code und Tests stammen nie aus derselben Quelle: Schreibt die KI den Code, schreibt ein Mensch die Tests. Entwirft eine KI Tests, ist es ein anderes Modell als das, das danach implementiert, und ein Mensch prüft und committet sie.
- **AI-03** Der Reviewer-Agent läuft mit einem anderen Modell als der Coder und in einer neuen Sitzung ohne den Verlauf der Implementierung.
- **AI-04** Der Coder setzt nur einen vom Menschen bestätigten Plan um. Ist der Plan unklar oder widerspricht er der Schnittstelle, bricht er ab und fragt (GEN-06).
- **AI-05** Agenten pushen nicht auf `main`, mergen keine Pull Requests und ändern keine Branch-Protection-, CODEOWNERS- oder CI-Dateien ohne ausdrücklichen Auftrag.
- **AI-06** Wer KI-Code committet, hat ihn gelesen und verantwortet ihn. Das letzte Wort hat immer ein Mensch.
- **AI-07** Macht ein Agent denselben Fehler zweimal, wird dazu eine Regel in diese Datei aufgenommen. Regeln, die nicht mehr gebraucht werden, werden entfernt.
