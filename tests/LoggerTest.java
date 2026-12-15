import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import model.RescueIncident;
import service.IncidentManager;
import util.AppLogger;

// Tests: the log file
public class LoggerTest {

    @Before
    public void setUp() {
        TestData.prepare();
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // U19: log lines, and a log file that cannot be written
    @Test
    public void logLinesAreWrittenAndAnUnwritableLogFileDoesNotStopTheProgram() throws Exception {
        String path = TestData.TEST_FOLDER + "/logs/app.log";
        AppLogger.setLogFile(path);
        AppLogger.info("System started");
        AppLogger.error("Something failed\nsecond line");
        List<String> lines = Files.readAllLines(Paths.get(path));
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} \\[INFO\\] System started"));
        assertTrue(lines.get(1).contains("[ERROR] Something failed second line"));

        String managerLog = TestData.TEST_FOLDER + "/logs/manager.log";
        AppLogger.setLogFile(managerLog);
        IncidentManager manager = TestData.newManager("logging");
        RescueIncident incident = manager.reportIncident(TestData.validDetails());
        String text = new String(Files.readAllBytes(Paths.get(managerLog)));
        assertTrue(text.contains("Incident " + incident.getIncidentId() + " reported, priority"));

        TestData.writeText(TestData.TEST_FOLDER + "/blocker.txt", "this is a file, not a folder");
        AppLogger.setLogFile(TestData.TEST_FOLDER + "/blocker.txt/app.log");
        AppLogger.info("still running"); // must not throw an exception
    }
}
