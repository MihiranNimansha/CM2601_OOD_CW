import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidAnimalTypeException;
import exceptions.InvalidTeamException;
import exceptions.TeamUnavailableException;
import model.Animal;
import model.AnimalCondition;
import model.AnimalType;
import model.RescueTeam;
import model.Skill;
import model.TeamStatus;

// Unit tests: rescue team rules
public class TeamTest {

    private RescueTeam small;

    @Before
    public void setUp() {
        TestData.prepare();
        small = TestData.makeTeam("T101", TestData.list("bird", "mammal"),
                TestData.list("first aid", "trapped rescue"), 1, "animal carrier", "net");
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U10 [6d]: invalid teams
    @Test
    public void invalidTeamsAreRejected() {
        try {
            new RescueTeam("", TestData.enumAnimals("bird"), TestData.enumSkills("first aid"), 2);
            fail("A team with an empty ID should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            new RescueTeam("T1", TestData.enumAnimals("dragon"), TestData.enumSkills("first aid"), 2);
            fail("A team with an invalid animal category should be rejected");
        } catch (InvalidAnimalTypeException e) {
            // expected
        }
        try {
            new RescueTeam("T1", TestData.enumAnimals("bird"), new ArrayList<Skill>(), 2);
            fail("A team with no skills should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            new RescueTeam("T1", TestData.enumAnimals("bird"), TestData.enumSkills("first aid"), 0);
            fail("A team with maximum incidents 0 should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
    }

    // U11: availability follows the workload
    @Test
    public void teamAvailabilityFollowsItsWorkload() {
        assertTrue(small.isAvailable());
        small.takeIncident();
        assertFalse(small.isAvailable());
        assertEquals(TeamStatus.ASSIGNED, small.getStatus());
        try {
            small.takeIncident();
            fail("A team that is full cannot take another incident");
        } catch (TeamUnavailableException e) {
            // expected
        }
        small.releaseIncident();
        assertTrue(small.isAvailable());
    }

    // U12: what a team can handle
    @Test
    public void teamAbilityChecksUseCategoryEquipmentAndSkills() {
        assertTrue(small.canHandle(new Animal(AnimalType.BIRD, AnimalCondition.INJURED)));
        assertFalse(small.canHandle(new Animal(AnimalType.REPTILE, AnimalCondition.INJURED)));
        assertTrue(small.hasEquipment(TestData.list("net", "animal carrier")));
        assertFalse(small.hasEquipment(TestData.list("climbing equipment")));
        assertTrue(small.hasEquipment(TestData.list()));
        assertTrue(small.hasSkills(TestData.enumSkills("first aid")));
        assertFalse(small.hasSkills(TestData.enumSkills("relocation")));
    }

    // U13: the team checks reject bad values
    @Test
    public void teamChecksRejectBadValues() {
        RescueTeam.checkTeamId("T006");
        RescueTeam.checkMaxIncidents(100);
        try {
            RescueTeam.checkTeamId("TOOLONGTEAMID99");
            fail("A long team ID should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            RescueTeam.checkTeamId("T,1");
            fail("A team ID with a comma should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            RescueTeam.checkCategories(new ArrayList<AnimalType>());
            fail("An empty category list should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            RescueTeam.checkSkills(new ArrayList<Skill>());
            fail("An empty skill list should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            RescueTeam.checkMaxIncidents(101);
            fail("A maximum above 100 should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
    }
}
