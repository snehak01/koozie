package com.apinvoice.processor;


import static com.apinvoice.constant.Constants.STATUS_MOVED_TO_MINIO;
import static com.workfusion.rpa.helpers.RPA.deleteFileOnAgent;
import static com.workfusion.rpa.helpers.RPA.downloadFileOnAgent;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.ParseException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.List;

import javax.inject.Inject;

import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.email.DownloadAttachmentMails;
import com.apinvoice.utils.DateUtil;
import com.workfusion.automation.rpa.driver.DriverType;
import com.workfusion.automation.rpa.driver.RobotDriverWrapper;
import com.workfusion.odf2.service.s3.S3Bucket;
import com.workfusion.odf2.service.s3.S3Service;
import com.workfusion.rpa.driver.Driver;
import com.workfusion.rpa.helpers.RPA;

public class MinioStorage {

	private static final String S3_INVOICE_FOLDER = Constants.S3_INVOICE_FOLDER;
	private final String S3_BUCKET = Constants.S3_BUCKET;
	S3Service s3Service;
	Logger log;

	@Inject
	public MinioStorage(S3Service s3Service, Logger log) {
		this.log = log;
		this.s3Service = s3Service;
	}


	public String getInvoice(Driver driver, String miniourl) {
		//log.info("Downloading invoice from Minio");
		driver.switchDriver(DriverType.DESKTOP.toString());
		String path = downloadFileOnAgent(miniourl);
		log.info("MINIO_URL: {}", miniourl);
		log.info("Downloaded directory path: {}", path);
		return path;
	}

	public void deleteDownloadedInvoice(Driver driver, String downloadPath) {
		if(!downloadPath.isEmpty()) {
			log.info("Downloading invoice from MinIO");
			driver.switchDriver(DriverType.DESKTOP.toString());
			log.info("deleting file from download folder");
			RPA.deleteFileOnAgent(downloadPath);
			log.info("Invoice File deleted");
		}
	}

	public List<InputModel> moveInvoicesToMinio(S3Service s3Service, Logger log, RobotDriverWrapper wrapper, List<DownloadAttachmentMails> downloadAttachmentMails, DateUtil dateUtil) throws ParseException {
		log.info("Storing downloaded invoices to S3 Cloud storage.");
		List<InputModel> emailList = new LinkedList<InputModel>();
		String transactionUuid = "";
		String year = dateUtil.getYear();
		String month = dateUtil.getMonth();
		String date = dateUtil.getCurrentDate();
		String fullDate = dateUtil.getCurrentDateYearFirst();		

		downloadAttachmentMails.forEach(emails -> {

			String batch = "";
			String uuid = emails.getUuid();
			String supplierName = emails.getSupplierName();
			String emailSubject = emails.getEmailSubject();
			String fileName = emails.getAttachedFileName();
			String downloadedFilePath = emails.getFilePath();

			String linkToFileOnS3 = "";
			String S3_FOLDER = S3_INVOICE_FOLDER + "/" + year + "/" + month + "/" + date + "/" + supplierName;
			S3Bucket s3Bucket = s3Service.getBucket(S3_BUCKET);
			Path path = Paths.get(downloadedFilePath);
						
			String downloadedFileName = FilenameUtils.getName(downloadedFilePath);
			log.info("downloadedFileName : {}", downloadedFileName);
			downloadedFileName = downloadedFileName.replaceAll(" ", "_").replace("#","");
			log.info("downloadedFileName after replacing _ : {}", downloadedFileName);
			String filePathToUpload = S3_FOLDER + "/" + FilenameUtils.getName(downloadedFileName);
			log.info("filePathToUpload : {}", filePathToUpload);
			
			try {
				linkToFileOnS3 = s3Bucket.put(Files.readAllBytes(path), filePathToUpload).getDirectUrl();
				
				if (linkToFileOnS3.contains("%20")) {
					linkToFileOnS3 = linkToFileOnS3.replaceAll("%20", " ");
				}				
				deleteFileOnAgent(path.toString());

			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			log.info("Minio URL of the file is : {}", linkToFileOnS3);

			emailList.add(new InputModel(fullDate, batch, supplierName, emailSubject, fileName, linkToFileOnS3, STATUS_MOVED_TO_MINIO, transactionUuid, uuid, "", ""));
		});
		return emailList;
	}

	public String moveFileToMinio(S3Service s3Service, Logger log, DateUtil dateUtil, String filePath) throws ParseException {
		String year = dateUtil.getYear();
		String month = dateUtil.getMonth();
		String date = dateUtil.getCurrentDate();
		String s3_bucket = "518887";
		String s3_folder = "Weekly_Reports/" + year + "/" + month + "/" + date;
		String weekly_report_url = "";
		S3Bucket s3bucket = s3Service.getBucket(s3_bucket);
		Path path = Paths.get(filePath);
		String filePathToUpload = s3_folder + "/" + FilenameUtils.getName(filePath);

		try {
			weekly_report_url = s3bucket.put(Files.readAllBytes(path), filePathToUpload).getDirectUrl();
			//delete file from downloaded local path
			deleteFileOnAgent(path.toString());
			String isDeleted = FilenameUtils.getName(filePath);
			log.info("is file deleted from Downloaded path : {}", isDeleted.isEmpty());

		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		return weekly_report_url;
	}

	public String getSupplierName(String sender_email_id) {
		String[] split_email_arr = sender_email_id.split("@");
		String[] supplier_name = split_email_arr[1].split("\\.");
		return supplier_name[0];
	}

	public String getBatchName() {
		ZonedDateTime currentZone = ZonedDateTime.now();
		ZoneId usa = ZoneId.of("America/New_York");
		ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
		DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
		String formatedDateTime1 = usaZone.format(formattedDate);

		String custom_date = formatedDateTime1.replace("-", "");

		return "BOT" + custom_date + "SLS";
	}

	public String downloadMinioZip(S3Service s3Service, RobotDriverWrapper wrapper) {
		log.info("Inside downloadMinioZip");
		wrapper.switchDriver(DriverType.DESKTOP);
		S3Bucket s3bucket = s3Service.getBucket("doc-upload");
		URL zipUrl = s3bucket.getUrl("unit1.zip"); // add any zip name ,it should be present in minio under koozie-group
		log.info("In downloadMinioZip () MINIO_URL {}", zipUrl);
		String path = downloadFileOnAgent(zipUrl.toString());
		log.info("path {}", path);
		return path;
	}
}
