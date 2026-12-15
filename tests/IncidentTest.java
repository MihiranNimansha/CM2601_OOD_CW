import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidAnimalTypeException;
import exceptions.InvalidInputException;
import exceptions.MissingLocationException;
import model.AnimalType;
import model.IncidentStatus;
import model.RescueIncident;
import model.RescueTeam;
import model.RiskLevel;

// Unit tests: creating an incident, rejecting bad reports and the incident status rules
public class IncidentTest {

    @Before
    public void setUp() {
        TestData.prepare();
        RescueIncident.setNextId(1);
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U01: a valid report, unique IDs, an email as contact
    @Test
    public void validReportCreatesAnIncidentWithAUniqueId() {
        RescueIncident first = new RescueIncident(TestData.validDetails());
        RescueIncident second = new RescueIncident(TestData.details("bird", "injured", "Park", "1", "no", "none",
                "nimal@mail.com"));
        assertEquals(IncidentStatus.REPORTED, first.getStatus());
        assertEquals(AnimalType.BIRD, first.getAnimal().getAnimalType());
        assertEquals(2, first.getNumberOfAnimals());
        assertTrue(first.isImmediateDanger());
        assertEquals("INC-001", first.getIncidentId());
        assertEquals("INC-002", second.getIncidentId());
        assertEquals("nimal@mail.com", second.getReporterContact());
    }

    // U02: invalid animal type
    @Test(expected = InvalidAnimalTypeException.class)
    public void invalidAnimalTypeIsRejected() {
        new RescueIncident(TestData.details("dragon", "injured", "Park", "1", "no", "none", "0771112233"));
    }

    // U03: missing location
    @Test(expected = MissingLocationException.class)
    public void missingLocationIsRejected() {
        new RescueIncident(TestData.details("bird", "injured", "   ", "1", "no", "none", "0771112233"));
    }

    // U04: the other bad reports
    @Test
    public void otherInvalidReportDetailsAreRejected() {
        TestData.assertReportRejected(TestData.details("bird", "sleepy", "Park", "1", "no", "none", "0771112233"),
                InvalidInputException.class); // bad condition
        TestData.assertReportRejected(TestData.details("bird", "injured", "Park", "abc", "no", "none", "0771112233"),
                InvalidInputException.class); // number is not a number
        TestData.assertReportRejected(TestData.details("bird", "injured", "Park", "0", "no", "none", "0771112233"),
                InvalidInputException.class); // number below 1
        TestData.assertReportRejected(TestData.details("bird", "injured", "Park", "1", "maybe", "none", "0771112233"),
                InvalidInputException.class); // danger is not yes or no
        TestData.assertReportRejected(TestData.details("bird", "injured", "Park", "1", "no", "none", "12ab"),
                InvalidInputException.class); // bad contact
        TestData.assertReportRejected(new String[]{"bird", "injured", "Park"},
                InvalidInputException.class); // details missing
    }

    // U05: the status rules
    @Test
    public void statusRulesAreEnforced() {
        RescueIncident incident = new RescueIncident(TestData.validDetails());
        RescueTeam team = TestData.makeTeam("T100", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        try {
            incident.updateStatus(IncidentStatus.IN_PROGRESS);
            fail("The status cannot be updated before a team is assigned");
        } catch (InvalidInputException e) {
            // expected
        }
        incident.assignTeam(team);
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("T100", incident.getAssignedTeamId());
        try {
            incident.assignTeam(team);
            fail("An incident cannot be assigned twice");
        } catch (InvalidInputException e) {
            // expected
        }
        incident.updateStatus(IncidentStatus.COMPLETED);
        try {
            incident.updateStatus(IncidentStatus.IN_PROGRESS);
            fail("A completed incident cannot be changed");
        } catch (InvalidInputException e) {
            // expected
        }
    }

    // U06: the condition gives the skill that is needed, the place gives the risk level
    @Test
    public void conditionGivesTheSkillAndThePlaceGivesTheRisk() {
        RescueIncident injured = new RescueIncident(TestData.details("bird", "injured", "Galle Road Colombo 03",
                "1", "no", "none", "0771112233"));
        RescueIncident trapped = new RescueIncident(TestData.details("bird", "trapped", "Galle Road Colombo 03",
                "1", "no", "none", "0771112233"));
        RescueIncident lake = new RescueIncident(TestData.details("bird", "displaced", "Kandy Lake Garden", "1",
                "no", "none", "0771112233"));
        RescueIncident hill = new RescueIncident(TestData.details("bird", "abandoned", "Hilltop", "1", "no",
                "none", "0771112233"));
        RescueIncident road = new RescueIncident(TestData.details("bird", "abandoned", "Galle Road", "1", "no",
                "none", "0771112233"));
        assertEquals(TestData.enumSkills("first aid"), injured.getRequiredSkills());
        assertEquals(TestData.enumSkills("trapped rescue"), trapped.getRequiredSkills());
        assertEquals(RiskLevel.MEDIUM, lake.getLocationRisk());
        assertEquals(RiskLevel.LOW, hill.getLocationRisk());
        assertEquals(RiskLevel.HIGH, road.getLocationRisk());
    }
}
