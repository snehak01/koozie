package com.apinvoice.utils;

import java.awt.AWTException;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.workfusion.odf2.service.s3.S3Bucket;
import com.workfusion.odf2.service.s3.S3Service;
import com.workfusion.rpa.driver.Driver;
import com.workfusion.rpa.helpers.RPA; 
public class ErrorHandler {
	private Logger logger;
	private S3Service s3Service;
	private Driver driver;
	private final String S3_BUCKET = Constants.S3_BUCKET;
	private static final String S3_INVOICE_FOLDER = Constants.S3_INVOICE_FOLDER;
	private static final String S3_EXCEPTION_SCREENSHOT_FOLDER = Constants.S3_EXCEPTION_SCREENSHOT_FOLDER;

	public ErrorHandler(Logger logger, S3Service s3Service,Driver driver) {
		super();
		this.logger = logger;
		this.s3Service = s3Service;
		this.driver = driver;
	}

	public String getScreenShot() {
		String linkToFileOnS3 = "";
		try {
			logger.debug(" Taking a screenshot of error ");
			RPA.timeouts(15 * 1000);
			byte[] screen = driver.getScreenshotAs(OutputType.BYTES);
			String S3_FOLDER = S3_INVOICE_FOLDER + "/" + S3_EXCEPTION_SCREENSHOT_FOLDER;

			if (screen != null  && screen.length > 0) {			
				S3Bucket s3Bucket = s3Service.getBucket(S3_BUCKET);
				String fileName = S3_FOLDER+"/"+"errorScreenshot" + UUID.randomUUID() + ".png";			
				linkToFileOnS3 = s3Bucket.put(screen, fileName).getDirectUrl();
				logger.info(" linkToFileOnS3 - " + linkToFileOnS3);
			}else {
				byte[] file = takeScrenshot();								
				if (file != null  && file.length > 0) {					
					S3Bucket s3Bucket = s3Service.getBucket(S3_BUCKET);
					String fileName = S3_FOLDER+"/"+"errorScreenshot" + UUID.randomUUID() + ".png";				
					linkToFileOnS3 = s3Bucket.put(file, fileName).getDirectUrl();
					logger.info(" linkToFileOnS3 - " + linkToFileOnS3);
				}
			}					
		} catch (WebDriverException e) {
			logger.error("Exception inside getScreenShot() " + e.toString());
		} catch (IOException e) {
			logger.error("Exception inside getScreenShot() " + e.toString());
		}

		return linkToFileOnS3;
	}

	public byte[] takeScrenshot() throws IOException {

		byte[] bytes = null;
		try {
			Point pos = driver.manage().window().getPosition();
			Dimension dim = driver.manage().window().getSize();
			BufferedImage screenFullImage = new Robot().createScreenCapture(new Rectangle(pos.x, pos.x, dim.width, dim.height));					
			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			ImageIO.write(screenFullImage, "jpg", baos);
			bytes = baos.toByteArray();
		} catch (AWTException e) {
			logger.error("Exception inside getScreenShot() " + e.toString());
		} 
		return bytes;

	}
}
