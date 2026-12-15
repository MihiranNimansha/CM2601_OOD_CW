import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import model.RescueIncident;
import model.RescueTeam;
import model.TeamStatus;
import service.TeamMatcher;

// Unit tests: finding and ranking suitable teams
public class TeamMatcherTest {

    private TeamMatcher matcher;
    private RescueTeam colomboTeam;
    private RescueTeam noArea;

    @Before
    public void setUp() {
        TestData.prepare();
        RescueIncident.setNextId(1);
        matcher = new TeamMatcher();
        colomboTeam = TestData.makeTeam("T206", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        colomboTeam.addServiceArea("Colombo");
        colomboTeam.addServiceArea("Dehiwala");
        noArea = TestData.makeTeam("T207", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U15: only suitable teams are kept and the least busy team comes first
    @Test
    public void matcherKeepsOnlySuitableTeamsAndPutsTheLeastBusyFirst() {
        RescueIncident incident = new RescueIncident(TestData.validDetails());
        RescueTeam busy = TestData.makeTeam("T201", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        busy.setCurrentIncidents(1);
        RescueTeam free = TestData.makeTeam("T202", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        RescueTeam wrongAnimal = TestData.makeTeam("T203", TestData.list("reptile"),
                TestData.list("first aid"), 2, "animal carrier");
        RescueTeam noEquipment = TestData.makeTeam("T204", TestData.list("bird"), TestData.list("first aid"), 2,
                "net");
        RescueTeam off = TestData.makeTeam("T205", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        off.setStatus(TeamStatus.UNAVAILABLE);
        List<RescueTeam> all = new ArrayList<RescueTeam>(Arrays.asList(busy, free, wrongAnimal, noEquipment, off));

        List<RescueTeam> suitable = matcher.findSuitableTeams(incident, all);

        assertEquals(2, suitable.size());
        assertEquals("T202", suitable.get(0).getTeamId());
        assertEquals("T201", suitable.get(1).getTeamId());
    }

    // U16: service areas and the location bonus
    @Test
    public void serviceAreaGivesALocationBonusButOtherTeamsStayListed() {
        assertTrue(colomboTeam.servesLocation("Galle Road COLOMBO 03"));
        assertTrue(colomboTeam.servesLocation("Rooftop Dehiwala"));
        assertFalse(colomboTeam.servesLocation("Kandy Lake Garden"));
        assertFalse(noArea.servesLocation("Colombo"));
        assertFalse(colomboTeam.servesLocation(null));

        RescueIncident inColombo = new RescueIncident(TestData.details("bird", "injured",
                "Galle Road Colombo 03", "1", "no", "none", "0771112233"));
        assertEquals(matcher.scoreTeam(inColombo, noArea) + TeamMatcher.LOCATION_BONUS,
                matcher.scoreTeam(inColombo, colomboTeam));

        RescueTeam busyLocal = TestData.makeTeam("T208", TestData.list("bird"), TestData.list("first aid"), 2,
                "animal carrier");
        busyLocal.addServiceArea("Colombo");
        busyLocal.setCurrentIncidents(1);
        List<RescueTeam> ranked = matcher.findSuitableTeams(inColombo,
                new ArrayList<RescueTeam>(Arrays.asList(noArea, busyLocal)));
        assertEquals(2, ranked.size());
        assertEquals("T208", ranked.get(0).getTeamId());

        RescueIncident inKandy = new RescueIncident(TestData.details("bird", "injured", "Kandy Lake Garden", "1",
                "no", "none", "0771112233"));
        assertEquals(matcher.scoreTeam(inKandy, noArea), matcher.scoreTeam(inKandy, colomboTeam));
        assertEquals(1, matcher.findSuitableTeams(inKandy,
                new ArrayList<RescueTeam>(Arrays.asList(colomboTeam))).size());
    }
}
