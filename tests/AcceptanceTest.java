import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import model.IncidentStatus;
import model.PriorityLevel;
import model.Reporter;
import model.ReporterType;
import model.RescueCoordinator;
import model.RescueIncident;
import model.RescueTeam;
import service.FileManager;
import service.IncidentManager;
import service.PriorityCalculator;

// User acceptance tests: the whole rescue story from the user's side
public class AcceptanceTest {

    @Before
    public void setUp() {
        TestData.prepare();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // A01: a reporter reports, the coordinator assigns and the team completes the rescue
    @Test
    public void reporterReportsCoordinatorAssignsAndTheTeamCompletesTheRescue() throws Exception {
        IncidentManager manager = TestData.newManager("story");
        RescueCoordinator coordinator = new RescueCoordinator("Kamal", "0772223344", "C1", manager);
        RescueTeam birdTeam = TestData.makeTeam("T001", TestData.list("bird"),
                TestData.list("first aid", "trapped rescue"), 2, "animal carrier", "climbing equipment");
        coordinator.registerTeam(birdTeam);
        Reporter reporter = new Reporter("Nimal", "0771112233", ReporterType.PUBLIC, manager);

        RescueIncident incident = reporter.submitReport(TestData.details("bird", "injured",
                "Galle Road Colombo 03", "2", "yes", "animal carrier", "0771112233"));
        List<RescueTeam> suitable = manager.searchAvailableTeams(manager.findIncident(incident.getIncidentId()));
        coordinator.assignTeam(incident, suitable.get(0));
        manager.updateStatus(incident.getIncidentId(), IncidentStatus.IN_PROGRESS);
        manager.updateStatus(incident.getIncidentId(), IncidentStatus.COMPLETED);
        String report = coordinator.generateReport();

        assertEquals(PriorityLevel.CRITICAL, incident.getPriorityLevel());
        assertTrue(incident.isCompleted());
        assertTrue(report.contains("Completed incidents: 1"));
        assertTrue(birdTeam.isAvailable());
    }

    // A02: an incident with no team waits and gets a team after one is registered
    @Test
    public void incidentWithNoTeamWaitsAndGetsATeamAfterOneIsRegistered() throws Exception {
        IncidentManager manager = TestData.newManager("story2");
        RescueCoordinator coordinator = new RescueCoordinator("Kamal", "0772223344", "C1", manager);
        RescueIncident reptile = manager.reportIncident(TestData.details("reptile", "trapped", "Garden Road", "1",
                "yes", "snake tongs", "0771112233"));

        assertTrue(manager.searchAvailableTeams(reptile).isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, reptile.getStatus());

        coordinator.registerTeam(TestData.makeTeam("T002", TestData.list("reptile"),
                TestData.list("first aid", "trapped rescue"), 1, "snake tongs"));
        List<RescueTeam> now = manager.searchAvailableTeams(reptile);
        coordinator.assignTeam(reptile, now.get(0));

        assertEquals(1, now.size());
        assertEquals(IncidentStatus.ASSIGNED, reptile.getStatus());
    }

    // A03: the sample data files load and the stored priorities are correct
    @Test
    public void sampleDataFilesLoadAndStoredPrioritiesAreCorrect() throws Exception {
        FileManager sample = new FileManager("data/incidents.csv", "data/teams.csv");
        PriorityCalculator calculator = new PriorityCalculator();
        List<RescueIncident> incidents = sample.loadIncidents();
        assertTrue(incidents.size() >= 6);
        assertTrue(sample.loadTeams().size() >= 5);
        for (RescueIncident item : incidents) {
            int expected = calculator.calculateScore(item);
            assertEquals(expected, item.getPriorityScore());
            assertEquals(calculator.classify(expected), item.getPriorityLevel());
        }
    }
}
