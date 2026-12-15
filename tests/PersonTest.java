import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidInputException;
import model.Reporter;
import model.ReporterType;
import model.RescueCoordinator;
import model.TeamMember;
import model.TeamRole;

// Unit tests: inheritance and polymorphism of the person classes
public class PersonTest {

    @Before
    public void setUp() {
        TestData.prepare();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U14: each person class gives its own role, bad people are rejected
    @Test
    public void personClassesGiveTheirOwnRoleAndRejectBadValues() {
        Reporter reporter = new Reporter("Nimal", "0771112233", ReporterType.PUBLIC, null);
        RescueCoordinator coordinator = new RescueCoordinator("Kamal", "0772223344", "C1", null);
        TeamMember member = new TeamMember("Sunil", "0773334455", "M1", TeamRole.TEAM_LEADER);
        assertEquals("Nimal", reporter.getName());
        assertEquals("0771112233", reporter.getContactNumber());
        assertTrue(reporter.getRole().startsWith("Reporter"));
        assertEquals("Rescue Coordinator", coordinator.getRole());
        assertEquals("Team Leader", member.getRole());
        try {
            new Reporter("Nimal", "0771112233", ReporterType.fromText("visitor"), null);
            fail("An invalid reporter type should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        try {
            new Reporter("", "0771112233", ReporterType.PUBLIC, null);
            fail("An empty name should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
    }
}
