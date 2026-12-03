package mn.edu.must.sqat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Лаборатори 12 — Хэсэг C: Мини bounded model checker (JUnit тест хэлбэрээр).
 *
 * Бүх богино дарааллыг (гүн 0..5 — гүнийг ӨСГӨЖ хайх = iterative deepening)
 * үүсгэж, хэд хэдэн эхлэх бохь тоогоор (0, 1, 3) машин байгуулаад,
 * дарааллын үеэр I1–I3 инвариантуудыг шалгана.
 *
 *   I1: gumballs >= 0
 *   I2: state == SOLD_OUT  <=>  gumballs == 0
 *   I3: hasCoin == true    <=>  state == READY
 *
 * Зөрчил олдвол тест УНАНА (assert); олдохгүй бол ногоон.
 * Хайлтыг зогсоохгүй: нийт тоо + зөрчилтэй дарааллын тоо + хамгийн богино
 * сөрөг жишээ (counterexample) бүгдийг хэвлэнэ.
 */
class ExplorerTest {

    /** Шалгах 4 event: refill-ийн параметр = 2. */
    private static final String[] EVENTS = { "insertCoin", "ejectCoin", "turnCrank", "refill(2)" };

    /** Хамгийн их гүн (inclusive). */
    private static final int MAX_DEPTH = 5;

    /** Эхлэх бохь тоо. */
    private static final int[] INITIAL_GUMBALLS = { 0, 1, 3 };

    /** Хэвлэх сөрөг жишээний дээд тоо. */
    private static final int MAX_EXAMPLES = 10;

    private static int pow(int base, int exp) {
        int r = 1;
        for (int i = 0; i < exp; i++) r *= base;
        return r;
    }

    /** code-ийг base-ын `depth` оронтой дараалал болгоно (хамгийн их орноос). */
    private static int[] decode(int code, int depth) {
        int[] seq = new int[depth];
        int c = code;
        for (int i = depth - 1; i >= 0; i--) {
            seq[i] = c % EVENTS.length;
            c /= EVENTS.length;
        }
        return seq;
    }

    private static String describe(int[] seq) {
        if (seq.length == 0) return "(хоосон дараалал)";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < seq.length; i++) {
            if (i > 0) sb.append(" → ");
            sb.append(EVENTS[seq[i]]);
        }
        return sb.toString();
    }

    /**
     * I1–I3 шалгалт: зөрчил олдсон бол тайлбарыг буцаана, үгүй бол {@code null}.
     */
    private static String invariantViolation(GumballMachine m) {
        if (m.getGumballs() < 0) {
            return "I1: gumballs >= 0 (бодит: gumballs=" + m.getGumballs() + ")";
        }
        boolean soldOut = m.getState() == GumballMachine.State.SOLD_OUT;
        if (soldOut != (m.getGumballs() == 0)) {
            return "I2: state == SOLD_OUT <=> gumballs == 0 (бодит: state=" + m.getState()
                    + ", gumballs=" + m.getGumballs() + ")";
        }
        if (m.hasCoin() != (m.getState() == GumballMachine.State.READY)) {
            return "I3: hasCoin == true <=> state == READY (бодит: hasCoin=" + m.hasCoin()
                    + ", state=" + m.getState() + ")";
        }
        return null;
    }

    private static String snapshot(GumballMachine m) {
        return "state=" + m.getState() + ", hasCoin=" + m.hasCoin()
                + ", gumballs=" + m.getGumballs() + ", dispensed=" + m.getDispensed();
    }

    private static boolean apply(GumballMachine m, int eventIndex) {
        switch (eventIndex) {
            case 0:  return m.insertCoin();
            case 1:  return m.ejectCoin();
            case 2:  return m.turnCrank();
            default: return m.refill(2);
        }
    }

    @Test
    @DisplayName("C: бүх богино дараалал (гүн 0..5 × эхлэл 0,1,3) дээр I1–I3 зөрчилгүй")
    void boundedModelCheckAllShortSequences() {
        long executions = 0;            // шалгасан дараалал (гүйцэтгэл)
        long invariantChecks = 0;       // инвариант шалгах тоо
        long violatingSequences = 0;    // зөрчилтэй дараалал
        String shortest = null;         // хамгийн богино сөрөг жишээ
        List<String> examples = new ArrayList<>();

        System.out.println("==================================================================");
        System.out.println("Лаб12 — Хэсэг C: mini bounded model checker (iterative deepening)");
        System.out.println("eventүүд : " + String.join(", ", EVENTS));
        System.out.println("эхлэл   : " + Arrays.toString(INITIAL_GUMBALLS)
                + "  (гүн 0 → " + MAX_DEPTH + ")");
        System.out.println("==================================================================");

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            int perInitial = pow(EVENTS.length, depth);   // 4^depth
            long depthExecutions = 0;
            long depthViolations = 0;

            for (int initial : INITIAL_GUMBALLS) {
                for (int code = 0; code < perInitial; code++) {
                    int[] seq = decode(code, depth);
                    GumballMachine m = new GumballMachine(initial);
                    executions++;
                    depthExecutions++;

                    // эхлэлийн байдалд ч инвариант байх ёстой
                    String firstViolation = null;
                    String firstSnapshot = null;
                    invariantChecks++;
                    String v = invariantViolation(m);
                    if (v != null) { firstViolation = v; firstSnapshot = snapshot(m); }

                    // дарааллын үе бүрээр шалгана (ямар ч алхам дээр инвариант зөрчигдөх ёсгүй)
                    for (int i = 0; i < depth; i++) {
                        apply(m, seq[i]);
                        invariantChecks++;
                        if (firstViolation == null) {
                            v = invariantViolation(m);
                            if (v != null) { firstViolation = v; firstSnapshot = snapshot(m); }
                        }
                    }

                    if (firstViolation != null) {
                        violatingSequences++;
                        depthViolations++;
                        String entry = "эхний бохь=" + initial + " | дараалал=[" + describe(seq)
                                + "] | гүн=" + depth + " | " + firstViolation
                                + " | байдал: " + firstSnapshot;
                        if (examples.size() < MAX_EXAMPLES) examples.add(entry);
                        if (shortest == null) shortest = entry;   // гүн өсөж байгаа тул энэ нь хамгийн богино
                    }
                }
            }
            System.out.printf("гүн %-2d: гүйцэтгэл %-5d (4^%d × 3 = %d), зөрчилтэй дараалал %d%n",
                    depth, depthExecutions, depth, perInitial * INITIAL_GUMBALLS.length, depthViolations);
        }

        long emptySequences = INITIAL_GUMBALLS.length;               // гүн 0
        long nonEmpty = executions - emptySequences;

        System.out.println("------------------------------------------------------------------");
        System.out.println("ШАЛГАСАН ДАРААЛАЛЫН НИЙТ ТОО        : " + executions
                + "   (3 × (4^0+4^1+...+4^5) = 3 × 1365)");
        System.out.println("  т.а. хоосон дараалал (гүн 0)      : " + emptySequences);
        System.out.println("  т.а. хоосон бус дараалал          : " + nonEmpty);
        System.out.println("НИЙТ ИНВАРИАНТ ШАЛГАЛТ            : " + invariantChecks);
        System.out.println("ЗӨРЧИЛТЭЙ ДАРААЛАЛЫН ТОО           : " + violatingSequences);
        if (shortest == null) {
            System.out.println("ХАМГИЙН БОГИНО СӨРӨГ ЖИШЭЭ         : олдсонгүй");
        } else {
            System.out.println("ХАМГИЙН БОГИНО СӨРӨГ ЖИШЭЭ (эхний олдсон):");
            System.out.println("  " + shortest);
        }
        if (!examples.isEmpty()) {
            System.out.println("СӨРӨГ ЖИШЭЭНҮҮД (эхний " + examples.size() + "):");
            for (String e : examples) System.out.println("  - " + e);
        }
        System.out.println("==================================================================");

        assertEquals(0, violatingSequences,
                "Bounded checker " + MAX_DEPTH + "-д зөрчил оллоо! Сөрөг жишээ: " + shortest);
    }
}
