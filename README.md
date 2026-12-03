# Lab12 — Загварт суурилсан тест ба мини model checker

**Оюутан:** Nyamod Nyamsuren (Н.Ням-од) · **Оюутны код:** B222270805
**Хичээл:** F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)
**Репо:** https://github.com/thenemoooo/Lab12-Model-based-testing-and-a-mini-model-checker

Даалгавар: лекц 12-ын хоёр санааг практикт хэрэгжүүлэх — (1) бохь зарагч машины FSM-ийг
Mermaid-аар зурж, загвараас **шилжилтийн 100%** хамралттай тестүүд гаргах; (2) ~30 мөр
Java-гаар **bounded model checker** бичиж, машины инвариантуудыг **бүх богино дараалал**
дээр шалгах. Starter кодод төлөвийн машины **нууц алдаа** суулгасан — шилжилтийн тестүүд
үүнийг алдаж, мини checker ЗААВАЛ олно.

## Ажлын орчин (командын гаралт)

```
$ java -version
java version "23.0.2" 2025-01-21
Java(TM) SE Runtime Environment (build 23.0.2+7-58)
Java HotSpot(TM) 64-Bit Server VM (build 23.0.2+7-58, mixed mode, sharing)

$ mvn -version
Apache Maven 3.9.12 (848fbb4bf2d427b72bdb2471c22fced7ebd9a7a1)
Maven home: /opt/homebrew/Cellar/maven/3.9.12/libexec
Java version: 25.0.2, vendor: Homebrew, runtime: /opt/homebrew/Cellar/openjdk/25.0.2/libexec/openjdk.jdk/Contents/Home
Default locale: en_MN, platform encoding: UTF-8
OS name: "mac os x", version: "26.5", arch: "aarch64", family: "mac"
```

> macOS (ашигласан орчин). Лаб Ubuntu-д зориулагдсан ч Maven/Java командууд ижил.
> JUnit 5 (Jupiter) 5.10.2, surefire 3.2.5, `maven.compiler.release=17`.

---

## Хэсэг A: FSM-ийг Mermaid-аар зурах

Спецификаци — `src/main/java/mn/edu/must/sqat/GumballMachine.java`-ын толгойн тайлбар
(төлөв, шилжилт, инвариантууд I1–I3).

```mermaid
stateDiagram-v2
    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]

    IDLE --> READY : insertCoin / hasCoin=true (true)
    IDLE --> IDLE : ejectCoin / үл тоомсорлоно, зоосгүй (false)
    IDLE --> IDLE : turnCrank / үл тоомсорлоно, бохьгүй (false)
    IDLE --> IDLE : refill [n > 0] / gumballs += n (true)

    READY --> READY : insertCoin / илүү зоос буцаана (false)
    READY --> IDLE : ejectCoin / зоос буцаана, hasCoin=false (true)
    READY --> IDLE : turnCrank [gumballs > 1] / бохь гаргана, hasCoin=false (true)
    READY --> SOLD_OUT : turnCrank [gumballs == 1] / бохь гаргана, hasCoin=false (true)
    READY --> READY : refill [n > 0] / gumballs += n (true)

    SOLD_OUT --> SOLD_OUT : insertCoin / зоосыг шууд буцаана (false)
    SOLD_OUT --> SOLD_OUT : ejectCoin / үл тоомсорлоно (false)
    SOLD_OUT --> SOLD_OUT : turnCrank / үл тоомсорлоно (false)
    SOLD_OUT --> IDLE : refill [n > 0] / gumballs += n, IDLE болно (true)

    note right of IDLE
        refill [n <= 0] / үлдэгдэл үл өөрчлөгдөнө, false — дурын төлөвөөс (13 шилжилтэд орохгүй, хүснэгтэд нэг мөрөөр)
    end note
```

**Шилжилтийн тоо: 13 (+ эхлэлийн 2 = 15 мөр).**
3 төлөв × 4 event = 12, дээр нь `READY + turnCrank` нь guard-аараа хоёр болж 13 болно:

- **IDLE: 4** — insertCoin, ejectCoin, turnCrank, refill
- **READY: 5** — insertCoin, ejectCoin, turnCrank `[gumballs > 1]`, turnCrank `[gumballs == 1]`, refill
- **SOLD_OUT: 4** — insertCoin, ejectCoin, turnCrank, refill

`refill(n <= 0)` (false, өөрчлөлтгүй) диаграм дээр тусгай мөрөөр бус, note-оор тэмдэглэв —
энэ нь шийдвэргүй guard бөгөөд 13 шилжилтийн тоонд орохгүй (хүснэгтэд нэмэлт мөрөөр байна).
Бүх үл тоомсорлох (өөр рүүгээ буцах) шилжилтүүдийг мөн тэмдэглэсэн.

---

## Нэмэлт даалгавар (AI өнцөг, заавал биш)

**Арга:** Хэсэг A-г бичихээс ӨМНӨ зөвхөн кодын толгойн тайлбарын текстийг (төлөв, шилжилт,
I1–I3) AI туслахад өгч, «Mermaid stateDiagram гарга» болон «энэ машинд байж болох
инвариантуудыг санал болго» гэж асуулсан. AI-д эх код, энэ лабын заавар, бусад файл
өгөөгүй (гүйцэтгэсэн гаралтыг тусдаа session-д авсан).

**Тулгалт (1) шилжилт алдсан уу, зохиосон уу:** AI ямар ч шилжилт зохиоогүй — 13 шилжилт
(+2 эхлэл) бүгд байсан, `IDLE 4 / READY 5 / SOLD_OUT 4` тоо нь бидийн зургатай яг таарсан.
Алдсан зүйлгүй, гэхдээ эхлэлийн мөрүүдэд event нэр (`new GumballMachine(n)`) бичээгүй зөвхөн
guard бичсэн байсан — бид нэрлэж нэмсэн.

**(2) guard-ууд:** AI `turnCrank`-ийг `READY --> IDLE : [gumballs > 1]` болон
`READY --> SOLD_OUT : [gumballs == 1]` гэж хоёр мөрөөр зөв хуваасан; `refill [n > 0]`,
`new GumballMachine(n) [n > 0]/[n == 0]` guard-ууд ч зөв. Сураггүй гарсан зүйлгүй.

**(3) үл тоомсорлох шилжилтүүд:** бүгдийг санасан — `IDLE + ejectCoin/turnCrank`,
`READY + insertCoin` (илүү зоос буцаана), `SOLD_OUT + insertCoin/ejectCoin/turnCrank`
гээд 7 self-loop бүгдээрээ байсан. Зөвхөн `refill(n <= 0)`-ийг зураагүй, гэхдээ үүнийг
АЛДААГҮЙ — AI тухайн мөрийг тусгайлан тэмдэглээд «нэмэвэл 16 болно, spec-д бичигдээгүй
тул үлдээв» гэж шалтгаантай тайлбарласан.

**Инвариантууд (I1–I3-тай харьцуулалт):** AI I1–I3-ийг давтан бичээгүй, харин **шинэ утгатай
(мөр хоорондын/цаг хугацааны) инвариант** олсон: `H7` — аль ч метод `false` буцаасан бол
`getState/hasCoin/getGumballs/getDispensed` дөрөв нь өөрчлөгдөхгүй (энэ нь шилжилтийн
self-loop-уудыг нэг бичлэгээр шалгана); `H2` — `dispensed + gumballs` хэзээ ч буурдаггүй
(turnCrank нэгээр хасаж нэгээр нэмдэг, refill нэмдэг); `H3` — `state == READY ⇒ gumballs >= 1`
(энэ нь turnCrank-ийн хоёр guard-ыг бүрэн бүрхэж байгааг баталгажөгдөг); `H6` —
`hasCoin == true` ба `gumballs == 0` хэзээ ч зэрэгцэж байж чадахгүй. Мөн AI 6 зохиомол
(invariant биш) саналыг утгачлан татаж (жишээ: `SOLD_OUT ⇒ dispensed > 0`, `dispensed == gumballs`)
яагаад үнэн биш болохыг баталсан — энэ нь бидэнд «ямар инвариант буруу сонгогдох вэ» гэдгийг
харуулсан. Нэмэлтээр: AI-ийн `H5/H6` бол I2+I3-аас гарах дүгнэлт тул бидийн checker-т нэмэлт
мэдээлэл өгөхгүй; харин **H7, H2, H3** бодитоор шинэ бөгөөд тэдгээрийн аль нэгээр ч
стартерын нууц алдаа (SOLD_OUT-д зоос «мартагдсан») баригдана — гэхдээ энэ лабын шаардлагаар
checker-т I1–I3-ийг л шалгана.

---

## Хэсэг B: Шилжилтийн 100% хамралттай тестүүд

Файл: `src/test/java/mn/edu/must/sqat/GumballMachineTest.java` — шилжилт бүрд **нэг**
тусдаа тест, тестийн нэр нь дорох хүснэгтийн сүүлийн баганад **бодит байгаа метод нэр**.

| № | Эх төлөв | Event | Guard | Очих төлөв / үр дүн | Тестийн нэр (метод) |
|---|---|---|---|---|---|
| 0 | `[*]` | `new GumballMachine(n)` | `n > 0` | `IDLE` | `newMachineWithGumballsStartsIdle` |
| 1 | `[*]` | `new GumballMachine(n)` | `n == 0` | `SOLD_OUT` | `newMachineWithZeroGumballsStartsSoldOut` |
| 2 | `IDLE` | `insertCoin` | `true` | `READY` (true) | `insertCoinFromIdleGoesReady` |
| 3 | `IDLE` | `ejectCoin` | `true` | `IDLE` — үл тоомсорлоно (false) | `ejectCoinFromIdleIsIgnored` |
| 4 | `IDLE` | `turnCrank` | `true` | `IDLE` — үл тоомсорлоно (false) | `turnCrankFromIdleIsIgnored` |
| 5 | `IDLE` | `refill` | `n > 0` | `IDLE`, `gumballs += n` (true) | `refillFromIdleAddsGumballs` |
| 6 | `READY` | `insertCoin` | `true` | `READY` — илүү зоос буцаана (false) | `insertCoinFromReadyIsIgnoredAndKeepsState` |
| 7 | `READY` | `ejectCoin` | `true` | `IDLE`, зоос буцна (true) | `ejectCoinFromReadyReturnsCoinAndGoesIdle` |
| 8 | `READY` | `turnCrank` | `gumballs > 1` | `IDLE`, бохь гаргана (true) | `turnCrankFromReadyWithMoreGumballsGoesIdle` |
| 9 | `READY` | `turnCrank` | `gumballs == 1` | `SOLD_OUT`, бохь гаргана (true) | `turnCrankFromReadyWithLastGumballGoesSoldOut` |
| 10 | `READY` | `refill` | `n > 0` | `READY`, `gumballs += n` (true) | `refillFromReadyAddsGumballs` |
| 11 | `SOLD_OUT` | `insertCoin` | `true` | `SOLD_OUT` — зоос шууд буцна (false) | `insertCoinFromSoldOutIsRejected` |
| 12 | `SOLD_OUT` | `ejectCoin` | `true` | `SOLD_OUT` — үл тоомсорлоно (false) | `ejectCoinFromSoldOutIsIgnored` |
| 13 | `SOLD_OUT` | `turnCrank` | `true` | `SOLD_OUT` — үл тоомсорлоно (false) | `turnCrankFromSoldOutIsIgnored` |
| 14 | `SOLD_OUT` | `refill` | `n > 0` | `IDLE`, `gumballs += n` (true) | `refillFromSoldOutRestartsMachine` |

Нэмэлт мөр (13 шилжилтийн тоонд **орохгүй** — шийдвэргүй guard, хүснэгтэд нэг мөрөөр):

| № | Эх төлөв | Event | Guard | Очих төлөв / үр дүн | Тестийн нэр |
|---|---|---|---|---|---|
| + | дурын | `refill` | `n <= 0` | өөрчлөлтгүй, `gumballs` хэвээр (false) | `refillWithNonPositiveNIsRejected` |

Нийт **16 тест** (15 мөр + 1 нэмэлт мөр) — энэ нь **Хэсэг B-ийн үеийн** тоо (`results/mvn-test-B.txt`-тэй
таарна); D1-д 1 регресс тест нэмэгдэж, эцсийн `mvn clean test` нь `GumballMachineTest` 17 +
`ExplorerTest` 1 = **18 тест** болно (Д хэсэг үзнэ). Тест бүр: богино бэлтгэл (тухайн төлөвт
хүргэнэ) → event дуудалт → assert (очих төлөв, буцах утга, `getGumballs()`, `getDispensed()`, зарим
тохиолдолд `hasCoin()`). Нэг аварга тест биш, шилжилт бүр тусдаа, нэрэндээ шилжилтээ тусгасан.

**Гаралт:** `results/mvn-test-B.txt` → `Tests run: 16, Failures: 0, Errors: 0` + `BUILD SUCCESS`.

### Юу батлав / юу баталсангүй (2–3 өгүүлбэр)

Эдгээр тестүүд **FSM-ийн шилжилтийн 100% хамралтыг** баталж байна: диаграмын 13 шилжилт + эхлэлийн 2 + `refill(n <= 0)`-ийн нэмэлт мөр бүгдээрээ тусдаа тестээр дамжин, очих төлөв, буцах утга, үлдэгдэл/`dispensed` тоо заавал шалгагдана. Өөрөөр хэлбэл «спецификацт дурдсан шилжилт бүр бодитоор ажиллаж, зориулсан утга буцаж байна» гэдэг нь баталгаажсан. Гэхдээ энэ **алдаагүй гэдэг баталгаа БИШ**: тестүүд зөвхөн шилжилтийн контракт (target state, return, counter) шалгасан тул **инвариантууд I1–I3-ийг** (ялангуяа `hasCoin`-ийн төлөвийг) болон бүх дарааллын дамжин үүсэх нөхцөлийг шалгаж чадахгүй — үүнийг Хэсэг C-ийн bounded checker шалгана.

---

## Хэсэг C: Мини bounded model checker

Файл: `src/test/java/mn/edu/must/sqat/ExplorerTest.java` — JUnit тест хэлбэрээр бичсэн
bounded model checker (bagsh `mvn test`-ээр ажиллуулна). Гүнийг **0 → 5** гэж ӨСГӨЖ
хайн (iterative deepening), тэгээд бүх дараалалд:

1. `events = [insertCoin, ejectCoin, turnCrank, refill(2)]` — 4 event;
2. эхлэх бохь = `0, 1, 3` (3 эхлэл);
3. `гүн 0..5` → `4^0 + 4^1 + ... + 4^5 = 1365` дараалал × 3 эхлэл = **4095 гүйцэтгэл**;
4. бүр үеэр (мөн эхлэлийн байдалд) I1–I3 шалгана: зөрчил бол дарааллыг тоолж,
   **эхнийхийг** (гүн өсөж байгаа тул хамгийн богино) хадгална; хайлтыг зогсоохгүй.

```bash
mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-bug.txt   # BUILD FAILURE + сөрөг жишээ
```

### Гаралт (`results/checker-bug.txt`)

```
гүн 0 : гүйцэтгэл 3     (4^0 × 3 = 3),     зөрчилтэй дараалал 0
гүн 1 : гүйцэтгэл 12    (4^1 × 3 = 12),    зөрчилтэй дараалал 0
гүн 2 : гүйцэтгэл 48    (4^2 × 3 = 48),    зөрчилтэй дараалал 1
гүн 3 : гүйцэтгэл 192   (4^3 × 3 = 192),   зөрчилтэй дараалал 7
гүн 4 : гүйцэтгэл 768   (4^4 × 3 = 768),   зөрчилтэй дараалал 36
гүн 5 : гүйцэтгэл 3072  (4^5 × 3 = 3072),  зөрчилтэй дараалал 166
ШАЛГАСАН ДАРААЛАЛЫН НИЙТ ТОО   : 4095   (3 × 1365; хоосон дараалал орсон — хоосон бус нь 4092)
НИЙТ ИНВАРИАНТ ШАЛГАЛТ        : 23211
ЗӨРЧИЛТЭЙ ДАРААЛАЛЫН ТОО       : 210
ХАМГИЙН БОГИНО СӨРӨГ ЖИШЭЭ     : эхний бохь=1 | дараалал=[insertCoin → turnCrank] | гүн=2 |
                                 I3: hasCoin == true <=> state == READY
                                 (бодит: hasCoin=true, state=SOLD_OUT)
Tests run: 1, Failures: 1 ... BUILD FAILURE
```

**Хамгийн богино сөрөг жишээ (counterexample):** эхний бохь = **1**, дараалал =
**`insertCoin → turnCrank`** (гүн = 2) → төлөв `SOLD_OUT` болно, `gumballs = 0`,
`dispensed = 1`, гэхдээ **`hasCoin()` хэвээр `true`** байна → **I3 зөрчигдөнө**.
Гүн 0, 1 дээр зөрчилгүй байгаа нь энэ нь үнэхээр хамгийн богино гэдгийг батална
(гүн 2-ын 48 дарааллаас зөвхөн 1 нь л зөрчилтэй).

### Яагаад Хэсэг B-ийн тестүүд үүнийг алдсан бэ?

Хэсэг B-ийн `turnCrankFromReadyWithLastGumballGoesSoldOut` (№9) тест зөвхөн **шийдвэрлэгдсэн
шилжилтийн контрактыг** асуусан: очих төлөв `SOLD_OUT`, буцах утга `true`,
`gumballs == 0`, `dispensed == 1` — эдгээр бүгд нь үнэн байсан тул тест ногоон. Тэр тест
`hasCoin()`-ийг assert хийгээгүй (шилжилтийн бичлэгт `hasCoin`-ийн талаар заавал бичээгүй),
мөн ямар ч тест `IDLE/READY/SOLD_OUT`-д хүрсэний дараа I3-г бүрэн дүйцүүлж шалгаагүй —
`READY + turnCrank [gumballs == 1]` шилжилтийг дамжсан **дараалал** (`insertCoin → turnCrank`)
дээр зоосны төлөв «мартагдах» явдал шилжилтийн **хэмжээний** тестэд илэрдэггүй.
Хэрэв №9 тестэд `assertFalse(m.hasCoin())` нэмсэн бол бас улаан байх байсан, гэхдээ тийм
assert нь аль талбар мартагдсаныг бус, зөвхөн нэг мөрийг барьна — **инвариант бүхий
дарааллыг** (энэ бол баталгаажуулалт) зөвхөн checker л хардаг. 210 зөрчилтэй дарааллаас
зөвхөн 1 нь гүн 2 дээр байна — бусад нь (гүн 3–5) тэр л нэг муу төлөвийг дагаж үүссэн
дарааллууд.

---

## Хэсэг D: Алдааг засах ба дахин баталгаажуулах

### D0. Сөрөг жишээгээс олсон алдаа

Checker-ийн хамгийн богино дараалал (`insertCoin → turnCrank`, эхний бохь=1) нь
`READY` төлөвөөс сүүлийн бохь гаргахыг буюу `turnCrank()`-ийн `else` салбарыг дамжуулдаг.
Тэр салбард **`hasCoin` талбар «мартагдсан»** байсан: `state = SOLD_OUT` болоод
`hasCoin = true` хэвээр үлдэнэ → I3 (`hasCoin <=> state == READY`) зөрчинө.
(`if (gumballs > 0)` салбард л `hasCoin = false` байсан.)

### D1. Засвараас ӨМНӨ регресс тест (УЛААН)

Сөрөг жишээгээсээ энгийн JUnit тест бичиж `GumballMachineTest`-д нэмсэн:
`turnCrankOnLastGumballClearsCoinFlag` — эхний бохь=1, `[insertCoin, turnCrank]`,
дараа нь `assertFalse(m.hasCoin())`.

```bash
mvn test -Dtest=GumballMachineTest 2>&1 | tee results/mvn-test-regression-red.txt
```

`results/mvn-test-regression-red.txt` → **`Tests run: 17, Failures: 1` + `BUILD FAILURE`**
(alдаа: `SOLD_OUT төлөвт хүрсэн бол зоос заавал буцсан байх ёстой (I3) ==> expected: <false> but was: <true>`)
— регресс тест **засварын өмнө УЛААН** гэдгийг баталж байна.

### D2. Засвар (зөвхөн `src/main` өөрчлөгдсөн commit)

`src/main/java/mn/edu/must/sqat/GumballMachine.java` — `turnCrank()`-ийн `else` салбар:

```diff
         if (gumballs > 0) {
             hasCoin = false;
             state = State.IDLE;
         } else {
+            hasCoin = false;   // Д2: SOLD_OUT руу шилжихдээ зоосыг мартаж болохгүй (I3)
             state = State.SOLD_OUT;
         }
```

Сөрөг жишээний дараалал: **эхний бохь = 1, `insertCoin → turnCrank`** (гүн 2).

### D2. Дахин баталгаажуулалт

```bash
mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-clean.txt
mvn clean test 2>&1 | tee results/mvn-test-final.txt
```

| Файл | Гаралт |
|---|---|
| `results/checker-clean.txt` | гүн 0–5 бүгдээр **зөрчилтэй дараалал 0**, шалгасан дараалал **4095**, нийт инвариант шалгалт 23211, «ХАМГИЙН БОГИНО СӨРӨГ ЖИШЭЭ: олдсонгүй», `Tests run: 1` + `BUILD SUCCESS` |
| `results/mvn-test-final.txt` | `GumballMachineTest` **17** + `ExplorerTest` **1** = **`Tests run: 18, Failures: 0`** + `BUILD SUCCESS` |

README-ийн бүх тоо (16 / 17 / 18 тест, 4095 дараалал, 210 → 0 зөрчил) эдгээр
`results/` файлтай яг таарна.

### «Гүн 5-д зөрчилгүй» = баталгаа мөн үү?

**Мөн, гэхдээ маш хязгаарлагдмал утгатай.** Энэ үг «гүн ≤5 бүх дараалал (4095 гүйцэтгэл)
дээр I1–I3 нэг ч удаа зөрчигдөөгүй» гэдгийг л батална — энэ нь тухайн хязгаар дотор програм
цэвэр байна гэсэн **нотолгоо** боловч алдаагүй гэдэг ерөнхий баталгаа БИШ. Хайлт зөвхөн
гүн 6+ дараалал, өөр эхлэх бохь (2, 5, 100…), `refill`-ийн бусад параметр (`refill(1)`,
`refill(10)`), мөн I1–I3-аас бусад шаардлагуудыг (жишээ: `dispensed`-ийн утга, `false`
буцаасан ажиллагаа юу ч өөрчлөхгүй гэх H7-тэй төстэй шинэ инвариант) шалгаагүй.
Хязгаарлагдмал гүнтэй хайлт бүх зураглалыг бүрхэж чаддаггүй тул урт дараалалд нуугдсан
алдаа үлдэж болно — яг иймээс энэ лабын нууц алдаа ч гүн 2 дээр л илэрсэн (азтай боловч
баталгаатай биш байж магадгүй байсан).

---

## Ажлын явц (commit түүх)

| Commit | Агуулга | Үүссэн results/ файл |
|---|---|---|
| `Starter` | эх lab12-fsm (параметрээс өөрчлөөгүй): `pom.xml`, `.gitignore`, `src/main/.../GumballMachine.java` | — |
| `A` | `README.md`: орчны гаралт + Mermaid FSM + AI-нэмэлт дүгнэлт | — |
| `B` | `GumballMachineTest.java` (16 тест) + README B хэсэг | `mvn-test-B.txt` |
| `C` | `ExplorerTest.java` (bounded checker) + README C хэсэг | `checker-bug.txt` |
| `D1` | регресс тест `turnCrankOnLastGumballClearsCoinFlag` | `mvn-test-regression-red.txt` |
| `D2` | засвар: `src/main/.../GumballMachine.java` (`turnCrank` → `hasCoin = false`) + README D/дүгнэлт | `checker-clean.txt`, `mvn-test-final.txt` |

Анхаарал: **`src/main` зөвхөн D2 commit-д өөрчлөгдсөн** (`git diff Starter HEAD -- src/main`
нийт 1 мөр — `hasCoin = false;` нэмэлт). `results/` файлууд тухайн ажлын алхам дээр
(мөнөө commit-д) үүссэн. `target/`, IDE хавтас, багшийн `.docx`/`starter.zip` репод ороогүй
(`.gitignore`-д байна).

### Тайлангийн бүтэц

```
lab12-fsm/  (= репогийн root)
├── .gitignore                       # target/, .idea/, .vscode/, ...
├── pom.xml                          # JUnit 5 (Jupiter 5.10.2), surefire 3.2.5, release 17
├── README.md                        # энэ тайлан
├── results/                         # 5 текст файл (гаралт, tee-эр хадгалсан)
│   ├── mvn-test-B.txt
│   ├── checker-bug.txt
│   ├── mvn-test-regression-red.txt
│   ├── checker-clean.txt
│   └── mvn-test-final.txt
└── src
    ├── main/java/mn/edu/must/sqat/GumballMachine.java   # D2-д засварлагдсан
    └── test/java/mn/edu/must/sqat/
        ├── GumballMachineTest.java   # Хэсэг B (16) + D1 регресс (1) = 17
        └── ExplorerTest.java         # Хэсэг C bounded checker (1)
```

---

## Дүгнэлт (6–8 өгүүлбэр)

1. **Загвараас тест гаргах (Хэсэг A+B)** өгсөн зүйл: спецификацийг `stateDiagram-v2`
   хэлбэрээр бичгээр илэрхийлж, шилжилт бүрийн (очих төлөв, guard, буцах утга) контрактыг
   ил тод болгож, диаграмын **100% шилжилтийн хамралт**-г бодит хэмжинэ — 15+1 тест.
   Гэхдээ энэ нь **нэг мөр, нэг алхмын** «энэ шилжилт зөв үү» гэсэн асуулт л байдаг:
   бидийн бүх тест ногоон байхад ч машин «мартагдсан талбар»-аа үлдээж байж чадсан.
2. **Инвариант шалгалт (Хэсэг C)** өгсөн зүйл: бүх богино дараалал дээр програмын байдал
   ямар ч цуврал үйлдлийн дараа ч хууль бус байхгүй гэдгийг баталж, шилжилтийн тестүүдийг
   алдсан **нэг алдааг 2 алхмын дарааллаар** (`insertCoin → turnCrank`) олж харуулсан.
   Энэ бол лабын гол сургалт: **тест = жишээ суурилсан, баталгаажуулалт = бүх дараалал
   суурилсан** — нэг нь нөгөөгөөр орлуулагдахгүй, хоёул хэрэгтэй.
3. **Хязгаар:** checker ч гүн 5, 4 event, 3 эхлэл, I1–I3 гэсэн хүрээнээс хэтэрсэнгүй.
   «Гүн 5-д зөрчилгүй» нь тухайн хязгаар дотор цэвэр гэдгийг батална; урт дараалал,
   өөр параметр, бусад инвариантыг бүрхэхгүй.
4. **TLA+ шиг багаж энэ лабын аль хэсгийг "том" болгодог вэ:** **Хэсэг C-г**.
   Бид 30 орчим мөр Java-аар state space-аа өөрөө тоолж, iterative deepening-ээр
   хайлт хийж, counterexample-ийг өөрөө хэвлэж байна — энэ нь TLA+ дахь TLC-ийн
   state enumeration / behavior exploration-ийн жижиг, гар ажиллагаат хувилбар юм.
5. TLA+ авбал бид модел (төлөв + ажиллагаа) -ийг Java-аас тусад нь бичээд, `PROPERTY`/`INVARIANT`
   гэж I1–I3 болон нэмэлт хуулиудыг (ж: `dispensed + gumballs` хэзээ ч буурдаггүй) зааж,
   гүн хязгаарлалгүй/маш том гүнд гүйлгээд **маш урт** counterexample-ийг уншихад тохирсон
   хэлбэрээр авах байсан — мөн лiveness (`crank хийвэл бохь гарна`) шалгалтыг Java-аар
   бичихээс илүү хялбар байх байсан.
6. **Гутгал дүгнэл:** загвараас тест гаргах нь «моделийг шалгаж байна уу» (model validation),
   инвариант шалгалт нь «хэрэгжүүлэлт загвартайгаа таарч байна уу» (conformance) асуултыг
   хоёуланг нь хариулдаг; нэгээр нь нөгөөг орлуулахгүй — манай хоёр хэсгийн ялгаа энэ л юм.
7. **AI-ийн оролцоо:** нэмэлт даалгаварт AI-г зөвхөн спецификациар ашиглаж, түүний
   Mermaid болон инвариант саналыг өөрийн зургатай тулгасан (A хэсэг); бүх гаралтыг
   (`results/`) би өөрөө `mvn`-ээр ажиллуулж шалгаж, тоог README-тэй тулгасан.

---

## Ашиглалт (багш шинээр clone хийж шалгах)

```bash
git clone https://github.com/thenemoooo/Lab12-Model-based-testing-and-a-mini-model-checker.git
cd Lab12-Model-based-testing-and-a-mini-model-checker
mvn clean test        # бүх тест ногоон: Tests run: 18, Failures: 0
```

Assignment: https://github.com/thenemoooo/Lab12-Model-based-testing-and-a-mini-model-checker
