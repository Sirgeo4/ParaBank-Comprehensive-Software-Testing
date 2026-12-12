import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.Duration;

/**
 * Member 6 modules: Find Transactions, Update Contact Info,
 * Request Loan, Logout + Customer Workflow.
 */
public class ParaBankMember6Tests {

    private static final String BASE = "https://parabank.parasoft.com/parabank/";
    private static final String PASSWORD = "Test@1234";

    private WebDriver driver;
    private WebDriverWait wait;
    private String username;

    // ---------- setup / teardown ----------

    @BeforeClass
    public void setUp() {
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        username = "m6user" + System.currentTimeMillis();
        register(); // registration also logs the user in
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (driver != null) driver.quit();
    }

    // ---------- helpers ----------

    private WebElement waitVisible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    private void type(By by, String text) {
        WebElement el = waitVisible(by);
        el.clear();
        el.sendKeys(text);
    }

    private void open(String page) {
        driver.get(BASE + page);
    }

    private void waitForOptions(By selectLocator) {
        wait.until(d -> new Select(d.findElement(selectLocator)).getOptions().size() > 0);
    }

    /** Waits until a visible .error element contains the given text. */
    private void assertErrorShown(String expected) {
        boolean shown = wait.until(d -> d.findElements(By.cssSelector(".error")).stream()
                .anyMatch(e -> e.isDisplayed() && e.getText().contains(expected)));
        Assert.assertTrue(shown, "Expected visible error: " + expected);
    }

    private void register() {
        open("register.htm");
        type(By.id("customer.firstName"), "Test");
        type(By.id("customer.lastName"), "User");
        type(By.id("customer.address.street"), "1 Test Street");
        type(By.id("customer.address.city"), "Cairo");
        type(By.id("customer.address.state"), "Cairo");
        type(By.id("customer.address.zipCode"), "11511");
        type(By.id("customer.phoneNumber"), "01000000000");
        type(By.id("customer.ssn"), "123-45-6789");
        type(By.id("customer.username"), username);
        type(By.id("customer.password"), PASSWORD);
        type(By.id("repeatedPassword"), PASSWORD);
        driver.findElement(By.cssSelector("input[value='Register']")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("h1.title"), "Welcome " + username));
    }

    private void login() {
        driver.manage().deleteAllCookies();
        open("index.htm");
        type(By.name("username"), username);
        type(By.name("password"), PASSWORD);
        driver.findElement(By.cssSelector("input[value='Log In']")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("h1.title"), "Accounts Overview"));
    }

    private void logout() {
        driver.findElement(By.linkText("Log Out")).click();
        waitVisible(By.name("username"));
    }

    private void submitFindForm(String formId) {
        driver.findElement(By.cssSelector("#" + formId + " button")).click();
    }

    private void updateProfile(String firstName, String phone) {
        open("updateprofile.htm");
        type(By.id("customer.firstName"), firstName);
        type(By.id("customer.phoneNumber"), phone);
        driver.findElement(By.cssSelector("input[value='Update Profile']")).click();
    }

    private String requestLoan(String amount, String downPayment) {
        open("requestloan.htm");
        waitForOptions(By.id("fromAccountId"));
        type(By.id("amount"), amount);
        type(By.id("downPayment"), downPayment);
        driver.findElement(By.cssSelector("input[value='Apply Now']")).click();
        return waitVisible(By.id("loanStatus")).getText();
    }

    // ---------- Find Transactions ----------

    @Test(priority = 1)
    public void findTransactions_invalidTransactionId_showsError() {
        open("findtrans.htm");
        waitForOptions(By.id("accountId"));
        type(By.id("criteria.transactionId"), "abc");
        submitFindForm("findByIdForm");
        assertErrorShown("Invalid transaction ID");
    }

    @Test(priority = 2)
    public void findTransactions_invalidDate_showsError() {
        open("findtrans.htm");
        waitForOptions(By.id("accountId"));
        type(By.id("criteria.onDate"), "abc");
        submitFindForm("findByDateForm");
        assertErrorShown("Invalid date format");
    }

    @Test(priority = 3)
    public void findTransactions_invalidAmount_showsError() {
        open("findtrans.htm");
        waitForOptions(By.id("accountId"));
        type(By.id("criteria.amount"), "abc");
        submitFindForm("findByAmountForm");
        assertErrorShown("Invalid amount");
    }

    @Test(priority = 4)
    public void findTransactions_byDateRange_showsResultsSection() {
        open("findtrans.htm");
        waitForOptions(By.id("accountId"));
        type(By.id("criteria.fromDate"), "01-01-2020");
        type(By.id("criteria.toDate"), "12-31-2030");
        submitFindForm("findByDateRangeForm");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("#resultContainer h1.title, h1.title"), "Transaction Results"));
    }

    // ---------- Update Contact Info ----------

    @Test(priority = 5)
    public void updateContactInfo_validData_succeeds() {
        updateProfile("Updated", "01111111111");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("h1.title"), "Profile Updated"));
    }

    @Test(priority = 6)
    public void updateContactInfo_emptyFirstName_showsError() {
        open("updateprofile.htm");
        waitVisible(By.id("customer.firstName")).clear();
        driver.findElement(By.cssSelector("input[value='Update Profile']")).click();
        assertErrorShown("First name is required");
    }

    // ---------- Request Loan ----------

    @Test(priority = 7)
    public void requestLoan_downPaymentTooHigh_isDenied() {
        String status = requestLoan("1000", "999999");
        Assert.assertEquals(status, "Denied");
    }

    @Test(priority = 8)
    public void requestLoan_validAmounts_isApproved() {
        String status = requestLoan("1000", "100");
        Assert.assertEquals(status, "Approved");
    }

    // ---------- Logout ----------

    @Test(priority = 9)
    public void logout_returnsToLoginPage() {
        logout();
        Assert.assertTrue(driver.getCurrentUrl().contains("index.htm"));
        Assert.assertTrue(driver.findElement(By.name("username")).isDisplayed());
    }

    // ---------- Customer Workflow ----------

    @Test(priority = 10)
    public void customerWorkflow_loginUpdateLoanFindLogout() {
        login();

        updateProfile("Workflow", "01222222222");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("h1.title"), "Profile Updated"));

        Assert.assertEquals(requestLoan("1000", "100"), "Approved");

        open("findtrans.htm");
        waitForOptions(By.id("accountId"));
        type(By.id("criteria.fromDate"), "01-01-2020");
        type(By.id("criteria.toDate"), "12-31-2030");
        submitFindForm("findByDateRangeForm");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector("h1.title"), "Transaction Results"));

        logout();
        Assert.assertTrue(driver.getCurrentUrl().contains("index.htm"));
    }
}
