package com.apinvoice.email;

import static com.workfusion.rpa.helpers.RPA.clipboardText;
import static com.workfusion.rpa.helpers.RPA.sendKeys;
import static com.workfusion.rpa.helpers.RPA.sleep;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.apinvoice.utils.FunctionsViews;
import com.apinvoice.utils.KeyUtilities;
import com.workfusion.rpa.helpers.RPA;
import com.workfusion.studio.rpa.recorder.api.StringRepresentations;
import com.workfusion.studio.rpa.recorder.api.WindowDescriptor;
import com.workfusion.studio.rpa.recorder.api.types.RList;
import com.workfusion.studio.rpa.recorder.api.types.RString;

import lombok.Getter;

@Getter
public class DownloadAttachmentMails {
   
    private Logger logger;
    private FunctionsViews functionsViews;
    private String validate_value = "";
    private RList emailApiList;
    private ConfigRepository configRepository;
    private XpathConfigRepository xpathConfigRepository;
    private String supplierName;
    private String emailSubject;
    private String attachedFileName;
    private String filePath;
    private String uuid;

   
    @Inject
    public DownloadAttachmentMails(Logger logger, FunctionsViews functionsViews, ConfigRepository configRepository,XpathConfigRepository xpathConfigRepository) {
        this.logger = logger;
        this.functionsViews = functionsViews;
        this.configRepository = configRepository;
        this.xpathConfigRepository = xpathConfigRepository;
    }

    public DownloadAttachmentMails(String uuid, String supplierName, String emailSubject, String attachedFileName, String filePath) {
        this.uuid = uuid;
        this.supplierName = supplierName;
        this.emailSubject = emailSubject;
        this.attachedFileName = attachedFileName;
        this.filePath = filePath;
    }

    public List<DownloadAttachmentMails> initProcess(String rpaEmailBox, String sendEmailBox, String pathDownloadAttachment) throws Exception {
        logger.info("Reading emails.");
        openOutlook();
        collapseExistMail(rpaEmailBox, sendEmailBox);
        updateFolders(rpaEmailBox);
        filterUnread(rpaEmailBox);
        filterAttachment(rpaEmailBox);
        findMails(rpaEmailBox);

        List<DownloadAttachmentMails> emailList = new LinkedList<DownloadAttachmentMails>();
        if (!validate_value.isEmpty()) {
            emailList = dowloadAllAttachements(rpaEmailBox, pathDownloadAttachment);
        }
        return emailList;
    }

    private void openOutlook() {
    	sleep(12000);
        logger.info("Opening Outlook.");
        sendKeys(KeyUtilities.kWIN);
        sleep(1000);
        sendKeys("outlook");
        sleep(1000);
        sendKeys(KeyUtilities.kENTER);
        sleep(5000);
    }

    private void collapseExistMail(String rpaEmailBox, String sendEmailBox) throws Exception {
        logger.info("Collapse Exist emails.");
        sleep(10000);
        String draft_xpath = xpathConfigRepository.getByKey(Constants.RPA_CLICK_DRAFTS, logger);
        String outlookWindow = xpathConfigRepository.getByKey(Constants.OUTLOOK_WINDOW_XPATH, logger);
        logger.info("outlookWindow.",outlookWindow);
        try {
        	//need to verify outlook is open or not if not press enter again
        	try {
                RPA.switchToExistingWindow(new WindowDescriptor("", "(?i).*\\Q - Outlook\\E.*", false, true).toString());
                functionsViews.loadTitleOutlook(rpaEmailBox);
                RPA.$(draft_xpath).doubleClick();
            } catch (Exception ex) {
                RPA.pressEnter();
            }
            try {
                RPA.switchToExistingWindow(new WindowDescriptor("", "(?i).*\\Q - Outlook\\E.*", false, true).toString());
                functionsViews.loadTitleOutlook(rpaEmailBox);
                RPA.$(draft_xpath).doubleClick();
            } catch (Exception ex) {
                RPA.$(draft_xpath).doubleClick();
            }
        } catch (Exception ex) {
            logger.info("Retrying outlook operation");
            int iteration = 1;
            for(int i = iteration;i<=3;i++) {
            	iteration = iteration+1;
            	collapseExistMail(rpaEmailBox, sendEmailBox);          	          		
            }
            if(iteration==3) {
        		throw new Exception(ex);
        	}
        }
        sleep(2500);
    }

    private void updateFolders(String rpaEmailBox) {
        logger.info("Updating Folders.");
        functionsViews.loadTitleOutlook(rpaEmailBox);
        sendKeys(KeyUtilities.kALT_JS1);
        sleep(2000);
        sendKeys("S");
        sleep(10000);
    }

    private void filterUnread(String rpaEmailBox) {
        logger.info("Filter Unread Emails.");
        functionsViews.loadTitleOutlook(rpaEmailBox);
        sendKeys(KeyUtilities.kALT_H);
        sendKeys("l");
        sleep(2000);
        functionsViews.loadNetToolWindow();
        sendKeys("u");
        sleep(2000);
    }

    private void filterAttachment(String rpaEmailBox) {
        logger.info("Filter Attachments emails.");
        functionsViews.loadTitleOutlook(rpaEmailBox);
        sendKeys(KeyUtilities.kALT_H);
        sendKeys("l");
        sleep(2000);
        functionsViews.loadNetToolWindow();
        sendKeys("h");
        sleep(2000);
    }

    private void findMails(String rpaEmailBox) {
        logger.info("Find Emails.");
        functionsViews.loadTitleOutlook(rpaEmailBox);
        RPA.setClipboardText("");
        sendKeys(KeyUtilities.kCTRL_A);
        RPA.pressCtrlC();
        sleep(1500);

        //for Large number of emails, it takes time to copy email content
        // Hence handling 45 secs time
        checkForCopyEmailComplete(validate_value);
        validate_value = clipboardText();

        if (validate_value.isEmpty()) {
            logger.info("No emails found.");
        } else {
            logger.info(validate_value);
            emailApiList = StringRepresentations.listFromString(RString.of(clipboardText()), "\n", "", true);
            logger.info("Number of invoices received: {}", emailApiList.size().intValue() - 1);
            emailApiList.forEach(email -> logger.info(email.toString()));
            logger.info("Total emails received: {}", emailApiList.size().intValue() - 1);
        }
    }

    private List<DownloadAttachmentMails> dowloadAllAttachements(String rpaEmailBox, String downloadFolderPath) throws Exception {
        logger.info("Downloading all attachments in - Documents\\Download Files\\");
        String isProd = configRepository.getByName(Constants.IS_PROD, logger);
        List<DownloadAttachmentMails> temp_list = new LinkedList<DownloadAttachmentMails>();
       
        sendKeys(KeyUtilities.kCTRL_A);
        sendKeys(KeyUtilities.kALT_JS1);
        sendKeys("Y");
        sleep(2000);

        handleOutlookSecurityPopUp();
        checkForAttachmentsDownloadComplete();
        
        String emailSubjectXpath = xpathConfigRepository.getByKey(Constants.EMAIL_SUBJECT_XPATH, logger);       
        logger.info("Start reading emails.");
        
        for (int i = 1; i <= emailApiList.size().intValue() - 1; i++) {      	
            functionsViews.loadTitleOutlook(rpaEmailBox);
            logger.info("Email number: {}", i);
            readEmailIteration(rpaEmailBox, emailSubjectXpath, i);
            
            String supplierNameXpath = xpathConfigRepository.getByKey(Constants.SUPPIER_NAME_XPATH, logger);          
            emailSubject = RPA.$(emailSubjectXpath).getText();
            logger.info("Email Subject: {}", emailSubject);

            supplierName = getSupplierName(RPA.$(supplierNameXpath).getText());
            logger.info("Supplier Name: {}", supplierName);
            
            String totalAttachmentsXpath = xpathConfigRepository.getByKey(Constants.TOTAL_ATTACHEMENTS_XPATH, logger);
            int totalAttachments = getTotalAttachments(RPA.$(totalAttachmentsXpath).getText());
            logger.info("Total Attachments found: {}", totalAttachments);

            String tempSupplierName = supplierName;

            for (int inv = 1; inv <= totalAttachments; inv++) {
                renameAndMoveFileToVendorFldr(downloadFolderPath, isProd, temp_list, tempSupplierName, inv);
            }
            sleep(1000);
        }
        logger.info("Email Details:");
        temp_list.forEach(emails -> logger.info("UUID: {}, Supplier Name: {}, Email Subject: {}, Attached File Name: {}, File Down Path: {}", emails.uuid, emails.supplierName, emails.emailSubject, emails.attachedFileName, emails.filePath));
        /*
        } catch (Exception ex) {
            makeAllUnread(rpaEmailBox);
            RPA.close();
            temp_list.forEach(path -> {
                String downloadedFilePath = path.getFilePath();
                Path filePath = Paths.get(downloadedFilePath);
                deleteFileOnAgent(filePath.toString());
            });
            initProcess(rpaEmailBox, downloadFolderPath);
        }
        */
        return temp_list;
    }

	private void readEmailIteration(String rpaEmailBox, String emailSubjectXpath, int i) throws Exception {
		if (i == 1 && (emailApiList.size().intValue() - 1) > 1) {
		    //If received multiple emails for first email
		    logger.info("Pressing Right and Up Key for first Email.");
		    sendKeys(KeyUtilities.kRIGHT);
		    sleep(2000);
		    handleOutlookLoading(emailSubjectXpath, rpaEmailBox, 5000, 30);
		    sendKeys(KeyUtilities.kUP);
		    handleOutlookLoading(emailSubjectXpath, rpaEmailBox, 1000, 30);               
		    functionsViews.loadTitleOutlook(rpaEmailBox);               
		} else if (i == 1 && (emailApiList.size().intValue() - 1) == 1) {
		    //if received only one email
		    sendKeys(KeyUtilities.kRIGHT);
		    sleep(2000);
		    handleOutlookLoading(emailSubjectXpath, rpaEmailBox, 2000, 30);               
		    functionsViews.loadTitleOutlook(rpaEmailBox);               
		} else {
		    logger.info("Pressing Down key");
		    sendKeys(KeyUtilities.kDOWN);
		    sleep(2000);
		    handleOutlookLoading(emailSubjectXpath, rpaEmailBox, 1000, 10);              
		    functionsViews.loadTitleOutlook(rpaEmailBox);                
		}
	}

	private void renameAndMoveFileToVendorFldr(String downloadFolderPath, String isProd,
			List<DownloadAttachmentMails> temp_list, String tempSupplierName, int inv)
			throws SQLException, IOException {
		String totalAttachmentsXpath;
		uuid = UUID.randomUUID().toString();
		totalAttachmentsXpath = xpathConfigRepository.getByKey(Constants.TOTAL_ATTACHEMENTS_XPATH, logger);
		totalAttachmentsXpath = totalAttachmentsXpath.replace("1",String.valueOf(inv));
		String temp = RPA.$(totalAttachmentsXpath).getText();
		attachedFileName = getFileName(temp);
		logger.info("Attachment number {}, File Name: {}", inv, attachedFileName);
		if (!attachedFileName.equalsIgnoreCase("invalid file")) {
		    if (attachedFileName.contains(" ") || attachedFileName.contains("#")) {
		        //Remove white space from file name
		        // Provide the source file path and name
		        logger.info("Found space in the file name: {}", attachedFileName);
		        File oldFile = new File(downloadFolderPath + supplierName + "\\" + attachedFileName);
		        String updatedFileName = attachedFileName;
		        updatedFileName = updatedFileName.replaceAll("#", "");
		        updatedFileName = updatedFileName.replaceAll("  ", "_");
		        updatedFileName = updatedFileName.replaceAll(" ", "_");
 
		        // Provide the new file name
		        File newFile = new File(downloadFolderPath + supplierName + "\\" + updatedFileName);
		        // Rename the file
		        if (oldFile.renameTo(newFile)) {
		            attachedFileName = updatedFileName;
		            logger.info("File renamed successfully.");
		        } else {
		            logger.info("File renaming failed.");
		        }
		    }
 
		    if (isProd.equalsIgnoreCase("false")) {
		        logger.info("Moving file to vendor specific folder.");
		        String tempDownloadedPath = downloadFolderPath + tempSupplierName + "\\" + attachedFileName;
		        supplierName = moveFileToVendorFolder(emailSubject, attachedFileName, tempDownloadedPath, downloadFolderPath);
		    }
 
		    filePath = downloadFolderPath + supplierName + "\\" + attachedFileName;
		    temp_list.add(new DownloadAttachmentMails(uuid, supplierName, emailSubject, attachedFileName, filePath));
		}
	}

	private void handleOutlookSecurityPopUp() {
		try {
        	String enable_micro_xpath = xpathConfigRepository.getByKey(Constants.ENABLE_MICRO_XPATH, logger);
        	String outlook_secirity_notice_window = xpathConfigRepository.getByKey(Constants.OUTLOOK_SECURITY_NOTICE, logger);
        	logger.info("outlook_secirity_notice_window:"+outlook_secirity_notice_window);
        	logger.info("enable_micro_xpath:"+enable_micro_xpath);
        	try {
            	sleep(2000);
                RPA.switchToExistingWindow(new WindowDescriptor("", outlook_secirity_notice_window, false, true).toString());
                RPA.$(enable_micro_xpath).click();               
                RPA.sleep(1000);
            } catch (Exception e) {
                sleep(1000);
                RPA.switchToExistingWindow(new WindowDescriptor("", outlook_secirity_notice_window, false, true).toString());
                RPA.$(enable_micro_xpath).click();               
                RPA.sleep(1000);
            }
        } catch (Exception e) {
            RPA.sleep(2000);
            logger.info("Micros already enabled, no warning pop-up  :"+e.toString());
        }
	}

    private void checkForCopyEmailComplete(String emailContent) {
        int count;
        for (count = 0; count <= 45; count++) {
            if (!emailContent.isEmpty()) {
                break;
            } else {
                sleep(1000);
            }
        }
    }

    private void checkForAttachmentsDownloadComplete() throws Exception {
        // Wait till all attachments download
        // Once all attachments downloaded, pop-up will appear
        // We need to wait till the pop-up appear
        int count = 0;
        for (count = 1; count <= 90; count++) {
            try {
            	String outlookWindowTitle = xpathConfigRepository.getByKey(Constants.OUTLOOK_WINDOW_TITLE, logger);
                RPA.switchToExistingWindow(new WindowDescriptor("", outlookWindowTitle, false, false).toString());                
                sleep(1000);
                String attachmentsSaveWindowXpath = xpathConfigRepository.getByKey(Constants.TOTAL_ATTACHEMENTS_SAVE_WINDOW_XPATH, logger);
                logger.info("attachmentsSaveWindowXpath:"+attachmentsSaveWindowXpath);
                if (RPA.exists(attachmentsSaveWindowXpath)) {
                    sleep(1000);
                    RPA.pressEnter();
                    break;
                }
            } catch (Exception ex) {
                logger.warn("Waiting for attachments download..."+ex.toString());
                sleep(10000);
                if (count == 90) {
					throw new Exception(ex);
				} else {
					continue;
				}
               
            }
        }
    }

    private String getSupplierName(String emailAddress) {
        String[] domainName = emailAddress.split("@", 2);
        String[] vendorName = domainName[1].split(".com", 2);
        return vendorName[0].toUpperCase();
    }

    private String getFileName(String emailAttachmentName) {
        if (emailAttachmentName.toLowerCase().contains(".pdf")) {
            String[] splitAttachmentsName = emailAttachmentName.split("(?i).pdf", 2);
            return splitAttachmentsName[0] + ".pdf";
        } else if (emailAttachmentName.toLowerCase().contains(".jpg")) {
            String[] splitAttachmentsName = emailAttachmentName.split("(?i).jpg", 2);
            return splitAttachmentsName[0] + ".jpg";
        } else {
            return "invalid file";
        }
    }

    private int getTotalAttachments(String emailAttachmentName) {
        String[] attachments;
        if (emailAttachmentName.contains("KB 1 of ")) {
            attachments = emailAttachmentName.split("KB 1 of ", 2);
        } else {
            attachments = emailAttachmentName.split("MB 1 of ", 2);
        }
        String totalAttachments = "" + attachments[1].charAt(0);
        //Checking if there are more than 9 attachments.
        if (attachments[1].charAt(1) != ' ') {
            logger.info("More than ten invoices found.");
            totalAttachments = totalAttachments + attachments[1].charAt(1);
        }
        return Integer.parseInt(totalAttachments);
    }

    public void markAllReadAndMove(String rpaEmailBox) {
        logger.info("All emails details saved to datastore, making all email read.");
        functionsViews.loadTitleOutlook(rpaEmailBox);
        sendKeys(KeyUtilities.kCTRL_Q); //First mark read the last selected email

        sendKeys(KeyUtilities.kCTRL_A);
        sendKeys(KeyUtilities.kCTRL_Q);
        sendKeys(KeyUtilities.kCTRL_SHIFT_V);
        sleep(1000);
        RPA.switchTo().window("[TITLE:Move Items]");
        sleep(1000);
        sendKeys("p");
        
        sendKeys(KeyUtilities.kENTER);
        logger.info("All email moved to Process Files folder");
        sleep(3000);
        functionsViews.loadTitleOutlook(rpaEmailBox);
        sleep(3000);
        RPA.close();
    }

    public void makeAllUnread(String rpaEmailBox) {
        logger.info("Transaction Failed, Making all emails unread.");
        functionsViews.loadTitleOutlook(rpaEmailBox);

        sendKeys(KeyUtilities.kCTRL_A);
        sendKeys(KeyUtilities.kCTRL_U);
        sleep(2000);
        RPA.close();
    }

	public void handleOutlookLoading(String selector, String rpaEmailBox, int loopTime, int maxLoop) throws Exception {
		for (int i = 1; i <= maxLoop; i++) {
			try {
				functionsViews.loadTitleOutlook(rpaEmailBox);
				break;
			} catch (NoSuchElementException ex) {
				logger.info("Outlook Loading...");
				sleep(loopTime);
				if (i == maxLoop) {
					throw new Exception(ex);
				} else {
					continue;
				}
			}
		}
	}

    private String moveFileToVendorFolder(String subject, String attachedFileName, String sourcePath, String destinationPath) throws IOException {
        String supplierName = "";

        if (subject.contains(Constants.ACUSHNET_COMPANY)) {
            supplierName = Constants.ACUSHNET_COMPANY;
        } else if (subject.contains(Constants.BALL_PRO_INC)) {
            supplierName = Constants.BALL_PRO_INC;
        } else if (subject.contains(Constants.EMBOSSING_PLUS_INC)) {
            supplierName = Constants.EMBOSSING_PLUS_INC;
        } else if (subject.contains(Constants.GARYLINE)) {
            supplierName = Constants.GARYLINE;
        } else if (subject.contains(Constants.GIACONA_CONTAINER_COMPANY_INC)) {
            supplierName = Constants.GIACONA_CONTAINER_COMPANY_INC;
        } else if (subject.contains(Constants.W_W_GRAINGER)) {
            supplierName = Constants.W_W_GRAINGER;
        } else if (subject.contains(Constants.GREEN_BAY_PACKAGING_INC)) {
            supplierName = Constants.GREEN_BAY_PACKAGING_INC;
        } else if (subject.contains(Constants.KOOZIE_GROUP_LIMITED)) {
            supplierName = Constants.KOOZIE_GROUP_LIMITED;
        } else if (subject.contains(Constants.MCMASTER_CARR_SUPPLY)) {
            supplierName = Constants.MCMASTER_CARR_SUPPLY;
        } else if (subject.contains(Constants.PRIDE_MANUFACTURING_CO_LLC)) {
            supplierName = Constants.PRIDE_MANUFACTURING_CO_LLC;
        } else if (subject.contains(Constants.TRANS_TEX_LLC)) {
            supplierName = Constants.TRANS_TEX_LLC;
        } else if (subject.contains(Constants.VERITIV_OPERATING_COMPANY)) {
            supplierName = Constants.VERITIV_OPERATING_COMPANY;
        } else if (subject.contains(Constants.MPD_HOLDINGS_INC)) {
            supplierName = Constants.MPD_HOLDINGS_INC;
        } else if (subject.contains(Constants.ULINE)) {
            supplierName = Constants.ULINE;
        } else if (subject.contains(Constants.COLORING_BOOK_SOLUTIONS)) {
            supplierName = Constants.COLORING_BOOK_SOLUTIONS;
        } else if (subject.contains(Constants.TODDY_GEAR_INC)) {
            supplierName = Constants.TODDY_GEAR_INC;
        } else if (subject.contains(Constants.PRIMEX_COLOR_COMPOUNDING_AND_ADDITIVES)) {
            supplierName = Constants.PRIMEX_COLOR_COMPOUNDING_AND_ADDITIVES;
        } else if (subject.contains(Constants.SILIPINT_INC)) {
            supplierName = Constants.SILIPINT_INC;
        } else if (subject.contains(Constants.MOSAICA_GROUP_LLC)) {
            supplierName = Constants.MOSAICA_GROUP_LLC;
        } else if (subject.contains(Constants.ST_CLOUD_ENGRAVING)) {
            supplierName = Constants.ST_CLOUD_ENGRAVING;
        }

        File fileToMove = new File(sourcePath);
        boolean fileMoved = false;
        if (fileToMove.exists()) {
            logger.info("File Exist");
            Files.createDirectories(Paths.get(destinationPath + "\\" + supplierName));
            fileMoved = fileToMove.renameTo(new File(destinationPath + "\\" + supplierName + "\\" + attachedFileName));
        }
        if (fileMoved) {
            logger.info("{} File Moved to {} Vendor Folder.", attachedFileName, supplierName);
        }
        return supplierName;
    }
    
}