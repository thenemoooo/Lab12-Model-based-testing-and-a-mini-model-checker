package mn.edu.must.sqat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Лаборатори 12 — Хэсэг B: FSM шилжилтийн 100% хамралттай тестүүд.
 *
 * Шилжилт бүрд НЭГ тусдаа тест (13 шилжилт + эхлэлийн 2 = 15, дээр нь
 * шийдвэргүй guard-тай refill(n <= 0) нэмэлт мөр = 16 тест).
 * Д1-д нэмэгдсэн 1 регресс тест (сөрөг жишээ дээр) = нийт 17 тест.
 *
 * Тест бүр: тухайн төлөвт хүргэх богино бэлтгэл → event дуудалт →
 * assert (очих төлөв, буцах утга, үлдэгдэл / dispensed).
 *
 * АНХААР: энд шилжилтийн КОНТРАКТ (очих төлөв, буцах утга, тоо) шалгагдана.
 * Инвариант I1-I3-ийг хэсэг C-ийн bounded checker шалгана.
 */
class GumballMachineTest {

    // ------------------------------------------------------------------
    // Эхлэлийн 2 шилжилт
    // ------------------------------------------------------------------

    @Test
    @DisplayName("0. [*] --> IDLE : new GumballMachine(n) [n > 0]")
    void newMachineWithGumballsStartsIdle() {
        GumballMachine m = new GumballMachine(3);
        assertEquals(GumballMachine.State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    @Test
    @DisplayName("1. [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]")
    void newMachineWithZeroGumballsStartsSoldOut() {
        GumballMachine m = new GumballMachine(0);
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    // ------------------------------------------------------------------
    // IDLE дээрх 4 шилжилт
    // ------------------------------------------------------------------

    @Test
    @DisplayName("2. IDLE --insertCoin--> READY")
    void insertCoinFromIdleGoesReady() {
        GumballMachine m = new GumballMachine(3);            // бэлтгэл: IDLE
        assertTrue(m.insertCoin());                           // true
        assertEquals(GumballMachine.State.READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());                     // бохь өөрчлөгдөөгүй
        assertEquals(0, m.getDispensed());
    }

    @Test
    @DisplayName("3. IDLE --ejectCoin--> IDLE (үл тоомсорлоно)")
    void ejectCoinFromIdleIsIgnored() {
        GumballMachine m = new GumballMachine(3);            // бэлтгэл: IDLE
        assertFalse(m.ejectCoin());                           // false
        assertEquals(GumballMachine.State.IDLE, m.getState());
        assertFalse(m.hasCoin());
        assertEquals(3, m.getGumballs());
    }

    @Test
    @DisplayName("4. IDLE --turnCrank--> IDLE (үл тоомсорлоно)")
    void turnCrankFromIdleIsIgnored() {
        GumballMachine m = new GumballMachine(3);            // бэлтгэл: IDLE
        assertFalse(m.turnCrank());                           // false
        assertEquals(GumballMachine.State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());                    // бохь гарсангүй
    }

    @Test
    @DisplayName("5. IDLE --refill(n>0)--> IDLE")
    void refillFromIdleAddsGumballs() {
        GumballMachine m = new GumballMachine(3);            // бэлтгэл: IDLE
        assertTrue(m.refill(2));                              // true
        assertEquals(GumballMachine.State.IDLE, m.getState());
        assertEquals(5, m.getGumballs());                     // 3 + 2
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    // ------------------------------------------------------------------
    // READY дээрх 5 шилжилт (turnCrank guard-аараа хоёр)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("6. READY --insertCoin--> READY (илүү зоос буцаана)")
    void insertCoinFromReadyIsIgnoredAndKeepsState() {
        GumballMachine m = new GumballMachine(3);
        assertTrue(m.insertCoin());                           // бэлтгэл: READY
        assertFalse(m.insertCoin());                          // false — илүү зоос буцсан
        assertEquals(GumballMachine.State.READY, m.getState());
        assertTrue(m.hasCoin());
        assertEquals(3, m.getGumballs());                     // зоос бохь болж нэмэгдээгүй
        assertEquals(0, m.getDispensed());
    }

    @Test
    @DisplayName("7. READY --ejectCoin--> IDLE")
    void ejectCoinFromReadyReturnsCoinAndGoesIdle() {
        GumballMachine m = new GumballMachine(3);
        assertTrue(m.insertCoin());                           // бэлтгэл: READY
        assertTrue(m.ejectCoin());                            // true
        assertEquals(GumballMachine.State.IDLE, m.getState());
        assertFalse(m.hasCoin());                             // зоос буцсан
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    @DisplayName("8. READY --turnCrank [gumballs > 1]--> IDLE")
    void turnCrankFromReadyWithMoreGumballsGoesIdle() {
        GumballMachine m = new GumballMachine(3);
        assertTrue(m.insertCoin());                           // бэлтгэл: READY, gumballs=3
        assertTrue(m.turnCrank());                            // true
        assertEquals(GumballMachine.State.IDLE, m.getState()); // үлдэгдэл 2 > 0
        assertFalse(m.hasCoin());                             // зоос дууссан
        assertEquals(2, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    @DisplayName("9. READY --turnCrank [gumballs == 1]--> SOLD_OUT")
    void turnCrankFromReadyWithLastGumballGoesSoldOut() {
        GumballMachine m = new GumballMachine(1);
        assertTrue(m.insertCoin());                           // бэлтгэл: READY, gumballs=1
        assertTrue(m.turnCrank());                            // true
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState()); // сүүлийн бохь
        assertEquals(0, m.getGumballs());
        assertEquals(1, m.getDispensed());
        // NOTE: энд hasCoin()-ийг assert хийгээгүй — тухайн шилжилтийн
        // контракт (очих төлөв, буцах утга, тоо) л бичигдсэн. Зоосны төлөв
        // (I3) инвариантыг хэсэг C-ийн checker болон D1-ийн регресс тест шалгана.
    }

    @Test
    @DisplayName("10. READY --refill(n>0)--> READY")
    void refillFromReadyAddsGumballs() {
        GumballMachine m = new GumballMachine(3);
        assertTrue(m.insertCoin());                           // бэлтгэл: READY
        assertTrue(m.refill(2));                              // true
        assertEquals(GumballMachine.State.READY, m.getState()); // READY хэвээр
        assertEquals(5, m.getGumballs());                     // 3 + 2
        assertTrue(m.hasCoin());                              // зоос хэвээр байна
        assertEquals(0, m.getDispensed());
    }

    // ------------------------------------------------------------------
    // SOLD_OUT дээрх 4 шилжилт
    // ------------------------------------------------------------------

    @Test
    @DisplayName("11. SOLD_OUT --insertCoin--> SOLD_OUT (зоос шууд буцна)")
    void insertCoinFromSoldOutIsRejected() {
        GumballMachine m = new GumballMachine(0);            // бэлтгэл: SOLD_OUT
        assertFalse(m.insertCoin());                          // false
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState());
        assertFalse(m.hasCoin());                             // зоос хүлээж аваагүй
        assertEquals(0, m.getGumballs());
    }

    @Test
    @DisplayName("12. SOLD_OUT --ejectCoin--> SOLD_OUT (үл тоомсорлоно)")
    void ejectCoinFromSoldOutIsIgnored() {
        GumballMachine m = new GumballMachine(0);            // бэлтгэл: SOLD_OUT
        assertFalse(m.ejectCoin());                           // false
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
    }

    @Test
    @DisplayName("13. SOLD_OUT --turnCrank--> SOLD_OUT (үл тоомсорлоно)")
    void turnCrankFromSoldOutIsIgnored() {
        GumballMachine m = new GumballMachine(0);            // бэлтгэл: SOLD_OUT
        assertFalse(m.turnCrank());                           // false
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    @DisplayName("14. SOLD_OUT --refill(n>0)--> IDLE")
    void refillFromSoldOutRestartsMachine() {
        GumballMachine m = new GumballMachine(0);            // бэлтгэл: SOLD_OUT
        assertTrue(m.refill(3));                              // true
        assertEquals(GumballMachine.State.IDLE, m.getState()); // дахин ажиллаж эхэлнэ
        assertEquals(3, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    // ------------------------------------------------------------------
    // Нэмэлт мөр: шийдвэргүй guard (13 шилжилтийн тоонд орохгүй)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("+. дурын --refill(n <= 0)--> өөрчлөлтгүй (false)")
    void refillWithNonPositiveNIsRejected() {
        GumballMachine m = new GumballMachine(2);
        assertFalse(m.refill(0));                             // false
        assertFalse(m.refill(-3));                             // false
        assertEquals(GumballMachine.State.IDLE, m.getState()); // өөрчлөлтгүй
        assertEquals(2, m.getGumballs());
        assertFalse(m.hasCoin());
        assertEquals(0, m.getDispensed());
    }

    // ------------------------------------------------------------------
    // Д1 (ретресс): хэсэг C-ийн хамгийн богино сөрөг жишээ.
    // Засвараас ӨМНӨ УЛААН байх ёстой — бүх тестийг УЛААН болгох биш,
    // яг тэр дарааллыг баталгаажуулах жижиг тест.
    // ------------------------------------------------------------------

    @Test
    @DisplayName("15. регресс: сүүлийн бохь гарсны дараа зоос заавал буцсан байх (I3)")
    void turnCrankOnLastGumballClearsCoinFlag() {
        // Хамгийн богино сөрөг жишээ: эхний бохь = 1, дараалал = [insertCoin, turnCrank]
        GumballMachine m = new GumballMachine(1);
        assertTrue(m.insertCoin());                           // READY, hasCoin = true
        assertTrue(m.turnCrank());                            // сүүлийн бохь → SOLD_OUT
        assertEquals(GumballMachine.State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin(),
                "SOLD_OUT төлөвт хүрсэн бол зоос заавал буцсан байх ёстой (I3)");
    }
}
