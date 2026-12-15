import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidAnimalTypeException;
import exceptions.InvalidInputException;
import exceptions.InvalidTeamException;
import exceptions.RescueException;
import model.AnimalCondition;
import model.AnimalType;
import model.Person;
import model.RescueIncident;
import model.ReporterType;
import model.Skill;
import model.TeamRole;

// Unit tests: the shared input checks used by the console, and the enums
public class ValidationTest {

    @Before
    public void setUp() {
        TestData.prepare();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U17 [6a] [6c]: animal type and location checks, and the number, danger, contact and requirements checks
    @Test
    public void incidentInputChecksAcceptGoodValuesAndRejectBadOnes() {
        assertEquals(AnimalType.BIRD, AnimalType.fromText("Bird"));
        assertEquals(AnimalCondition.TRAPPED, AnimalCondition.fromText("trapped"));
        assertEquals(7, RescueIncident.parseNumberOfAnimals(" 7 "));
        RescueIncident.checkDanger("YES");
        RescueIncident.checkDanger("no");
        RescueIncident.checkContact("0771112233");
        RescueIncident.checkContact("amal@example.com");
        RescueIncident.checkLocation("Galle Road Colombo 03");

        try {
            AnimalType.fromText("dog");
            fail("An unknown animal type should be rejected");
        } catch (InvalidAnimalTypeException e) {
            // expected
        }
        try {
            AnimalCondition.fromText("hurt");
            fail("An unknown condition should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        String[] badNumbers = {"two", "0", "101", "99999999999", ""};
        for (String text : badNumbers) {
            try {
                RescueIncident.parseNumberOfAnimals(text);
                fail("The number of animals '" + text + "' should be rejected");
            } catch (InvalidInputException e) {
                // expected
            }
        }
        try {
            RescueIncident.checkDanger("maybe");
            fail("A danger answer other than yes or no should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        String[] badContacts = {"0771", "abc@"};
        for (String text : badContacts) {
            try {
                RescueIncident.checkContact(text);
                fail("The contact '" + text + "' should be rejected");
            } catch (InvalidInputException e) {
                // expected
            }
        }
        RescueIncident.checkRequirements("net;animal carrier");
        try {
            RescueIncident.checkRequirements(TestData.repeat("x", 101));
            fail("Special requirements that are too long should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        String[] badLocations = {"!!!", "   ", TestData.repeat("x", 101)};
        for (String text : badLocations) {
            try {
                RescueIncident.checkLocation(text);
                fail("The location '" + text + "' should be rejected");
            } catch (RescueException e) {
                // expected
            }
        }
    }

    // U18: names, roles and the enums (an unknown skill or team role is invalid team information)
    @Test
    public void nameRoleAndEnumChecksWork() {
        Person.checkName("Amal Perera");
        assertEquals(ReporterType.STAFF, ReporterType.fromText("Staff"));
        assertEquals(TeamRole.TEAM_LEADER, TeamRole.fromText("team leader"));
        assertEquals(TeamRole.RESCUER, TeamRole.fromText("Rescuer"));
        assertEquals(AnimalType.BIRD, AnimalType.fromText(" BIRD "));
        assertEquals("mammal", AnimalType.MAMMAL.toString());
        assertEquals(AnimalCondition.ABANDONED, AnimalCondition.fromText("Abandoned"));
        assertEquals(Skill.FIRST_AID, Skill.fromText("first aid"));
        assertEquals("trapped rescue", Skill.TRAPPED_RESCUE.toString());

        String[] badNames = {"12345", "  ", TestData.repeat("a", 51)};
        for (String text : badNames) {
            try {
                Person.checkName(text);
                fail("The name '" + text + "' should be rejected");
            } catch (InvalidInputException e) {
                // expected
            }
        }
        try {
            ReporterType.fromText("visitor");
            fail("An unknown reporter type should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        try {
            TeamRole.fromText("Boss");
            fail("An unknown team role should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }
        try {
            Skill.fromText("flying");
            fail("An unknown skill should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
    }
}
