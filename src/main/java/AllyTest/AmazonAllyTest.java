package AllyTest;

import com.deque.axe.AXE;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.FileWriter;
import java.net.URL;
import java.time.Duration;

public class AmazonAllyTest {
    WebDriver driver;
    private static URL scriptUrl = AmazonAllyTest.class.getResource("/axe.min.js");
    private static final String REPORT_DIR = "target/axe-reports";

    @BeforeMethod
    public void setUp() throws Exception {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        driver.manage().window().maximize();

        // fallback to CDN if resource not present
        if (scriptUrl == null) {
            System.out.println("axe.min.js not found on classpath; falling back to CDN");
            scriptUrl = new URL("https://cdnjs.cloudflare.com/ajax/libs/axe-core/4.10.0/axe.min.js");
        } else {
            System.out.println("Loaded axe from classpath: " + scriptUrl);
        }

        driver.get("https://buzzclan.com/");

        // wait for full page load / JS to complete
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wait.until((ExpectedCondition<Boolean>) wd ->
                ((JavascriptExecutor) wd).executeScript("return document.readyState").equals("complete"));
    }

    @Test
    public void accessibilityTestNo1() {
        String testName = "accessibilityTestNo1";
        try {
            JSONObject options = new JSONObject();
            JSONObject rules = new JSONObject();
            JSONObject colorContrast = new JSONObject();
            colorContrast.put("enabled", false);
            rules.put("color-contrast", colorContrast);
            options.put("rules", rules);

            JSONObject responseJson = new AXE.Builder(driver, scriptUrl)
                    .options(String.valueOf(options))
                    .analyze();

            JSONArray violations = responseJson.getJSONArray("violations");

            // Always write both JSON and HTML report
            writeJsonReport(testName, responseJson);
            writeHtmlReport(testName, violations);

            if (violations.length() == 0) {
                System.out.println("No accessibility violations found");
                Assert.assertTrue(true);
            } else {
                String violationReport = AXE.report(violations); // short text summary (if needed)
                System.out.println("Accessibility violations found: " + violations.length());
                Assert.fail("Accessibility violations found: " + violations.length() + " violations");
            }
        } catch (Exception e) {
            e.printStackTrace();
            Assert.fail("Test failed with exception: " + e.getMessage());
        }
    }

    @Test
    public void accessibilityTestNo2() {
        String testName = "accessibilityTestNo2";
        try {
            Thread.sleep(1000);

            JSONObject responseJson = new AXE.Builder(driver, scriptUrl)
                    .include("title")
                    .include("p")
                    .analyze();

            JSONArray violations = responseJson.getJSONArray("violations");

            writeJsonReport(testName, responseJson);
            writeHtmlReport(testName, violations);

            if (violations.length() == 0) {
                System.out.println("No accessibility violations found in specific elements");
                Assert.assertTrue(true);
            } else {
                System.out.println("Accessibility violations found: " + violations.length());
                Assert.fail("Accessibility violations found: " + violations.length() + " violations");
            }
        } catch (Exception e) {
            e.printStackTrace();
            Assert.fail("Test failed with exception: " + e.getMessage());
        }
    }

    private void writeJsonReport(String testName, JSONObject results) {
        try {
            File dir = new File(REPORT_DIR);
            if (!dir.exists()) dir.mkdirs();
            String filePath = REPORT_DIR + "/" + testName + ".json";
            try (FileWriter fw = new FileWriter(filePath)) {
                fw.write(results.toString(2));
            }
            System.out.println("JSON report written to: " + new File(filePath).getAbsolutePath());
        } catch (Exception ex) {
            System.err.println("Failed to write JSON report: " + ex.getMessage());
        }
    }

    private void writeHtmlReport(String testName, JSONArray violations) {
        try {
            File dir = new File(REPORT_DIR);
            if (!dir.exists()) dir.mkdirs();
            String filePath = REPORT_DIR + "/" + testName + ".html";

            String html;
            if (violations == null || violations.length() == 0) {
                // simple no-violations HTML
                html = "<!doctype html><html><head><meta charset='utf-8'><title>" + testName + " - AXE Report</title></head>"
                        + "<body><h1>No accessibility violations found</h1></body></html>";
            } else {
                // AXE.report returns HTML string of the full report
                html = AXE.report(violations);
            }

            try (FileWriter fw = new FileWriter(filePath)) {
                fw.write(html);
            }

            System.out.println("HTML report written to: " + new File(filePath).getAbsolutePath());
        } catch (Exception ex) {
            System.err.println("Failed to write HTML report: " + ex.getMessage());
        }
    }

    @AfterMethod
    public void teardown() {
        if (driver != null) {
            driver.quit();
        }
    }
}
