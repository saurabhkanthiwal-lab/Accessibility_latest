package AllyTest;

import com.deque.html.axecore.selenium.AxeBuilder;
import com.deque.html.axecore.results.Results;
import com.deque.html.axecore.results.Rule;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.FileWriter;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AccessibilityDynamicTest {

    public static void main(String[] args) {
        WebDriver driver = null;
        try {
            // ✅ Setup ChromeDriver automatically
            WebDriverManager.chromedriver().setup();

            ChromeOptions options = new ChromeOptions();
            options.addArguments("--start-maximized");


            driver = new ChromeDriver(options);
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));

            String baseUrl = "https://buzzclan.com/";
            driver.get(baseUrl);

            // ✅ Collect unique internal links
            Set<String> allLinks = new HashSet<>();
            List<WebElement> linkElements = driver.findElements(By.tagName("a"));

            for (WebElement element : linkElements) {
                try {
                    String href = element.getAttribute("href");
                    if (href == null) continue;
                    href = href.split("#")[0].trim();
                    if (href.startsWith(baseUrl)
                            && !href.startsWith("javascript:")
                            && !href.startsWith("mailto:")
                            && !href.equals(baseUrl)) {
                        allLinks.add(href);
                    }
                } catch (Exception ignored) { }
            }

            System.out.println("✅ Found " + allLinks.size() + " internal links");

            AxeBuilder axeBuilder = new AxeBuilder();

            // ✅ Start building HTML report
            StringBuilder report = new StringBuilder();
            report.append("<!doctype html><html><head><meta charset='utf-8'>")
                    .append("<title>Accessibility Report</title></head><body>")
                    .append("<h1>Accessibility Test Report for ").append(baseUrl).append("</h1>")
                    .append("<p>Total Links Scanned: ").append(allLinks.size()).append("</p>");

            int count = 1;
            for (String link : allLinks) {
                System.out.println("🔗 Scanning: " + link);
                report.append("<hr/><h2>").append(count++).append(". ").append(link).append("</h2>");
                try {
                    driver.get(link);
                    Thread.sleep(1000);

                    Results results = axeBuilder.analyze(driver);
                    int violationsCount = results.getViolations().size();

                    report.append("<p>Violations: ").append(violationsCount).append("</p>");

                    if (violationsCount > 0) {
                        report.append("<ul>");
                        for (Rule rule : results.getViolations()) {
                            report.append("<li><b>")
                                    .append(rule.getId())
                                    .append("</b>: ")
                                    .append(rule.getDescription())
                                    .append("<br><i>Impact:</i> ")
                                    .append(rule.getImpact())
                                    .append("</li>");
                        }
                        report.append("</ul>");
                    } else {
                        report.append("<p>No accessibility violations found ✅</p>");
                    }

                } catch (Exception e) {
                    report.append("<p style='color:red;'>Error scanning: ")
                            .append(escapeHtml(e.getMessage()))
                            .append("</p>");
                }
            }

            report.append("</body></html>");

            String reportPath = System.getProperty("user.dir") + "/Accessibility_Report.html";
            try (FileWriter writer = new FileWriter(reportPath)) {
                writer.write(report.toString());
            }

            System.out.println("📄 Accessibility report saved at: " + reportPath);

        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
