package com.apinvoice.rpa;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;

import java.util.Set;

public class Page extends RobotDriverWrapper {

    protected final FunctionsViews functionsViews;

    public Page(Logger logger) {
        super(logger);
        functionsViews = new FunctionsViews();
    }

    protected void switchToTargetWindow(String title) {
        Set<String> windowHandles = driver.getWindowHandles();
        for (String windowHandle : windowHandles) {
            if (StringUtils.equalsIgnoreCase(driver.switchTo().window(windowHandle).getTitle(), title)) {
                break;
            }
        }
    }


}
