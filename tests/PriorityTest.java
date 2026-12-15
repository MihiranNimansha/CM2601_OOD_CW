import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidPriorityException;
import model.PriorityLevel;
import model.RescueIncident;
import service.PriorityCalculator;

// Unit tests: priority score, priority level and sorting
public class PriorityTest {

    private PriorityCalculator calculator;

    @Before
    public void setUp() {
        TestData.prepare();
        RescueIncident.setNextId(1);
        calculator = new PriorityCalculator();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U07: scores, levels and the level boundaries
    @Test
    public void scoresAndLevelsAreCalculatedCorrectly() {
        RescueIncident urgent = new RescueIncident(TestData.validDetails());
        RescueIncident calm = new RescueIncident(TestData.details("reptile", "displaced", "Quiet Lane", "1", "no",
                "none", "0771112233"));
        assertEquals(88, calculator.calculateScore(urgent));
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(88));
        assertEquals(19, calculator.calculateScore(calm));
        assertEquals(PriorityLevel.LOW, calculator.classify(19));
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(70));
        assertEquals(PriorityLevel.HIGH, calculator.classify(69));
        assertEquals(PriorityLevel.HIGH, calculator.classify(50));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(49));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(30));
        assertEquals(PriorityLevel.LOW, calculator.classify(29));
    }

    // U08: invalid priority information
    @Test
    public void invalidPriorityInformationIsRejected() {
        RescueIncident incident = new RescueIncident(TestData.validDetails());
        try {
            calculator.classify(101);
            fail("A score above 100 should be rejected");
        } catch (InvalidPriorityException e) {
            // expected
        }
        try {
            incident.recordPriority(-5, PriorityLevel.LOW);
            fail("A negative score should be rejected");
        } catch (InvalidPriorityException e) {
            // expected
        }
        try {
            incident.recordPriority(50, null);
            fail("A missing level should be rejected");
        } catch (InvalidPriorityException e) {
            // expected
        }
    }

    // U09: CRITICAL incidents sort before LOW incidents
    @Test
    public void criticalIncidentSortsBeforeLowIncident() {
        RescueIncident high = new RescueIncident(TestData.validDetails());
        RescueIncident low = new RescueIncident(TestData.details("reptile", "displaced", "Quiet Lane", "1", "no",
                "none", "0771112233"));
        high.recordPriority(88, PriorityLevel.CRITICAL);
        low.recordPriority(19, PriorityLevel.LOW);
        assertTrue(high.compareTo(low) < 0);
    }
}
