import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidAnimalTypeException;
import exceptions.InvalidInputException;
import exceptions.InvalidTeamException;
import exceptions.MissingEquipmentException;
import exceptions.TeamUnavailableException;
import model.IncidentStatus;
import model.PriorityLevel;
import model.RescueCoordinator;
import model.RescueIncident;
import model.RescueTeam;
import service.FileManager;
import service.IncidentManager;

// Integration tests: the manager and the coordinator working with the file manager
public class IncidentManagerTest {

    private IncidentManager manager;
    private RescueCoordinator coordinator;
    private RescueTeam teamA;

    @Before
    public void setUp() throws Exception {
        TestData.prepare();
        manager = TestData.newManager("manager");
        manager.loadTeams();
        manager.loadIncidents();
        coordinator = new RescueCoordinator("Kamal", "0772223344", "C1", manager);
        teamA = TestData.makeTeam("T001", TestData.list("bird"), TestData.list("first aid", "trapped rescue"), 1,
                "animal carrier");
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // M01 [6a] [6d]: reporting and registering teams
    @Test
    public void reportingSavesTheIncidentAndTeamRegistrationFollowsTheRules() throws Exception {
        RescueIncident first = manager.reportIncident(TestData.validDetails());
        assertEquals(PriorityLevel.CRITICAL, first.getPriorityLevel());
        assertEquals(88, first.getPriorityScore());
        assertEquals(1, manager.getIncidentsByPriority().size());
        try {
            manager.reportIncident(TestData.details("dragon", "injured", "Park", "1", "no", "none", "0771112233"));
            fail("A report with invalid details should be rejected");
        } catch (InvalidAnimalTypeException e) {
            // expected
        }
        assertEquals(1, manager.getIncidentsByPriority().size()); // the rejected report is not stored

        coordinator.registerTeam(teamA);
        assertEquals(1, manager.getTeams().size());
        assertNotNull(manager.findTeam("T001"));
        try {
            coordinator.registerTeam(TestData.makeTeam("T001", TestData.list("bird"), TestData.list("first aid"), 1));
            fail("A team ID that already exists should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
        try {
            coordinator.registerTeam(new RescueTeam("T050", TestData.enumAnimals("bird"),
                    TestData.enumSkills("first aid"), 1));
            fail("A team with no members should be rejected");
        } catch (InvalidTeamException e) {
            // expected
        }
    }

    // M02 [6i]: searching and assigning a team
    @Test
    public void searchAndAssignATeamWithTheRequiredEquipment() throws Exception {
        coordinator.registerTeam(teamA);
        RescueIncident first = manager.reportIncident(TestData.validDetails());
        List<RescueTeam> found = manager.searchAvailableTeams(first);
        assertEquals(1, found.size());

        RescueIncident needsNet = manager.reportIncident(TestData.details("bird", "injured", "Park Road", "1",
                "no", "net", "0771112233"));
        try {
            coordinator.assignTeam(needsNet, teamA);
            fail("A team without the required equipment should be rejected");
        } catch (MissingEquipmentException e) {
            // expected
        }

        coordinator.assignTeam(first, found.get(0));
        assertEquals(IncidentStatus.ASSIGNED, first.getStatus());
        assertEquals(1, teamA.getCurrentIncidents());
        assertFalse(teamA.isAvailable());
        assertEquals("T001", manager.findIncident(first.getIncidentId()).getAssignedTeamId());
    }

    // M03 [6h]: a full team and a pending incident
    @Test
    public void fullTeamIsRejectedAndTheIncidentWaitsAsPending() throws Exception {
        coordinator.registerTeam(teamA);
        RescueIncident first = manager.reportIncident(TestData.validDetails());
        coordinator.assignTeam(first, manager.searchAvailableTeams(first).get(0));
        RescueIncident another = manager.reportIncident(TestData.validDetails());
        try {
            coordinator.assignTeam(another, teamA);
            fail("A team that is already full should be rejected");
        } catch (TeamUnavailableException e) {
            // expected
        }

        assertTrue(manager.searchAvailableTeams(another).isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, another.getStatus());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.findIncident(another.getIncidentId()).getStatus());
    }

    // M04: status updates, freeing the team, sorting and the report
    @Test
    public void statusUpdatesFreeTheTeamAndTheReportCountsIncidents() throws Exception {
        coordinator.registerTeam(teamA);
        RescueIncident lowOne = manager.reportIncident(TestData.details("reptile", "displaced", "Quiet Lane", "1",
                "no", "none", "0771112233"));
        RescueIncident first = manager.reportIncident(TestData.validDetails());
        coordinator.assignTeam(first, manager.searchAvailableTeams(first).get(0));
        manager.updateStatus(first.getIncidentId(), IncidentStatus.IN_PROGRESS);
        assertEquals(IncidentStatus.IN_PROGRESS, manager.findIncident(first.getIncidentId()).getStatus());
        manager.updateStatus(first.getIncidentId(), IncidentStatus.COMPLETED);
        assertEquals(0, teamA.getCurrentIncidents());
        assertTrue(teamA.isAvailable());
        try {
            manager.updateStatus("INC-999", IncidentStatus.COMPLETED);
            fail("Updating an unknown incident should be rejected");
        } catch (InvalidInputException e) {
            // expected
        }

        manager.reportIncident(TestData.validDetails());
        manager.reportIncident(TestData.validDetails());
        String report = manager.generateReport();
        assertTrue(report.contains("Completed incidents: 1"));
        assertTrue(report.contains("(1 completed, 3 pending)")); // lowOne and the two new ones

        List<RescueIncident> sorted = manager.getIncidentsByPriority();
        assertEquals(PriorityLevel.CRITICAL, sorted.get(0).getPriorityLevel());
        assertEquals(lowOne.getIncidentId(), sorted.get(sorted.size() - 1).getIncidentId());
    }

    // M05: a write failure, and data that survives a restart
    @Test
    public void writeFailureGivesAnIOExceptionAndDataSurvivesARestart() throws Exception {
        TestData.writeText(TestData.TEST_FOLDER + "/blocker.txt", "this is a file, not a folder");
        IncidentManager brokenManager = new IncidentManager(new FileManager(
                TestData.TEST_FOLDER + "/blocker.txt/incidents.csv", TestData.TEST_FOLDER + "/blocker.txt/teams.csv"));
        try {
            brokenManager.reportIncident(TestData.validDetails());
            fail("A write failure should give an IOException");
        } catch (IOException e) {
            // expected
        }

        coordinator.registerTeam(teamA);
        for (int i = 0; i < 4; i++) {
            manager.reportIncident(TestData.validDetails());
        }
        IncidentManager restarted = new IncidentManager(TestData.newFileManager("manager"));
        restarted.loadTeams();
        restarted.loadIncidents();
        assertEquals(1, restarted.getTeams().size());
        assertEquals(4, restarted.getIncidentsByPriority().size());
    }
}
