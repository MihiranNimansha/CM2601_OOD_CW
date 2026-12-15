import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.InvalidInputException;
import exceptions.TeamUnavailableException;
import model.PriorityLevel;
import model.RescueIncident;
import model.RescueTeam;
import service.IncidentManager;
import service.IncidentProcessor;
import service.PriorityCalculator;

// Concurrency tests
public class ConcurrencyTest {

    // A thread that tries to take one place in a team
    private static class TakeThread extends Thread {
        private RescueTeam team;
        private boolean succeeded = false;

        TakeThread(RescueTeam team) {
            this.team = team;
        }

        @Override
        public void run() {
            try {
                team.takeIncident();
                succeeded = true;
            } catch (TeamUnavailableException e) {
                succeeded = false;
            }
        }
    }

    private List<String> results;

    @Before
    public void setUp() {
        TestData.prepare();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // A manager that has received 50 reports at the same time (results holds the answer for each report)
    private IncidentManager managerWith50Reports() throws Exception {
        IncidentManager manager = TestData.newManager("concurrent");
        manager.loadTeams();
        manager.loadIncidents();
        List<String[]> reports = new ArrayList<String[]>();
        for (int i = 0; i < 50; i++) {
            reports.add(TestData.details("bird", "injured", "Park Road " + i, "1", "no", "none", "0771112233"));
        }
        results = manager.reportBatch(reports);
        return manager;
    }

    // C01: 50 reports at the same time
    @Test
    public void fiftyReportsAtTheSameTimeAreSavedWithDifferentIdsAndCorrectPriorities() throws Exception {
        IncidentManager manager = managerWith50Reports();
        int saved = 0;
        for (String result : results) {
            if (result.contains("saved as")) {
                saved++;
            }
        }
        List<RescueIncident> stored = manager.getIncidentsByPriority();
        Set<String> ids = new HashSet<String>();
        for (RescueIncident incident : stored) {
            ids.add(incident.getIncidentId());
        }
        assertEquals(50, saved);
        assertEquals(50, stored.size());
        assertEquals(50, ids.size());
        assertNotNull(stored.get(0).getPriorityLevel());

        // priorities calculated in threads must match the normal calculation
        PriorityCalculator calculator = new PriorityCalculator();
        for (RescueIncident incident : stored) {
            incident.recordPriority(0, PriorityLevel.LOW); // reset
        }
        assertEquals(50, manager.recalculatePriorities());
        for (RescueIncident incident : stored) {
            int expected = calculator.calculateScore(incident);
            assertEquals(expected, incident.getPriorityScore());
            assertEquals(calculator.classify(expected), incident.getPriorityLevel());
        }

        // a team search for the 50 waiting incidents at the same time
        manager.registerTeam(TestData.makeTeam("T001", TestData.list("bird"), TestData.list("first aid"), 100,
                "animal carrier"));
        List<String> searchResults = manager.searchTeamsForWaitingIncidents();
        assertEquals(50, searchResults.size());
        for (String line : searchResults) {
            assertTrue(line.contains("suitable teams T001"));
        }
    }

    // C02: 200 threads, a team with room for 20
    @Test
    public void manyThreadsCannotOverbookATeam() throws Exception {
        RescueTeam team = TestData.makeTeam("T900", TestData.list("bird"), TestData.list("first aid"), 20,
                "animal carrier");
        List<TakeThread> threads = new ArrayList<TakeThread>();
        for (int i = 0; i < 200; i++) {
            threads.add(new TakeThread(team));
        }
        for (TakeThread thread : threads) {
            thread.start();
        }
        int successes = 0;
        for (TakeThread thread : threads) {
            thread.join();
            if (thread.succeeded) {
                successes++;
            }
        }
        assertEquals(20, successes);
        assertEquals(20, team.getCurrentIncidents());
        assertFalse(team.isAvailable());
    }

    // C03: an error inside a thread, and a batch with bad rows
    @Test
    public void threadErrorsAreKeptAndBadBatchRowsAreRejected() throws Exception {
        IncidentManager manager = TestData.newManager("concurrent");
        IncidentProcessor processor = new IncidentProcessor("INC-999", manager);
        processor.start();
        processor.join();
        assertTrue(processor.getError() instanceof InvalidInputException);

        IncidentManager mixed = TestData.newManager("mixed");
        List<String[]> rows = new ArrayList<String[]>();
        rows.add(TestData.validDetails());
        rows.add(TestData.details("dragon", "injured", "Park", "1", "no", "none", "0771112233"));
        rows.add(TestData.details("bird", "injured", "", "1", "no", "none", "0771112233"));
        rows.add(TestData.validDetails());
        int saved = 0;
        int rejected = 0;
        for (String line : mixed.reportBatch(rows)) {
            if (line.contains("saved as")) {
                saved++;
            }
            if (line.contains("rejected")) {
                rejected++;
            }
        }
        assertEquals(2, saved);
        assertEquals(2, rejected);
    }
}
