package com.apinvoice.processor;

import static com.workfusion.rpa.helpers.RPA.driver;
import static com.workfusion.rpa.helpers.RPA.pressTab;
import static com.workfusion.rpa.helpers.RPA.sendKeys;
import static com.workfusion.rpa.helpers.RPA.sleep;
import static com.workfusion.rpa.helpers.RPA.switchTo;

import java.sql.SQLException;
import java.util.Set;

import javax.inject.Inject;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.apinvoice.rpa.screen.ebs.EBSDesktopApp;
import com.apinvoice.utils.KeyUtilities;
import com.workfusion.automation.rpa.driver.DriverType;
import com.workfusion.bot.service.SecureEntryDTO;
import com.workfusion.odf2.service.vault.SecretsVaultService;
import com.workfusion.rpa.driver.Driver;
import com.workfusion.rpa.helpers.RPA;

public class SubmissionProcessor {

    private final Logger log;
    private final ConfigRepository configRepository;
    private final EBSDesktopApp ebsDesktopApp;
    private final InputRepository inputRepository;
    private final XpathConfigRepository xpathConfigRepository;
    private String currentPageTitle = "";
    private String currentWindowHandle = "";
    private int retryCount = 1;
    
	private final SecretsVaultService secretsVault;

    @Inject
    public SubmissionProcessor(Logger log, ConfigRepository configRepository,XpathConfigRepository xpathConfigRepository, EBSDesktopApp ebsDesktopApp, InputRepository inputRepository,SecretsVaultService secretsVault) {
        this.log = log;
        this.configRepository = configRepository;
        this.ebsDesktopApp = ebsDesktopApp;
        this.inputRepository = inputRepository;
		this.xpathConfigRepository = xpathConfigRepository;
        this.secretsVault = secretsVault;
    }

    public void executeSubmission(Driver driver, String inputTransactionUuid,SecretsVaultService secretsVault) throws Exception {
    	clearChromeCookies(driver);
    	loginAndDownloadEbsLauncher(driver);
    	ebsDesktopApp.executeEbsDeskApp(driver, inputTransactionUuid,secretsVault);
    }

    private void clearChromeCookies(Driver driver) throws SQLException {
        log.info("Clearing chrome cookies ...");
        String clearBrowseUrl = xpathConfigRepository.getByKey(Constants.CLEAR_BROWSE_DATA_URL, log);
        RPA.openChrome(clearBrowseUrl);

        driver.switchDriver(DriverType.CHROME.toString());

        sleep(500);
        sendKeys(KeyUtilities.kTAB);
        sleep(500);
        sendKeys(KeyUtilities.kENTER);
        sleep(500);

        log.info("Chrome cookies cleared ...");
    }

    public void loginAndDownloadEbsLauncher(Driver driver) throws SQLException {
        log.info("Login to OneLogin Portal ...");
        String isProd = configRepository.getByName(Constants.IS_PROD, log);
        String isUat = configRepository.getByName(Constants.IS_UAT, log);
        String prodOneLoginUrl = configRepository.getByName(Constants.INVOICE_PROD_ONE_LOGIN_URL, log);
        String nonProdOneLoginUrl = configRepository.getByName(Constants.INVOICE_NON_PROD_ONE_LOGIN_URL, log);
        
        SecureEntryDTO credentials = secretsVault.getEntry(configRepository.getByName(Constants.ONE_LOGIN_CREDS, log));
        
        String userName = credentials.getKey();//configRepository.getByName(Constants.INVOICE_ONE_LOGIN_USER_NAME, log);
        String userPassword = credentials.getValue();//configRepository.getByName(Constants.INVOICE_ONE_LOGIN_PASSWORD, log);

        log.info("All credentials fetched.");
        try {
            if (isProd.equalsIgnoreCase("true")) {
                log.info("Running Invoice Production...");
                RPA.openLinkInNewWindow(prodOneLoginUrl);
                //RPA.openChrome(prodOneLoginUrl);
            } else {
                log.info("Running Invoice Non-Production...");
                RPA.openLinkInNewWindow(nonProdOneLoginUrl);
                //RPA.openChrome(nonProdOneLoginUrl);
            }
        } catch (Exception ex) {
            if (retryCount < 5) {
                retryCount++;
                loginAndDownloadEbsLauncher(driver);
            } else {
                throw new RuntimeException(ex);
            }
        }

        driver.switchDriver(DriverType.CHROME.toString());
        currentPageTitle = driver().getTitle();
        currentWindowHandle = driver.getWindowHandle();
        log.info("Page Title: {}", currentPageTitle);
        log.info("Browser's current window (tab) handle ID: {}", currentWindowHandle);

        //handlePageLoading("//*[@id='search-input']", driver, 1000, 10);

        sleep(1500);
        String oneLoginUsername = xpathConfigRepository.getByKey(Constants.ONE_LOGIN_USERNAME_XPATH, log);
        log.info("oneLoginUsername: {}", oneLoginUsername);
        RPA.$(By.id(oneLoginUsername)).doubleClick();
        sendKeys(userName);
        RPA.pressEnter();

        sleep(1500);
        String oneLoginPassword = xpathConfigRepository.getByKey(Constants.ONE_LOGIN_PASSWORD_XPATH, log);
        RPA.$(By.id(oneLoginPassword)).doubleClick();
        sendKeys(userPassword);
        RPA.pressEnter();
        sleep(3000);
        String oneLoginBrowserXpath = xpathConfigRepository.getByKey(Constants.ONE_LOGIN_BROWER_XPATH, log);
        handlePageLoading(oneLoginBrowserXpath, driver, 1000, 5);
        
        String oneLoginSkipXpath = xpathConfigRepository.getByKey(Constants.ONE_LOGIN_SKIP_XPATH, log);
        scrollDownPageTillElementVisible(oneLoginSkipXpath, driver, 1, 5);
        RPA.$(By.xpath(oneLoginSkipXpath)).doubleClick();

        String searchInputXapth = xpathConfigRepository.getByKey(Constants.EBS_SEARCH_INPUT_XPATH, log);
        String ebsApManagerXpath = xpathConfigRepository.getByKey(Constants.EBS_AP_MANAGER_XPATH, log);
        
        if (isProd.equalsIgnoreCase("true")) {
            sleep(2000);
            RPA.$(By.id(searchInputXapth)).doubleClick();
            sendKeys(Constants.EBS_PROD);
            sleep(1000);
            String ebsProdXpath = xpathConfigRepository.getByKey(Constants.EBS_PROD_XPATH, log);
            RPA.$(By.xpath(ebsProdXpath)).click();
            sleep(2000);
            Set<String> windowHandleList1 = driver.getWindowHandles();
            int setIndex = 1;
            for (String s : windowHandleList1) {
                if (setIndex == 3) {
                    log.info("Switching to window: {}", s);
                    RPA.switchTo().window(s);
                    break;
                }
                setIndex++;
            }
            currentPageTitle = driver().getTitle();
            currentWindowHandle = driver.getWindowHandle();
            log.info("Page Title: {}", currentPageTitle);
            log.info("Browser's current window (tab) handle ID: {}", currentWindowHandle);
            
            handlePageLoading(ebsApManagerXpath, driver, 10000, 5);
            homePageOracle(driver);
        } else {
            sleep(2000);
            currentPageTitle = driver().getTitle();
            RPA.$(By.id(searchInputXapth)).doubleClick();
            if (isUat.equalsIgnoreCase("true")) {
                sendKeys(Constants.EBS_TRAINING);
                String ebsTrainingXpath = xpathConfigRepository.getByKey(Constants.EBS_TRAINING_XPATH, log);
                RPA.$(By.xpath(ebsTrainingXpath)).click();
                sleep(2000);
            } else {
                sendKeys(Constants.EBS_DEV1);
                String ebsDev1Xpath = xpathConfigRepository.getByKey(Constants.EBS_DEV1_XPATH, log);
                RPA.$(By.xpath(ebsDev1Xpath)).click();
                sleep(2000);
            }

            Set<String> windowHandleList2 = driver.getWindowHandles();
            int setIndex = 1;
            for (String s : windowHandleList2) {
                if (setIndex == 3) {
                    log.info("Switching to window handle: {}", s);
                    RPA.switchTo().window(s);
                    break;
                }
                setIndex++;
            }

            currentPageTitle = driver().getTitle();
            log.info("Current window title: {}", currentPageTitle);
            String proccedButtonXpath = xpathConfigRepository.getByKey(Constants.PROCEED_BUTTON_XPATH, log);
            handlePageLoading(proccedButtonXpath, driver, 1000, 10);
            RPA.$(By.xpath(proccedButtonXpath)).doubleClick();
            sleep(3000);

            currentPageTitle = driver().getTitle();
            log.info("Current window title: {}", currentPageTitle);
            if (currentPageTitle.equalsIgnoreCase("Site is not secure")) {
                RPA.$(By.xpath(proccedButtonXpath)).doubleClick();
            }

            handlePageLoading(ebsApManagerXpath, driver, 10000, 5);

            homePageOracle(driver);
        }
    }

    private void homePageOracle(Driver driver) throws SQLException {
        log.info("Oracle Dashboard.");
        String ebsApManagerXpath = xpathConfigRepository.getByKey(Constants.EBS_AP_MANAGER_XPATH, log);
        handlePageLoading(ebsApManagerXpath, driver, 10000, 10);

        currentPageTitle = driver().getTitle();
        currentWindowHandle = driver.getWindowHandle();
        log.info("Page Title: {}", currentPageTitle);
        log.info("Browser's current window (tab) handle ID: {}", currentWindowHandle);

        RPA.$(By.xpath(ebsApManagerXpath)).pressEnter();
        sleep(1000);
        String ebsInvoicesXpath = xpathConfigRepository.getByKey(Constants.EBS_INVOICES_XPATH, log);
        handlePageLoading(ebsInvoicesXpath, driver, 1000, 10);
        RPA.$(By.xpath(ebsInvoicesXpath)).pressEnter();
        sleep(1000);
        String ebsEntryXpath = xpathConfigRepository.getByKey(Constants.EBS_ENTRY_XPATH, log);
        handlePageLoading(ebsEntryXpath, driver, 1000, 10);
        RPA.$(By.xpath(ebsEntryXpath)).pressEnter();
        sleep(1000);
        
        String ebsInvoiceBatchesXpath = xpathConfigRepository.getByKey(Constants.EBS_INVOICE_BATCHES_XPATH, log);
        handlePageLoading(ebsInvoiceBatchesXpath, driver, 1000, 10);
        RPA.$(By.xpath(ebsInvoiceBatchesXpath)).pressEnter();

        RPA.pressEnter();
        sleep(1000);

        //Switch to Desktop to download EBS launcher file
        driver.switchDriver(DriverType.DESKTOP.toString());
        String ebsSaveAsWindow = xpathConfigRepository.getByKey(Constants.EBS_LAUNCHER_DOWNLOAD_WINDOW, log);
        sleep(1500);
        switchTo().window(ebsSaveAsWindow);
        RPA.pressEnter();
        log.info("Launcher file downloaded successfully.");

        sleep(1000);
        //Switch to Chrome browser
        driver.switchDriver(DriverType.CHROME.toString());
        sleep(1000);

        RPA.switchTo().window(currentWindowHandle);
        sleep(1000);

        String chromeDownloadWindow = xpathConfigRepository.getByKey(Constants.CHROME_DOWNLOAD_WINDOW, log);
        RPA.openLinkInNewWindow(chromeDownloadWindow);
        RPA.sleep(500);


        Set<String> windowHandleList4 = driver.getWindowHandles();
        int setIndexx = 1;
        for (String s : windowHandleList4) {
            if (setIndexx == 4) {
                log.info("Switching to window {}", s);
                RPA.switchTo().window(s);
                break;
            }
            setIndexx++;
        }

        sleep(500);
        pressTab();
        pressTab();
        pressTab();
        RPA.pressEnter();
        RPA.sleep(500);
        log.info("EBS Web Launcher Downloaded.");
        //driver.close();
    }

    public void handlePageLoading(String xPath, Driver driver, int loopTime, int maxLoop) {
        for (int i = 1; i <= maxLoop; i++) {    
            try {
                if (RPA.$(By.xpath(xPath)).isDisplayed()) {
                    break;
                } else {
                    sleep(loopTime);
                }
            } catch (Exception ex) {
               
                sleep(loopTime);
                continue;
            }
        }
    }

    public void scrollDownPageTillElementVisible(String selector, Driver driver, int wheelDown, int maxLoop) throws SQLException {
    	String scrollDownXpath = xpathConfigRepository.getByKey(Constants.SCROLL_DOWM_XPATH, log);
        
    	for (int i = 1; i <= maxLoop; i++) {
            try {
                if (RPA.$(By.xpath(selector)).isDisplayed()) {
                    break;
                } else {
                    WebElement element = driver.findElement(By.xpath(selector));
                    ((JavascriptExecutor) driver).executeScript(scrollDownXpath, element);
                }
            } catch (Exception ex) {
                WebElement element = driver.findElement(By.xpath(selector));
                ((JavascriptExecutor) driver).executeScript(scrollDownXpath, element);
                continue;
            }
        }
    }
}