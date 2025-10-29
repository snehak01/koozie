package com.apinvoice.rpa;

import com.workfusion.automation.rpa.driver.DriverType;
import com.workfusion.rpa.driver.Driver;
import com.workfusion.rpa.helpers.RPA;
import com.workfusion.rpa.helpers.utils.ApiUtils;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;

import java.util.concurrent.TimeUnit;


public class RobotDriverWrapper {

    protected static final String DESKTOP_DRIVER = "desktop";
    protected static final String CHROME_DRIVER = "chrome";
    protected final Logger logger;
    protected final Driver driver;
    protected final WebDriverWait wait;


    public RobotDriverWrapper(Logger logger) {
        this.logger = logger;
        this.driver = ApiUtils.driver();
        driver.manage().timeouts().implicitlyWait(8L, TimeUnit.SECONDS)
                .pageLoadTimeout(Long.parseLong("15"), TimeUnit.SECONDS)
                .setScriptTimeout(Long.parseLong("30"), TimeUnit.SECONDS);
        this.wait = new WebDriverWait(driver, 60);
        clearChromeCookies();
        logger.info("inside robotdriverwrapper" + driver == null ? "null driver" : "not null");
    }

    private void clearChromeCookies() {
        try {
            driver.switchDriver(DriverType.CHROME.getDriverType());
            driver.manage().deleteAllCookies();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    protected void openChrome(String URL) {
        RPA.openChrome(URL);
    }

}