package com.apinvoice.rpa.screen.ebs;

import static com.workfusion.rpa.helpers.RPA.copySelectedText;
import static com.workfusion.rpa.helpers.RPA.sendKeys;
import static com.workfusion.rpa.helpers.RPA.switchTo;
import static java.awt.datatransfer.DataFlavor.stringFlavor;

import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import javax.inject.Inject;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.NoSuchWindowException;
import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InvoiceReportModel;
import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.apinvoice.datastore.dsModel.VendorNamesModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.InvoiceReportRepository;
import com.apinvoice.datastore.dsRepository.RegexRepository;
import com.apinvoice.datastore.dsRepository.SubmissionRepository;
import com.apinvoice.datastore.dsRepository.TaxSummaryRepository;
import com.apinvoice.datastore.dsRepository.VendorNamesRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.apinvoice.pojo.GetSubmissionPojo;
import com.apinvoice.processor.MinioStorage;
import com.apinvoice.utils.DateUtil;
import com.apinvoice.utils.ErrorHandler;
import com.apinvoice.utils.KeyUtilities;
import com.apinvoice.utils.SubmissionDataManipulation;
import com.workfusion.automation.rpa.driver.DriverType;
import com.workfusion.bot.service.SecureEntryDTO;
import com.workfusion.odf2.service.s3.S3Service;
import com.workfusion.odf2.service.vault.SecretsVaultService;
import com.workfusion.rpa.driver.Driver;
import com.workfusion.rpa.helpers.RPA;
import com.workfusion.studio.rpa.recorder.api.WindowDescriptor;

public class EBSDesktopApp {
	private final Logger log;
	private final S3Service s3Service;
	private final ConfigRepository configRepository;
	private final XpathConfigRepository xpathConfigRepository;
	private final TaxSummaryRepository taxSummaryRepository;
	private final VendorNamesRepository vendorNamesRepository;
	private final InputRepository inputRepository;
	private final SubmissionRepository submissionRepository;
	private final RegexRepository regexRepository;
	private final InvoiceReportRepository invoiceReportRepository;
	private final DateUtil dateUtil;
	List<SubmissionModel> submissionFieldValueList;

	private boolean batchAlreadyExist = true;
	private boolean isFirstTransaction = false;

	private String ebsLineTotalAmt = "";
	private String ebsInvoiceAmt = "";

	private String ebsReceivedQty = "";
	private String ebsReceivedUnitPrice = "";
	private String invoiceExtendedAmt = "";

	private String suppliersUnitPriceCurrencyDiscrepancyRegexp = "";
	private String batchName;

	private String systemUser = "";
	private final SecretsVaultService secretsVault;

	@Inject
	public EBSDesktopApp(Logger log, S3Service s3Service, ConfigRepository configRepository,
			TaxSummaryRepository taxSummaryRepository, VendorNamesRepository vendorNamesRepository,
			InputRepository inputRepository, SubmissionRepository submissionRepository, RegexRepository regexRepository,
			InvoiceReportRepository invoiceReportRepository, XpathConfigRepository xpathConfigRepository,
			DateUtil dateUtil, SecretsVaultService secretsVault) {
		this.log = log;
		this.s3Service = s3Service;
		this.configRepository = configRepository;
		this.xpathConfigRepository = xpathConfigRepository;
		this.taxSummaryRepository = taxSummaryRepository;
		this.vendorNamesRepository = vendorNamesRepository;
		this.inputRepository = inputRepository;
		this.submissionRepository = submissionRepository;
		this.regexRepository = regexRepository;
		this.invoiceReportRepository = invoiceReportRepository;
		this.dateUtil = dateUtil;
		this.secretsVault = secretsVault;
	}

	public void executeEbsDeskApp(Driver driver, String inputTransactionUuid, SecretsVaultService secretsVault)
			throws Exception {
		try {
			systemUser = System.getProperty("user.name");
			log.info("System User :." + systemUser);
			executeSecurityWarning(driver);
			// RPA.sleep(8000);
			createBatchName(driver, inputTransactionUuid);
			executeSelectFolder(driver);
			executeInvoice(driver, inputRepository, submissionRepository, inputTransactionUuid);

		} catch (Exception e) {
			log.error("Error while processing data in EBS :" + e.getMessage());			
			throw new Exception("Error while processing invoice in EBS application:" + ExceptionUtils.getMessage(e));
		} 
	}

	private void executeSecurityWarning(Driver driver) throws SQLException {
		try {
			driver.switchDriver(DriverType.DESKTOP.toString());
			log.info("Handling Security Warnings.");
			RPA.sleep(1000);
			handleJavaUpdate(driver);
			String securityWarningTitle = xpathConfigRepository.getByKey(Constants.SECURITY_WINDOW_XPATH, log);
			driver.switchDriver(DriverType.DESKTOP.toString());
			RPA.switchToExistingWindow(securityWarningTitle);
			String checkBoxXpath = xpathConfigRepository.getByKey(Constants.CHECK_BOX_XPATH, log);
			RPA.$(checkBoxXpath).click();
			String runButtonXpath = xpathConfigRepository.getByKey(Constants.RUN_BUTTON_XPATH, log);
			RPA.$(runButtonXpath).click();
		} catch (Exception e) {
			log.error("Exception while handling security warning " + ExceptionUtils.getMessage(e));
		}
		// RPA.sleep(10000);
	}

	private void handleJavaUpdate(Driver driver) {
		try {
			String javaUpdateWindow = xpathConfigRepository.getByKey(Constants.JAVA_UPDATE_WINDOW, log);
			String laterButtonXpath = xpathConfigRepository.getByKey(Constants.LATER_BUTTON_XPATH, log);
			driver.switchTo().window(javaUpdateWindow);
			log.info("Handle Java Update Needed");
			RPA.$(laterButtonXpath).click();
			// RPA.sleep(5000);
		} catch (Exception ex) {
			log.warn("No Java update pop-up appeared");
		}
	}

	private void createBatchName(Driver driver, String inputTransactionUuid) throws Exception {
		log.info("In executeBatchCreation():Executing Batch Creation starts");
		RPA.sleep(10000);
		log.info("ORACLE_APPLICATION_TITLE:"+xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE,log));
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
		log.info("Post Switching Window 1");

		int retryCount = 10;
		int i = 0;
		boolean isWindowVisible = false;
		while (i != retryCount && !isWindowVisible) {
			RPA.sleep(1500);
			isWindowFound(Constants.TEXT_NOTE_XPATH);
			log.info("In executeBatchCreation() : proceed for batch name creation");
			LocalDate currentDate = LocalDate.now();
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("ddMMMyyyy");
			String formattedDate = currentDate.format(formatter).toUpperCase();
			batchName = "BOT" + formattedDate + "SLS";
			String ivoicesBatchesScreen = xpathConfigRepository.getByKey(Constants.INVOICES_BATCHES_SCREEN, log);
			isWindowVisible = waitForNewScreen(ivoicesBatchesScreen);
			log.info("Invoice Batches window visible while Batch Creation:" + isWindowVisible);
			i++;
		}	
		executeBatchCreation(isWindowVisible);
	}

	private void executeBatchCreation(boolean isWindowVisible) throws SQLException, Exception {
		if (isWindowVisible) {
			navigateToBatchCreation();
			//selectOperatingUnit();
			batchAlreadyExist = !isWindowFound(Constants.TEXT_FIELD_XPATH);
			batchAlreadyExist = !isWindowFound(Constants.TEXT_ERROR_XPATH);
			//handleErrorPopUp();
			
			if (!batchAlreadyExist) {
				log.info("New Batch created: {}", batchName);
				RPA.sleep(1500);
				RPA.keyboard().pressKey(KeyUtilities.kCTRL_L);
				RPA.sleep(1500);
				RPA.sendKeys("S");
				RPA.sleep(1500);
				RPA.pressEnter();
			}
			RPA.sleep(20000);
			log.info("Executing Batch Creation ends");
		} else {
			throw new Exception("Invoice Batches (BIC NA FIN AP Manager) is not visible ");
		}
	}

	private void navigateToBatchCreation() {
		RPA.sendKeys(KeyUtilities.kALT_V);
		RPA.sleep(1000);
		RPA.keyboard().pressKey("f");
		RPA.sleep(1000);
		RPA.sendKeys(batchName);
		RPA.pressEnter();
		RPA.sleep(1500);

		RPA.keyboard().pressKey(KeyUtilities.kALT_N);
		RPA.sendKeys(batchName);
		RPA.sleep(1500);
		RPA.pressEnter();
		RPA.sleep(1500);
	}

	private void handleErrorPopUp() throws SQLException {
		try {
			RPA.sleep(2000);
			String textErrorXpath = xpathConfigRepository.getByKey(Constants.TEXT_ERROR_XPATH, log);
			if (RPA.$(textErrorXpath).isDisplayed()) {
				batchAlreadyExist = false;
				RPA.pressEnter();
				RPA.sleep(1500);
			}
		} catch (NoSuchElementException ex) {
			log.warn("No error while selecting Operating Unit");
		}
	}

	private void selectOperatingUnit() throws SQLException {
		try {
			String textFieldXpath = xpathConfigRepository.getByKey(Constants.TEXT_FIELD_XPATH, log);
			if (RPA.$(textFieldXpath).isDisplayed()) {
				batchAlreadyExist = false;
				RPA.pressEnter();
				RPA.sleep(1500);
			}
		} catch (NoSuchElementException ex) {
			log.warn("No need to select Operating Unit");
		}
	}

	private void executeSelectFolder(Driver driver) {
		log.info("Folder selection starts");
		String folderName = "";
		try {
			folderName = configRepository.getByName(Constants.EBS_FOLDER, log);
			log.info("Folder Name: {}", folderName);

			RPA.sendKeys(KeyUtilities.kALT_L);
			RPA.sendKeys("o");
			RPA.sleep(2000);
			RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
			RPA.sendKeys(folderName);
			RPA.sleep(1500);
			RPA.pressEnter();
			RPA.sleep(1000);
			RPA.pressEnter();
			RPA.sleep(1000);
			RPA.pressEnter();

			long sleep = Long.parseLong(configRepository.getByName(Constants.FIND_ALL_RECORDS_WAIT, log));
			RPA.sleep(sleep);

		} catch (SQLException e) {
			log.error("Exception occured at folder creation");
			throw new RuntimeException("Exception occured at folder creation " + e.getMessage());
		}

		log.info("{} folder selected,Folder selection ends", folderName);
	}

	private void executeInvoice(Driver driver, InputRepository inputRepository,
			SubmissionRepository submissionRepository, String inputTransactionUuid)
					throws NumberFormatException, SQLException, ParseException, IOException,Exception {
		log.info("Invoices processing starts in EBS application");
		SubmissionDataManipulation sb = new SubmissionDataManipulation(log);
		GetSubmissionPojo pojo = new GetSubmissionPojo();
		String koozieSupplierName = "";

		for (int i = 1;; i++) {
			try {
				if (i == 1) {
					log.info("First Transaction inputTransactionUuid :" + inputTransactionUuid + " systemUser:"
							+ systemUser);
				} else {
					inputTransactionUuid = inputRepository.getExtractionCompletedTransactionsUsingSystemName(log,
							systemUser);
					log.info("Processing of " + inputTransactionUuid + " started in EBS app systemUser:" + systemUser);
				}

				if (inputTransactionUuid != null && !inputTransactionUuid.isEmpty()) {

					inputRepository.updateStatusByTransactionUuidAndSystemUser(
							Constants.STATUS_SUBMISSION_IN_PROGRESS, inputTransactionUuid, log, systemUser);
					submissionFieldValueList = submissionRepository.getEnrichedFieldValues(inputTransactionUuid,
							log);
					pojo = sb.getFetchedData(submissionFieldValueList);
					log.info("Invoice Details from DS:" + pojo.toString());
					inputRepository.updateBatchNameByTransactionUuid(batchName, inputTransactionUuid, log);

					if (i == 1) {
						RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
					} else {
						RPA.sendKeys(KeyUtilities.kCTRL_DOWN);
						RPA.sleep(1000);
						RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
						RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
						RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
					}
					boolean proceedFurther = executeInvoiceWorkbench(driver, pojo);
					String supplierFullName = pojo.getSupplier_full_name();
					koozieSupplierName = vendorNamesRepository.getByEmailDomainName(Constants.KOOZIE_GROUP_LIMITED,
							log);
					if (proceedFurther) {
						
						// state check 
						// tax/freight check factory and inventory
						// factory direct check for more than one line item
						
						
						int quantityMapSize = pojo.getQuantity().size();
						if (supplierFullName.equalsIgnoreCase(koozieSupplierName)) {
							uploadInvoiceReportForKoozieSupplier(driver, inputRepository, pojo);
						} else {
							uploadInvoiceReport(driver, inputRepository, pojo, quantityMapSize);
						}
					}
				} else {
					log.warn("No more invoices to run");
					break;
				}

			} catch (Exception e) {
				updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_TRANSACTION_FAILED);
				ErrorHandler errorHandler = new ErrorHandler(log, s3Service, driver);
				String s3Url = errorHandler.getScreenShot();
				inputRepository.updateErrorScreenshotByTransactionUuid(s3Url,log,inputTransactionUuid);

			}
		}
	}

	private void uploadInvoiceReport(Driver driver, InputRepository inputRepository, GetSubmissionPojo pojo,
			int quantityMapSize) throws Exception {
		String findReceiptsXpath = xpathConfigRepository.getByKey(Constants.FIND_RECEIPTS_XPATH, log);
		boolean findReceiptOpened = waitForNewScreen(findReceiptsXpath);
		log.info("findReceiptOpened :" + findReceiptOpened);

		if (findReceiptOpened) {
			boolean matchToReceptPageVisible = executeFindReceiptForMatching(driver, pojo.getPo_number(),
					pojo.getSupplier_name());
			if (matchToReceptPageVisible)
				executeMatchToReceipt(driver, pojo, quantityMapSize);
			else {
				RPA.sleep(5000);		
				executeInvoiceHold(driver);
				uploadInvoice(driver, pojo.getMinio_url());
				updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);
			}
		} else {
			executeInvoiceHold(driver);
			uploadInvoice(driver, pojo.getMinio_url());
		}
	}

	private void uploadInvoiceReportForKoozieSupplier(Driver driver, InputRepository inputRepository,
			GetSubmissionPojo pojo) throws Exception {
		boolean isAllItemsValidated = executeKoozieInvoice(pojo, false);
		log.info("isAllItemsValidated_1 :" + isAllItemsValidated);
		if (isAllItemsValidated) {
			isAllItemsValidated = executeKoozieInvoice(pojo, true);
			log.info("isAllItemsValidated_2 :" + isAllItemsValidated);
			if (isAllItemsValidated) {
				uploadInvoice(driver, pojo.getMinio_url());
				updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_SUCCESSFULLY_SUBMITTED);
			} else {
				executeInvoiceHold(driver);
				uploadInvoice(driver, pojo.getMinio_url());
				updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);
			}
		} else {
			executeInvoiceHold(driver);
			uploadInvoice(driver, pojo.getMinio_url());
			updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);
		}
	}

	private boolean executeInvoiceWorkbench(Driver driver, GetSubmissionPojo pojo) throws Exception {
		log.info("Executing Invoice Workbench.");
		Boolean isCredit = Boolean.valueOf(pojo.getIs_credit_invoice());
		boolean proceed = false;
		try {
			RPA.sleep(1000);
			if (isCredit) {
				processCreditMemo(pojo.getSupplier_full_name());
			} else {
				processStandardType(pojo.getPo_number(), pojo.getSupplier_full_name());
			}
			RPA.sleep(1000);
			RPA.sendKeys(pojo.getInvoice_date());
			RPA.pressTab();
			RPA.sleep(1000);
			handleWindowPopUp(Constants.TEXT_CAUTION_XPATH);
			//handleTextWindow(Constants.TEXT_CAUTION_XPATH);

			RPA.sendKeys(pojo.getInvoice_number());// Reached Invoice Number column
			RPA.pressTab();
			RPA.sleep(2000);
			try {
				String reEnterXpath = xpathConfigRepository.getByKey(Constants.TEXT_ERROR_XPATH, log);
				log.info("reEnterXpath ::"+reEnterXpath +" isDisplayed:"+RPA.$(reEnterXpath).isDisplayed());
				if (RPA.$(reEnterXpath).isDisplayed()) {
					log.info("Invoice: {} found already exist.", pojo.getInvoice_number());
					RPA.pressEnter();
					RPA.sendKeys("r");
					RPA.sendKeys(KeyUtilities.kCTRL_ARROW_UP);
					RPA.sendKeys(KeyUtilities.kALT_O);
					updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_INVOICE_ALREADY_EXIST);
					
				}
			} catch (NoSuchElementException ex) {
				log.info("No error pop-up message for invoice field "+ex.toString());
				proceed = true;
			}
			if (proceed) {
				RPA.pressTab();
				RPA.sendKeys(pojo.getTotal_amount());
				RPA.sleep(500);

				if (isCredit) {
					RPA.sendKeys(KeyUtilities.kCTRL_S);
					RPA.sleep(3000);
					executeInvoiceHold(driver);
					uploadInvoice(driver, pojo.getMinio_url());
					proceed = false;
					updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);
					
				} else {
					RPA.sendKeys(KeyUtilities.kALT_M);
					RPA.sleep(10000);
					try {
						proceed = isDataAvailableForInvoice(driver, pojo, proceed);
					} catch (NoSuchElementException ex) {
						proceed = true;
						log.info("No error pop-up message while matching data ");
					}
				}
			}
		} catch (Exception e) {
			throw new Exception(e);
		}
		return proceed;
	}

	private void handleTextWindow1(String xpath) throws SQLException {
		try {
			RPA.sleep(2000);
			String textXpath = xpathConfigRepository.getByKey(xpath, log);
			if (RPA.$(textXpath).isDisplayed()) {
				RPA.sendKeys(KeyUtilities.kALT_O);
				RPA.sleep(2000);
			}
		} catch (NoSuchElementException ex) {
			log.info("No error pop-up message for date field ");
		}
	}

	private boolean isDataAvailableForInvoice(Driver driver, GetSubmissionPojo pojo, boolean proceed)
			throws SQLException, Exception {
		String textqueryNoRecordsXpath = xpathConfigRepository
				.getByKey(Constants.TEXT_QUERY_NO_RECORDS_XPATH, log);
		if (RPA.$(textqueryNoRecordsXpath).isDisplayed()) {
			log.info("No data present after entering invoice details ");
			RPA.pressEnter();
			RPA.sendKeys(KeyUtilities.kCTRL_S);
			RPA.sleep(5000);
			executeInvoiceHold(driver);
			uploadInvoice(driver, pojo.getMinio_url());
			proceed = false;
			updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);
		}
		return proceed;
	}

	private void updateInvoiceReportStatus(InputRepository inputRepository, GetSubmissionPojo pojo, String reportStatus) {
		try {
			inputRepository.updateStatusByTransactionUuid(Constants.STATUS_SUBMISSION_COMPLETED, pojo.getUuid(), log);
			List<InvoiceReportModel> invoiceReportModelList = new ArrayList<InvoiceReportModel>();
			invoiceReportModelList.add(new InvoiceReportModel(pojo.getUuid(), batchName, pojo.getSupplier_full_name(),
					pojo.getInvoice_number(), pojo.getInvoice_date(), reportStatus, dateUtil.getYearAndWeek(), ""));
			invoiceReportRepository.updateInvoiceReport(invoiceReportModelList, log);
		} catch (SQLException | ParseException e) {
			throw new RuntimeException(e);
		}
	}

	private void processStandardType(String poNumber, String supplierFullName) throws Exception {
		log.info("In processStandardType ():Selecting Operating Unit. poNumber:" + poNumber);

		if (poNumber != null && !poNumber.isEmpty()) {
			RPA.sendKeys(KeyUtilities.kCTRL_L);
			RPA.sleep(2000);
			if (poNumber.matches("^([7])([0-9]{6})$")) {				
				RPA.sendKeys("S");
			} else {
				RPA.sendKeys("M");
			}
			RPA.sleep(5000);
			handleWindowPopUp(Constants.TEXT_CAUTION_XPATH);
			//handleTextWindow(Constants.TEXT_DECISION_XPATH);
			
		} else {
			RPA.pressTab();
			RPA.pressTab();
		}
		RPA.pressTab();
		RPA.pressTab();
		if (!poNumber.isEmpty()) {
			RPA.sendKeys(poNumber);
			RPA.pressTab();
			RPA.sleep(2000);
			isWindowFound(Constants.TEXT_NOTE_XPATH);
		} else {
			VendorNamesModel vendorDetails = vendorNamesRepository.getSupplierDetail(supplierFullName, log);
			RPA.pressTab();
			RPA.sendKeys(vendorDetails.getSupplierFullName());
			RPA.pressTab();
			RPA.sleep(5000);
			isWindowFound(Constants.TEXT_NOTE_XPATH);
			RPA.sendKeys(KeyUtilities.kESC);
			log.info("entering further details");
			RPA.sendKeys(vendorDetails.getSupplierNumber());
			log.info("after entering supplier no");
			RPA.sendKeys(KeyUtilities.kTAB);
			RPA.sendKeys(vendorDetails.getSupplierSite());
			log.info("after entering supplier site");
			
		}
		RPA.sleep(1000);
		RPA.pressTab();
	}

	private void processCreditMemo(String supplierFullName) throws Exception {
		log.info("Process Credit Memo steps");

		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();
		// Select Credit Memo in Type column
		RPA.sendKeys(KeyUtilities.kCTRL_L);
		RPA.sleep(500);
		RPA.sendKeys("C");
		RPA.sleep(500);
		RPA.pressTab();
		RPA.sleep(500);

		String textDefaultsPaymentXpath = xpathConfigRepository.getByKey(Constants.TEXT_NOTE_XPATH, log);
		RPA.sleep(1000);
		if (RPA.$(textDefaultsPaymentXpath).isDisplayed()) {
			RPA.pressEnter();
			RPA.sleep(1000);
		}

		RPA.pressTab();
		RPA.sendKeys(KeyUtilities.kCTRL_L);
		RPA.sendKeys(supplierFullName);
		RPA.sendKeys(KeyUtilities.kALT_F);
		RPA.sleep(3000);
		RPA.sendKeys(KeyUtilities.kALT_O);
		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();
		
	}

	private boolean executeFindReceiptForMatching(Driver driver, String poNumber, String supplierFullName)
			throws Exception {
		log.info("On Find Receipt For Matching Screen.");
		RPA.sleep(2000);
		RPA.sendKeys(KeyUtilities.kALT_I);

		String textMatchToReceiptsXpath = xpathConfigRepository.getByKey(Constants.TEXT_MATCH_TO_RECEIPTS_XPATH, log);
		boolean matchToReceiptOpened = waitForNewScreen(textMatchToReceiptsXpath);
		log.info("Invoice matchToReceiptOpened: {}", matchToReceiptOpened);

		return matchToReceiptOpened;

	}

	private void executeMatchToReceipt(Driver driver, GetSubmissionPojo pojo, int quantityMapSize) throws Exception {
		log.info("On Matched to Receipt screen.");
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
		Map<String, String> quantity = pojo.getQuantity();
		Map<String, String> unitPrice = pojo.getUnit_price();
		Map<String, String> extendedAmount = pojo.getExtended_amount();
		String supplierFullName = pojo.getSupplier_full_name();
		String invoiceWorkStream = pojo.getInvoice_workstream();
		String taxAmt = pojo.getTax_amount();
		String freightAmt = pojo.getFreight_amount();
		String invoiceTotalAmt = pojo.getTotal_amount();		
		ebsLineTotalAmt = "";
		ebsInvoiceAmt = "";
		ebsReceivedQty = "";
		ebsReceivedUnitPrice = "";
		invoiceExtendedAmt = "";
		boolean supplierHavingOtherCurrency = false;
		boolean isFactoryDirect = false;
		
		suppliersUnitPriceCurrencyDiscrepancyRegexp = regexRepository.getByName(Constants.SUPPLIERS_UNIT_PRICE_CURRENCY_DISCREPANCY, log);
		
		String textMatchToReceiptsXpath = xpathConfigRepository.getByKey(Constants.TEXT_MATCH_TO_RECEIPTS_XPATH, log);
		boolean matchToReceiptOpened = waitForNewScreen(textMatchToReceiptsXpath);
		log.info("Invoice matchToReceiptOpened: {}", matchToReceiptOpened);
		if (matchToReceiptOpened) {
			
			log.info("Invoice Workstream: {}", invoiceWorkStream);
			log.info("Supplier Full Name: {}", supplierFullName);
			log.info("Freight Amt: {}", freightAmt);
			log.info("Tax Amt: {}", taxAmt);

			try {
				for (int i = 1; i <= 20; i++) {
					log.info("Current row no: {}", i);

					String matchedUnitPriceField = "";
					String matchedQtyField = "";
					String matchQtyFieldIndex = "";
					String matchedQtyAndUnitPriceFieldIndex = "";

					
						if (!quantity.isEmpty()) {
							String[] qtyValueCordinatesValues = mouseClick(Constants.QTY_VALUE_COORDINATES);					
							ebsReceivedQty = getEBSReceivedQuantity(i,Integer.parseInt(qtyValueCordinatesValues[0].trim()),Integer.parseInt(qtyValueCordinatesValues[1].trim()));
							
							log.info("Quantity Captured ::"+ebsReceivedQty);
							if (invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_EXPENSE_WORKFLOW) || invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_INVENTORY)) {
								log.info("Workstream is either Expense or Inventory");
								if (supplierHavingOtherCurrency || supplierFullName.matches(suppliersUnitPriceCurrencyDiscrepancyRegexp)) {
									log.info("Supplier having currency issue.");
									supplierHavingOtherCurrency = true;
									matchQtyFieldIndex = matchQty(quantity, ebsReceivedQty, i);
									if (!matchQtyFieldIndex.isEmpty()) {
										log.info("Quantity matched");
										matchedQtyField = Constants.EXT_FIELD_LINE_QUANTITY + "." + matchQtyFieldIndex;
										matchedUnitPriceField = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT + "." + matchQtyFieldIndex;
										invoiceExtendedAmt = extendedAmount.get(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT + "." + matchQtyFieldIndex);
									}
								} else {
									matchedQtyAndUnitPriceFieldIndex = matchQtyUnitPrice(quantity, unitPrice,ebsReceivedQty, i);
									log.info("matchedQtyAndUnitPriceFieldIndex :::" + matchedQtyAndUnitPriceFieldIndex);
									if (!matchedQtyAndUnitPriceFieldIndex.isEmpty()) {
										matchedQtyField = Constants.EXT_FIELD_LINE_QUANTITY + "."+ matchedQtyAndUnitPriceFieldIndex;
										log.info("matchedQtyField :::" + matchedQtyField);
										
										/*matchedUnitPriceField = Constants.EXT_FIELD_LINE_UNIT_PRICE + "."+ matchedQtyAndUnitPriceFieldIndex;
										log.info("matchedUnitPriceField :::" + matchedUnitPriceField);*/
									}
								}
							} else if (invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_FACTORY_DIRECT)) {
								String matchTempQtyFieldIndex = matchQty(quantity, ebsReceivedQty, i);
								if (!matchTempQtyFieldIndex.isEmpty()) {
									matchedQtyField = Constants.EXT_FIELD_LINE_QUANTITY + "." + matchTempQtyFieldIndex;
									isFactoryDirect = true;
								}
							}
						} else {
							log.info("All line items from invoices matched.");
							break;
						}
					

					log.info("supplierHavingOtherCurrency:" + supplierHavingOtherCurrency);
					log.info("!matchedQtyAndUnitPriceFieldIndex.isEmpty():"
							+ !matchedQtyAndUnitPriceFieldIndex.isEmpty());
					log.info("isFactoryDirect:" + isFactoryDirect);

					if (supplierHavingOtherCurrency || !matchedQtyAndUnitPriceFieldIndex.isEmpty() || isFactoryDirect) {
						
						if (supplierHavingOtherCurrency) {
							log.info("Quantity matched and found currency issues Supplier");
							enterValues(ebsReceivedQty, "", invoiceExtendedAmt);
							quantity.remove(matchedQtyField);
							log.info("For currency Size of map after success validation Quantity map:" + quantity.size()+ " Unit price map: " + unitPrice.size());
							
						} else if (!matchedQtyAndUnitPriceFieldIndex.isEmpty()) {
							log.info("Quantity and Unit Price Matched.");
							enterValues(ebsReceivedQty, ebsReceivedUnitPrice, "");// checkbox, enter qty & unit price
							quantity.remove(matchedQtyField);
							unitPrice.remove(matchedUnitPriceField);
							log.info("Size of map after success validation Quantity map:" + quantity.size()+ " Unit price map: " + unitPrice.size());
							log.info("Pojo Quantity and unit map at validation part :" + pojo.getQuantity() + "::"+ pojo.getUnit_price());
							
						} else if (isFactoryDirect) {
							log.info("Factory Direct WS found, Quantity matched");
							enterValues("", "", invoiceTotalAmt);// checkbox, Update Invoice Total Amount under match
							quantity.remove(matchedQtyField);
							break;
						}
					}

					RPA.sendKeys(KeyUtilities.kDOWN); // Jumping on the next row in EBS.
					
					if(isWindowFound(Constants.TEXT_LAST_RECORDS_XPATH)) {
						break;
					}				
				}
			} catch (Exception e) {
				log.error("In executeMatchToReceipt :Exception matching line item details:"+ ExceptionUtils.getMessage(e));
				e.printStackTrace();
				RPA.sendKeys(KeyUtilities.kCTRL_F4);
				throw new Exception(ExceptionUtils.getMessage(e));
			}
		}
		matchLineAndInvoiceAmount(pojo, quantity, driver, quantityMapSize);
	}

	private boolean isWindowFound1(String xpath) throws SQLException {
		try {
			RPA.sleep(2000);
			String textLastRecordsXpath = xpathConfigRepository.getByKey(xpath,log);
			if (RPA.$(textLastRecordsXpath).isDisplayed()) {// check for last
				RPA.pressEnter();
				RPA.sleep(1000);	
				return true;
			}
		} catch (NoSuchElementException ex) {
			log.warn("no "+xpath+" window found");
		}
		return false;
	}

	private boolean isWindowFound(String xpath) throws SQLException {
		try {			
			int maxLoop = Integer.parseInt(configRepository.getByName(Constants.RETRY_ELEMENT, log));
			String windowXpath = xpathConfigRepository.getByKey(xpath,log);
			for(int count = 0;count<maxLoop;count ++) {// check for last
				RPA.sleep(2000);
				log.warn("count inside isWindowFound {}",count);
				if (RPA.$(windowXpath).isDisplayed()) {// check for last
					RPA.pressEnter();
					RPA.sleep(1000);	
					return true;
				}
			}
		} catch (NoSuchElementException ex) {
			log.warn("no "+xpath+" window found");
		}
		return false;
	}
	private String[] mouseClick(String xpathConstant) throws SQLException {
		String cCordinates = xpathConfigRepository.getByKey(xpathConstant,log);
		String[] cordinatesValues = cCordinates.split(":");
		RPA.mouse().click(Integer.parseInt(cordinatesValues[0].trim()),Integer.parseInt(cordinatesValues[1].trim()));
		return cordinatesValues;
	}

	private void matchLineAndInvoiceAmount(GetSubmissionPojo pojo, Map<String, String> quantity, Driver driver,
			int quantityMapSize) throws Exception {
		try {
			RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
			log.info("Matching Line Total & Invoice Total");
			String invoiceWorkStream = pojo.getInvoice_workstream();
			String taxAmt = pojo.getTax_amount();
			String freightAmt = pojo.getFreight_amount();

			double taxAmtValue = 0.0;
			double freightAmtValue = 0.0;
			BigDecimal calculateTotalAmount = BigDecimal.valueOf(0.0);

			boolean invoiceOnHold = false;
			boolean executeTaxAndfreight = false;
			boolean executeTax = false;
			boolean executeFreight = false;
			boolean saveWarning = false;

			if (!taxAmt.isEmpty()) {
				taxAmtValue = Double.parseDouble(taxAmt);
				log.info("Tax amount: {}", taxAmtValue);
			}
			if (!freightAmt.isEmpty()) {
				freightAmtValue = Double.parseDouble(freightAmt);
				log.info("Freight amount: {}", freightAmtValue);
			}

			log.info("Workstream is: {}", invoiceWorkStream);
			
			RPA.setClipboardText("");			
			String[] lineTotalAmountCordinatesValues = mouseTripleClick(Constants.LINE_TOTAL_AMOUNT_COORDINATES);
		
			RPA.sleep(500);
			ebsLineTotalAmt = copySelectedText();

			log.info("Match to receipts screen, Line Total Amount: {}", ebsLineTotalAmt);

			if (ebsLineTotalAmt.isEmpty()) {
				RPA.setClipboardText("");				
				RPA.mouse().tripleClick(Integer.parseInt(lineTotalAmountCordinatesValues[0].trim()),Integer.parseInt(lineTotalAmountCordinatesValues[1].trim()));
				RPA.sendKeys(KeyUtilities.kCTRL_C);
				ebsLineTotalAmt = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
				log.info("Match to receipts screen, Line Total Amount again value selected: {}", ebsLineTotalAmt);
			}

			RPA.setClipboardText("");			
			String[] invoiceAmountCordinates = mouseTripleClick(Constants.INVOICE_AMOUNT_COORDINATES);
			RPA.sleep(500);
			ebsInvoiceAmt = copySelectedText();
			log.info("Match to receipts screen, Invoice Amount: {}", ebsInvoiceAmt);

			if (ebsInvoiceAmt.isEmpty()) {
				RPA.setClipboardText("");
				
				RPA.mouse().tripleClick(Integer.parseInt(invoiceAmountCordinates[0].trim()),
						Integer.parseInt(invoiceAmountCordinates[1].trim()));				
				RPA.sendKeys(KeyUtilities.kCTRL_C);
				ebsInvoiceAmt = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
				log.info("Match to receipts screen, Invoice Amount: again value selected: {}", ebsInvoiceAmt);
			}

			log.info("Before decimal conversion :Line Total {}", Double.parseDouble(ebsLineTotalAmt)+ "Invoice Total: {}", Double.parseDouble(ebsInvoiceAmt));
			BigDecimal ebsLineTotalValue = BigDecimal.valueOf(Double.valueOf(ebsLineTotalAmt));
			BigDecimal ebsInvoiceAmount = BigDecimal.valueOf(Double.valueOf(ebsInvoiceAmt)).setScale(2,RoundingMode.HALF_UP);
			log.info("After decimal conversion :Line Total: {}", ebsLineTotalValue +" Invoice Total: {}", ebsInvoiceAmount);

			String chargeAccount = "";
			if (quantity.isEmpty()) {
				
				if (ebsLineTotalAmt.equalsIgnoreCase(ebsInvoiceAmt)) {
					log.info("Line amt & Invoice amt matched, checking workstream, tax, freight...");				
					if (invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_INVENTORY) || invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_FACTORY_DIRECT)) {					
						if (taxAmtValue > 0.0 || freightAmtValue > 0.0) {
							log.info("Tax or Freight or both have values, putting invoice on hold.");
							invoiceOnHold = true;
						}
					}
				} else {
					log.info("Line total and Invoice total not matched and checking tax or freight for Expense Workflow");
					
					if (invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_EXPENSE_WORKFLOW)) {
					
						if (taxAmtValue > 0.0 && freightAmtValue > 0.0) {
							calculateTotalAmount = ebsLineTotalValue.add(BigDecimal.valueOf(taxAmtValue)).add(BigDecimal.valueOf(freightAmtValue)).setScale(2, RoundingMode.HALF_UP);
							log.info("Calculate Total amount with Tax & Freight :" + calculateTotalAmount+ "  EBS Invoice Amount :" + ebsInvoiceAmount);
							
							if (calculateTotalAmount.compareTo(ebsInvoiceAmount) == 0) {
								log.info("Tax & Freight available, and calculated amt is matching with Invoice total.");
								executeTaxAndfreight = true;
							} else {
								log.info("Tax & Freight available, but calculated amt not matching with Invoice total.");
								invoiceOnHold = true;
							}
						} else if (taxAmtValue > 0.0) {
							
							calculateTotalAmount = ebsLineTotalValue.add(BigDecimal.valueOf(taxAmtValue)).setScale(2,RoundingMode.HALF_UP);
							log.info("Calculate Total amount with Tax :" + calculateTotalAmount+ "  EBS Invoice Amount :" + ebsInvoiceAmount);
							
							if (calculateTotalAmount.compareTo(ebsInvoiceAmount) == 0) {
								log.info("Tax available, and calculated amt is matching with Invoice total.");
								executeTax = true;
							} else {
								log.info("Tax available, but calculated amt not matching with Invoice total.");
								invoiceOnHold = true;
							}
						} else if (freightAmtValue > 0.0) {
							calculateTotalAmount = ebsLineTotalValue.add(BigDecimal.valueOf(freightAmtValue)).setScale(2, RoundingMode.HALF_UP);
							log.info("Calculate Total amount with Freight :" + calculateTotalAmount+ "  EBS Invoice Amount :" + ebsInvoiceAmount);
							
							if (calculateTotalAmount.compareTo(ebsInvoiceAmount) == 0) {
								log.info("Freight available, and calculated amt is matching with Invoice total.");
								executeFreight = true;
							} else {
								log.info("Freight available, but calculated amt not matching with Invoice total.");
								invoiceOnHold = true;
							}
						}
					} else {
						invoiceOnHold = true;
					}
				}
			} else {
				invoiceOnHold = true;
			}

			if (invoiceOnHold) {
				RPA.sendKeys(KeyUtilities.kF4);
				RPA.sleep(1000);
				try {
					String textWantToSaveXpath = xpathConfigRepository.getByKey(Constants.TEXT_WANT_TO_SAVE_XPATH, log);
					if (RPA.$(textWantToSaveXpath).isDisplayed()) // Click on No if pop-up															
						saveWarning = true;
				} catch (NoSuchElementException ex) {
					log.info("No pop-up for saving changes");
				}
				if (saveWarning) {
					RPA.sendKeys(KeyUtilities.kALT_N);
					RPA.sleep(2000);
				}
				executeInvoiceHold(driver);
				uploadInvoice(driver, pojo.getMinio_url());
				updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_ON_HOLD);

			} else {
				processTaxFreightAndUpload(pojo, driver, taxAmt, freightAmt, executeTaxAndfreight, executeTax,
						executeFreight, saveWarning, chargeAccount, quantityMapSize);
			}
		} catch (Exception e) {
			log.error("In matchLineAndInvoiceAmount :Exception while processing invoice:" + ExceptionUtils.getMessage(e));
			RPA.sendKeys(KeyUtilities.kCTRL_F4);
			throw new Exception(ExceptionUtils.getMessage(e));
		}
	}

	private void processTaxFreightAndUpload(GetSubmissionPojo pojo, Driver driver, String taxAmt, String freightAmt,
			boolean executeTaxAndfreight, boolean executeTax, boolean executeFreight, boolean saveWarning,
			String chargeAccount, int quantityMapSize) throws Exception {
		log.info("Quantity and unit map at processTaxFreightAndUpload :" + pojo.getQuantity() + "::"
				+ pojo.getUnit_price());
		String invoicWorkBenchXpath = xpathConfigRepository.getByKey(Constants.INVOICE_WORKBENCH_XPATH, log);
		
		RPA.sendKeys(KeyUtilities.kCTRL_S);
		boolean workbenchScreen = waitForNewScreen(invoicWorkBenchXpath);
		/*
		 * Can remove commented code after testing
		 * if (saveWarning) { RPA.sleep(2000); RPA.sendKeys(KeyUtilities.kCTRL_S); //
		 * Save the form by clicking on Y log.info("Wait for 50 secs completed");
		 * RPA.sleep(2000); isWindowFound(Constants.TEXT_FORMS_XPATH); boolean
		 * workbenchScreen = waitForNewScreen(invoicWorkBenchXpath);
		 * log.info("executeTaxAndfreight workbenchScreen: {}", workbenchScreen);
		 * RPA.sleep(3000); }
		 */
		if (executeTaxAndfreight) {
			executeTax(pojo.getState(), taxAmt);
			chargeAccount = getDistributionAccountDetails(driver);
			boolean isWindowVisible = waitForNewScreen(invoicWorkBenchXpath);
			log.info("Invoice Batches window visible for executing TaxAndfreight:" + isWindowVisible);
			addTaxChargeAccountLinesTab(pojo, pojo.getQuantity(), chargeAccount, quantityMapSize);
			freightLinesTab(driver, chargeAccount, freightAmt, pojo.getQuantity(), quantityMapSize);
		} else if (executeTax) {
			executeTax(pojo.getState(), taxAmt);			
			chargeAccount = getDistributionAccountDetails(driver);

			boolean isWindowVisible = waitForNewScreen(invoicWorkBenchXpath);
			log.info("Invoice Batches window visible for executing tax :" + isWindowVisible);
			addTaxChargeAccountLinesTab(pojo, pojo.getQuantity(), chargeAccount, quantityMapSize);
		} else if (executeFreight) {

			chargeAccount = getDistributionAccountDetails(driver);			
			boolean isWindowVisible = waitForNewScreen(invoicWorkBenchXpath);
			log.info("Invoice Batches window visible for executing freight:" + isWindowVisible);
			addTaxChargeAccountLinesTab(pojo, pojo.getQuantity(), chargeAccount, quantityMapSize);
		}
		uploadInvoice(driver, pojo.getMinio_url());
		updateInvoiceReportStatus(inputRepository, pojo, Constants.REPORT_STATUS_SUCCESSFULLY_SUBMITTED);

	}

	private void executeInvoiceHold(Driver driver) throws Exception {
		log.info("Putting Invoice On Hold starts");
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
		mouseTripleClick(Constants.HOLD_TAB_COORDINATES);				
		RPA.sleep(5000);
		isWindowFound(Constants.TEXT_QUERY_NO_RECORDS_XPATH);
		mouseTripleClick(Constants.REASON_LIST_COORDINATES);	
		RPA.sendKeys("mat");
		RPA.pressTab();
		RPA.sleep(5000);
		log.info("Putting Invoice On Hold ends");
	}
	
	private String[] mouseTripleClick(String key) throws SQLException {
		String cordinates = xpathConfigRepository.getByKey(key, log);
		String[] cordinatesValues = cordinates.split(":");
		RPA.mouse().tripleClick(Integer.parseInt(cordinatesValues[0].trim()),
				Integer.parseInt(cordinatesValues[1].trim()));
		return cordinatesValues;
	}

	private void uploadInvoice(Driver driver, String invoiceUrl) throws Exception {
		log.info("Uploading Invoice.");
		if (!isFirstTransaction) {
			log.info("First transaction, opening chrome");// For first transaction, Open Chrome and login to OneLogin to
			openChromeForInvoiceUpload(driver);
			isFirstTransaction = true;
		}
		RPA.sleep(3000);
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
		MinioStorage minioStorage = new MinioStorage(s3Service, log);
		String downloadedPath = minioStorage.getInvoice(driver, invoiceUrl);
		try {
			String originalFileName = inputRepository.getFileName(invoiceUrl, log);
			String tempFolder = "Temp\\";
			String[] arr = downloadedPath.split("Temp\\\\", 2);
			File oldFile = new File(downloadedPath);
			File newFile = new File(arr[0] + tempFolder + originalFileName);
			if (oldFile.renameTo(newFile)) {
				log.info("File Name changed");
			} else {
				log.info("Invoice rename failed");
			}

			downloadedPath = newFile.getPath();
			openEBSAttachmentScreen();
			uploadFileInWebApp(driver, downloadedPath);
			RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
			RPA.sleep(2000);
			handlePopUp(Constants.FILE_UPLOAD_XPATH);

			RPA.sendKeys(KeyUtilities.kF4);
			handlePopUp(Constants.CLOSE_FORM_XPATH);
			
			RPA.sendKeys(KeyUtilities.kCTRL_S);
			RPA.sleep(2000);
		} finally {
			minioStorage.deleteDownloadedInvoice(driver, downloadedPath);// delete file once uploaded
		}
		log.info("Invoice uploaded and transaction saved successfully.");
	}

	private void handlePopUp1(String xpath) throws SQLException {
		try {
			RPA.sleep(2000);
			String windowXpath = xpathConfigRepository.getByKey(xpath, log);
			if (RPA.$(windowXpath).isDisplayed()) {
				RPA.sendKeys(KeyUtilities.kALT_Y);
				RPA.sleep(3000);
			}
		} catch (NoSuchElementException ex) {
			log.info("No pop-up for "+xpath);
		}
	}

	private void handlePopUp(String xpath) throws SQLException {
		try {
			int maxLoop = Integer.parseInt(configRepository.getByName(Constants.RETRY_ELEMENT, log));
			String textLastRecordsXpath = xpathConfigRepository.getByKey(xpath, log);
			for (int count = 0; count < maxLoop; count++) {// check for last
				RPA.sleep(2000);
				if (RPA.$(textLastRecordsXpath).isDisplayed()) {// check for last
					RPA.sendKeys(KeyUtilities.kALT_Y);
					RPA.sleep(1000);
					break;
				}
			}
		} catch (NoSuchElementException ex) {
			log.warn("no " + xpath + " window found");
		}

	}
	
	private void uploadFileInWebApp(Driver driver, String downloadedPath) throws SQLException {
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.CHROME_WINDOW, log));// EBS Upload portal
		// opened

		String uploadPageXpath = xpathConfigRepository.getByKey(Constants.UPLOAD_PAGE_XPATH, log);
		RPA.switchToExistingWindow(uploadPageXpath);
		log.info("switched to GFM page-1");

		RPA.sendKeys(KeyUtilities.kCTRL_R);
		log.info("Page refreshed");

		RPA.sleep(2000);
		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();
		RPA.pressTab();

		RPA.pressSpace();
		RPA.sleep(2000);

		driver.switchDriver(DriverType.DESKTOP.toString());

		String desktopWindowXpath = xpathConfigRepository.getByKey(Constants.EBS_LAUNCHER_DOWNLOAD_WINDOW, log);
		switchTo().window(desktopWindowXpath);
		RPA.sendKeys(downloadedPath);
		RPA.sleep(1000);
		RPA.pressEnter();
		RPA.sleep(2000);

		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.CHROME_WINDOW, log));
		uploadPageXpath = xpathConfigRepository.getByKey(Constants.UPLOAD_PAGE_XPATH, log);

		RPA.switchToExistingWindow(uploadPageXpath);
		log.info("switched to GFM page-2");

		RPA.pressTab();
		RPA.pressEnter();
		RPA.sleep(20000);

		RPA.sendKeys(KeyUtilities.kCTRL_W);
		RPA.sleep(1000);
	}

	private void openEBSAttachmentScreen() throws SQLException {
		log.info("openEBSAttachmentScreen ");
		mouseClick(Constants.GENERAL_TAB_COORDINATES);		
		RPA.sleep(500);

		RPA.sendKeys(KeyUtilities.kALT_V);
		RPA.sleep(1000);
		RPA.sendKeys("a");
		RPA.sleep(1000);

		// Opened attachments screen
		RPA.pressTab();
		RPA.sendKeys(KeyUtilities.kCTRL_L);
		RPA.sendKeys("F");
		RPA.pressTab();
		RPA.pressTab();
		RPA.sendKeys(KeyUtilities.kCTRL_L);
		RPA.sendKeys("F");
		RPA.pressTab();
		RPA.sleep(5000);
	}

	private String getLineItemFieldIndex(String lineItemFieldName) {
		String[] fieldIndex = lineItemFieldName.split("[.]");
		log.info("getLineItemFieldIndex ::" + lineItemFieldName + " :" + fieldIndex[1]);
		return fieldIndex[1];
	}

	private boolean waitForNewScreen(String selector) throws NumberFormatException, SQLException {
		boolean screenOpened = false;
		long sleep = Long.parseLong(configRepository.getByName(Constants.SCREEN_APPEAR_WAIT, log));
		int retryLoop = Integer.parseInt(configRepository.getByName(Constants.RETRY_ELEMENT, log));
		for (int i = 1; i <= retryLoop; i++) {
			try {
				RPA.sleep(5000);
				if (RPA.$(selector).isDisplayed()) {
					screenOpened = true;
					break;
				}
			} catch (Exception ex) {
				RPA.sleep(sleep);
				continue;
			}
		}
		return screenOpened;
	}

	private String getEBSReceivedQuantity(int iterationNumber, int x, int y) throws HeadlessException, UnsupportedFlavorException, IOException {
		String receiptReceivedQty = "";
		// Get EBS Received quantity
		RPA.setClipboardText("");
		if (iterationNumber == 1) {
			RPA.mouse().tripleClick(x, y);
		}
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kCTRL_C);	
		receiptReceivedQty = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
		
		log.info("Receipt Received Quantity: {}", receiptReceivedQty);
		return receiptReceivedQty;
	}

	private String matchQtyUnitPrice(Map<String, String> quantity, Map<String, String> unitPrice,
			String receiptReceivedQty, int ebsRow) throws SQLException {
		String matchedQtyFieldIndex = "";
		ebsReceivedUnitPrice = "";
		boolean matchedQty = false;
		boolean matchedUnitPrice = false;
		
		for (Map.Entry<String, String> m : quantity.entrySet()) {
			log.info("Line Qunatity Key: {} : Line Quantity Value: {}", m.getKey(), m.getValue());

			if (m.getValue().equalsIgnoreCase(receiptReceivedQty)) {
				log.info("EBS line item row: {}, qty: {} matched with Invoice quantity {}", ebsRow, receiptReceivedQty,
						m.getValue());
				String matchedQtyField = m.getKey();
				matchedQtyFieldIndex = getLineItemFieldIndex(matchedQtyField);
				matchedQty = true;

				log.info("Quantity Matched.");
				
				mouseTripleClick(Constants.QTY_VALUE_COORDINATES); // **need to check is it required or not
				
				/*if (!unitPrice.isEmpty()) {
					log.info("Unit Price is not empty.");
					
					String unitPriceCords = xpathConfigRepository.getByKey(Constants.KOOZIE_UNIT_PRICE_COORDINATES,
							log);
					String[] unitValueCordinatesValues = unitPriceCords.split(":");

					ebsReceivedUnitPrice = clickAndGetValuesOnEBSScreen(
							Integer.parseInt(unitValueCordinatesValues[0].trim()),
							Integer.parseInt(unitValueCordinatesValues[1].trim()), "Unit Price on EBS:");
					log.info("Added New Cordinates");
					
					String normalizedEbsUnitPrice = String.valueOf(Double.valueOf(ebsReceivedUnitPrice));
					String unitPriceAtSameIndexAsMatchedQuantity = unitPrice
							.get(Constants.EXT_FIELD_LINE_UNIT_PRICE + "." + matchedQtyFieldIndex);

					log.info("Normalized Unit Price: {}", normalizedEbsUnitPrice);
					log.info("unitPriceAtSameIndexAsMatchedQuantiy: {}", unitPriceAtSameIndexAsMatchedQuantity);

					String unitPriceAtSameIndexAsMatchedQuantity1 = String.valueOf(Double
							.valueOf(unitPrice.get(Constants.EXT_FIELD_LINE_UNIT_PRICE + "." + matchedQtyFieldIndex)));
					log.info("unitPriceAtSameIndexAsMatchedQuantity1: {}", unitPriceAtSameIndexAsMatchedQuantity1);

					if (normalizedEbsUnitPrice.equalsIgnoreCase(unitPriceAtSameIndexAsMatchedQuantity1)) {
						log.info("Unit Price matched after Normalization: {}", normalizedEbsUnitPrice);
						//String matchedUnitPriceField = Constants.EXT_FIELD_LINE_UNIT_PRICE + "." + matchedQtyFieldIndex;
						matchedUnitPrice = true;
					}					
					mouseTripleClick(Constants.QTY_VALUE_COORDINATES);					
				}*/
			}
			/*if (matchedUnitPrice) {
				break;
			}*/
			if (matchedQty) {
				break;
			}
		}
		if (matchedQty /* && matchedUnitPrice */) {
			return matchedQtyFieldIndex;
		} else {
			return "";
		}
	}

	private String matchQty(Map<String, String> quantity, String receiptReceivedQty, int ebsRow) {
		String matchedQtyFieldIndex = "";
		boolean matchedQty = false;
		boolean matchedUnitPrice = false;
		for (Map.Entry<String, String> m : quantity.entrySet()) {
			log.info("Line Qunatity Key: {} : Line Quantity Value: {}", m.getKey(), m.getValue());
			if (m.getValue().equalsIgnoreCase(receiptReceivedQty)) {
				log.info("EBS line item row: {}, qty: {} matched with Invoice quantity {}", ebsRow, receiptReceivedQty,
						m.getValue());
				String matchedQtyField = m.getKey();
				matchedQtyFieldIndex = getLineItemFieldIndex(matchedQtyField);
				matchedQty = true;
			}
			/*if (matchedUnitPrice) { 
				break;
			}*/
			if (matchedQty) { 
				break;
			}
		}
		if (matchedQty) {
			return matchedQtyFieldIndex;
		} else {
			return "";
		}
	}

	private String clickAndGetValuesOnEBSScreen(int x, int y, String logMsg) {
		String fetchedValue = "";
		RPA.setClipboardText("");
		RPA.mouse().tripleClick(x, y);
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kCTRL_C);
		try {
			fetchedValue = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
		} catch (UnsupportedFlavorException e) {
			throw new RuntimeException(e);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
		log.info("{}: {}", logMsg, fetchedValue);
		return fetchedValue;
	}

	private void enterValues(String qtyValue, String unitPriceValue, String matchAmtValue) throws SQLException,Exception  {
		RPA.pressTab();
		RPA.pressSpace();
		RPA.sleep(1000);

		handleWindowPopUp(Constants.TEXT_NOTE_XPATH);
		handleWindowPopUp(Constants.TEXT_ERROR_XPATH);
		RPA.pressTab();	
		checkValueAndSendkeys(qtyValue);
		handleWindowPopUp(Constants.TEXT_OVERBILL_XPATH);		
		//checkValueAndSendkeys(unitPriceValue);	
		RPA.pressTab();	
		checkValueAndSendkeys(matchAmtValue);
		
		// Come back to row check box
		RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
		RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
		RPA.sleep(500);
		RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
		RPA.sleep(500);
		RPA.sendKeys(KeyUtilities.kSHIFT_TAB);
		handleWindowPopUp(Constants.TEXT_OVERBILL_XPATH);
		
		RPA.sleep(500);
		mouseTripleClick(Constants.QTY_VALUE_COORDINATES);
		
	}
	private void checkValueAndSendkeys(String value) {	
		if (!value.isEmpty())
			RPA.sendKeys(value);
		RPA.sleep(500);
		RPA.pressTab();
	}
	private void handleWindowPopUp(String xpath) throws SQLException {
		try {
			int maxLoop = Integer.parseInt(configRepository.getByName(Constants.RETRY_ELEMENT, log));
			String textLastRecordsXpath = xpathConfigRepository.getByKey(xpath, log);
			for (int count = 0; count < maxLoop; count++) {// check for last
				log.info("Count {} ",count);
				RPA.sleep(2000);
				if (RPA.$(textLastRecordsXpath).isDisplayed()) {// check for last
					RPA.sendKeys(KeyUtilities.kALT_O);
					RPA.sleep(1000);
					break;
				}
			}
		} catch (NoSuchElementException ex) {
			log.warn("no " + xpath + " window found");
		}

	}
	private void handleWindowPopUp1(String xpathKey) throws SQLException {
		RPA.sleep(2000);
		String textPurchaseOrderXpath = xpathConfigRepository.getByKey(xpathKey, log);
		try {
			if (RPA.$(textPurchaseOrderXpath).isDisplayed()) {
				RPA.sendKeys(KeyUtilities.kALT_O);
				RPA.sleep(1000);
			}
		} catch (Exception e) {
			log.warn("No window "+xpathKey+" found");
		}
	}

	private void executeTax(String state, String taxAmount) throws SQLException {
		log.info("In executeTax() state :" + state + " :: taxAmount" + taxAmount);
		String taxregimeCode = configRepository.getByName(Constants.TAX_REGIME_CODE, log);
		log.info("In executeTax() taxregimeCode" + taxregimeCode);

		String taxCode = taxSummaryRepository.getTaxCodeByState(state, log);
		log.info("In executeTax() taxCode" + taxCode);
        mouseClick(Constants.GENERAL_TAB_COORDINATES);
		// RPA.mouse().click(120, 325);
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kALT_X);
		RPA.sleep(5000);
		RPA.sendKeys(taxregimeCode);
		RPA.pressTab();
		RPA.sleep(500);
		// on Tax column
		RPA.sendKeys(taxCode);
		RPA.pressTab();
		RPA.sleep(500);

		// On Jurisdiction column
		RPA.sendKeys(taxCode);
		RPA.pressTab();
		RPA.sleep(500);

		// On Tax Status column
		RPA.sendKeys(taxCode);
		RPA.pressTab();
		RPA.sleep(500);

		// On Rate Name column
		RPA.sendKeys(taxCode);
		RPA.pressTab();
		RPA.sleep(500);

		// Tax Amount column
		RPA.pressTab();
		RPA.sendKeys(taxAmount);
		RPA.sleep(500);

		RPA.sendKeys(KeyUtilities.kALT_O);

		// RPA.sleep(180000);
		long sleep = Long.parseLong(configRepository.getByName(Constants.TAX_SLEEP_WAIT, log));
		RPA.sleep(sleep);
		
		boolean isWindowVisible = waitForNewScreen(xpathConfigRepository.getByKey(Constants.INVOICE_WORKBENCH_XPATH, log));
		log.info("After entering Tax code and details,Invoice Batches window visible:" + isWindowVisible);
	}

	private void freightLinesTab(Driver driver, String chargedAccount, String freightAmount, Map<String, String> qtyMap,
			int quantityMapSize) throws NumberFormatException, SQLException {

		String invoiceWorkbenchXpath = xpathConfigRepository.getByKey(Constants.INVOICE_WORKBENCH_XPATH, log);

		boolean isWindowVisible = waitForNewScreen(invoiceWorkbenchXpath);
		log.info("In freightLinesTab(),Invoice Batches window visible:" + isWindowVisible);

		RPA.sleep(1000);		
		mouseClick(Constants.GENERAL_TAB_COORDINATES);
		RPA.sleep(500);	
		mouseClick(Constants.LINES_TAB_COORDINATES);		
		RPA.sleep(1000);
		for (int i = 0; i < quantityMapSize; i++) {
			RPA.sendKeys(KeyUtilities.kDOWN);// Press down till tax row
			RPA.sleep(500);
		}
		RPA.sendKeys(KeyUtilities.kDOWN);// new line is inserted below tax row for Freight
		RPA.sleep(1000);
		RPA.pressTab();
		RPA.sendKeys("Freight");
		RPA.sleep(1000);
		RPA.pressTab();
		RPA.sendKeys(freightAmount);
		for (int i = 0; i < 8; i++) {
			RPA.sleep(500);
			RPA.pressTab();
		}
		RPA.sendKeys(chargedAccount);
	}

	private String getDistributionAccountDetails(Driver driver)
			throws HeadlessException, UnsupportedFlavorException, IOException, NumberFormatException, SQLException {
		log.info("Get the charge account from Line item field");
		mouseClick(Constants.GENERAL_TAB_COORDINATES);		
		RPA.sleep(500);
		mouseClick(Constants.LINES_TAB_COORDINATES);
		
        RPA.sendKeys(KeyUtilities.kUP); // highlight the item
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kALT_D);
		RPA.sleep(4000);
		RPA.sendKeys(KeyUtilities.kALT_P);
		long sleep = Long.parseLong(configRepository.getByName(Constants.DISTRIBUTION_ACCOUNT, log));
		RPA.sleep(sleep);

		RPA.sendKeys(KeyUtilities.kALT_D);
		RPA.sleep(4000);

		for (int i = 0; i < 9; i++) {
			RPA.pressTab();
		}
		RPA.setClipboardText("");
		RPA.sendKeys(KeyUtilities.kCTRL_C);
		String chargedAccount = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
		log.info("Charged Account from Item :" + chargedAccount);
		// RPA.sleep(5000);
		for (int i = 0; i < 3; i++) {
			RPA.sleep(500);
			RPA.sendKeys(KeyUtilities.kCTRL_F4); // close form and land on the main screen of workbench
		}
		// RPA.sleep(2000);
		return chargedAccount;
	}

	private void addTaxChargeAccountLinesTab(GetSubmissionPojo pojo, Map<String, String> qtyMap, String chargedAccount,
			int quantityMapSize) throws NumberFormatException, SQLException {
		log.info("Tax addition proces");
		mouseClick(Constants.GENERAL_TAB_COORDINATES);		
		RPA.sleep(500);
		mouseClick(Constants.LINES_TAB_COORDINATES);
		RPA.sleep(1000);
		log.info("quantityMapSize:" + quantityMapSize);
		log.info("addTaxChargeAccountLinesTab qty map size:" + qtyMap);
		for (int i = 0; i < quantityMapSize - 1; i++) {
			RPA.sendKeys(KeyUtilities.kDOWN);// iterate over existing line items
			RPA.sleep(1000);
		}

		RPA.sendKeys(KeyUtilities.kDOWN);// highlight tax record
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kALT_D);
		RPA.sleep(4000);
		for (int i = 0; i < 4; i++) {
			RPA.pressTab();
			RPA.sleep(500);
		}
		RPA.sendKeys(chargedAccount);
		RPA.sleep(1000);
		RPA.sendKeys(KeyUtilities.kCTRL_S); // Save the form
		
		long sleep = Long.parseLong(configRepository.getByName(Constants.FIND_ALL_RECORDS_WAIT, log));
		RPA.sleep(sleep);
		RPA.sendKeys(KeyUtilities.kCTRL_F4);	
		RPA.sleep(1000);
		
	}

	private void openChromeForInvoiceUpload(Driver driver) throws Exception {
		driver.switchDriver(DriverType.DESKTOP.toString());
		String chromeBrowser = "chrome";
		String isProd = "";
		String isUat = "";
		String prodOneLoginUrl = "";
		String nonProdOneLoginUrl = "";
		String userName = "";
		String userPassword = "";
		String currentPageTitle = "";

		try {
			isProd = configRepository.getByName(Constants.IS_PROD, log);
			isUat = configRepository.getByName(Constants.IS_UAT, log);
			prodOneLoginUrl = configRepository.getByName(Constants.INVOICE_PROD_ONE_LOGIN_URL, log);
			nonProdOneLoginUrl = configRepository.getByName(Constants.INVOICE_NON_PROD_ONE_LOGIN_URL, log);
			SecureEntryDTO credentials = secretsVault
					.getEntry(configRepository.getByName(Constants.ONE_LOGIN_CREDS, log));
			userName = credentials.getKey();
			userPassword = credentials.getValue();
													
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}

		RPA.switchToExistingWindow(new WindowDescriptor("Progman", "Program Manager", false, false).toString());
		sendKeys(KeyUtilities.kRUN);
		RPA.switchToExistingWindow(new WindowDescriptor("#32770", "Run", false, false).toString());
		sendKeys(chromeBrowser, KeyUtilities.kENTER);
		RPA.sleep(5000);

		RPA.switchToExistingWindow(Constants.TITLE_NEW_CHROME);
		try {
			RPA.switchToExistingWindow("Restore pages?");
			String textCloseXpath = xpathConfigRepository.getByKey(Constants.TEXT_CLOSE_XPATH, log);
			RPA.$(textCloseXpath);
			log.info("Restore page pop-up closed");
			RPA.sleep(1000);
		} catch (NoSuchWindowException ex) {
			log.info("No restore pop-up shown.");
		}
		RPA.switchToExistingWindow(Constants.TITLE_NEW_CHROME);
		sendKeys(KeyUtilities.kCTRL_SHIFT_DELETE);
		log.info("After kCTRL_SHIFT_DELETE");

		RPA.sleep(1000);

		sendKeys(KeyUtilities.kCTRL_F);
		sendKeys("Time range");
		RPA.sendKeys(KeyUtilities.kESC);
		sendKeys(KeyUtilities.kTAB);
		sendKeys(KeyUtilities.kENTER);
		RPA.sendKeys(KeyUtilities.kDOWN);
		RPA.sendKeys(KeyUtilities.kDOWN);
		RPA.sendKeys(KeyUtilities.kDOWN);
		RPA.sendKeys(KeyUtilities.kDOWN);

		sendKeys(KeyUtilities.kENTER);

		sendKeys(KeyUtilities.kCTRL_F);
		sendKeys("Cancel");
		RPA.sendKeys(KeyUtilities.kESC);
		sendKeys(KeyUtilities.kTAB);
		RPA.pressEnter();

		RPA.sleep(2000);

		RPA.sendKeys(KeyUtilities.kCTRL_T);
		RPA.sleep(1000);

		if (isProd.equalsIgnoreCase("true")) {
			sendKeys(prodOneLoginUrl);
			sendKeys(KeyUtilities.kENTER);
		} else {
			sendKeys(nonProdOneLoginUrl);
			sendKeys(KeyUtilities.kENTER);
		}

		RPA.sleep(7000);

		sendKeys(userName);
		RPA.pressEnter();
		RPA.sleep(500);
		sendKeys(userPassword);
		RPA.sleep(500);
		RPA.pressEnter();
		RPA.sleep(2000);

		RPA.sendKeys(KeyUtilities.kCTRL_R);
		log.info("Page refreshed");

		RPA.sleep(5000);

		RPA.pressTab();
		RPA.sleep(500);
		RPA.pressTab();
		RPA.sleep(500);
		RPA.pressTab();
		RPA.sleep(500);
		RPA.pressTab();
		RPA.sleep(500);
		RPA.pressEnter();
		RPA.sleep(2000);

		if (isProd.equalsIgnoreCase("true")) {

			RPA.sendKeys(KeyUtilities.kCTRL_F);
			log.info("Find for EBS PROD");
			RPA.sendKeys(Constants.EBS_PROD);
			RPA.sendKeys(KeyUtilities.kESC);
			RPA.pressEnter();
			RPA.sleep(3000);
			log.info("Find for EBS PROD done");

		} else {
			if (isUat.equalsIgnoreCase("true")) {
				RPA.sendKeys(KeyUtilities.kCTRL_F);
				log.info("Find for EBS Training");
				RPA.sendKeys(Constants.EBS_TRAINING);
				RPA.sendKeys(KeyUtilities.kESC);
				RPA.pressEnter();
				RPA.sleep(3000);
				log.info("Find for EBS Training done");

			} else {
				RPA.sleep(1000);
				RPA.sendKeys(KeyUtilities.kCTRL_F);
				log.info("FInd for EBS dev1");
				RPA.sendKeys(Constants.EBS_DEV1);
				RPA.sendKeys(KeyUtilities.kESC);
				RPA.pressEnter();
				RPA.sleep(3000);
				log.info("FInd for EBS dev1 done");
			}
			currentPageTitle = driver.getTitle();
			log.info("Title Name: {}", currentPageTitle);

			if (currentPageTitle.equalsIgnoreCase("Form is not secure - Google Chrome")) {
				RPA.sendKeys(KeyUtilities.kCTRL_F);
				RPA.sendKeys("Send anyway");
				RPA.sendKeys(KeyUtilities.kESC);
				RPA.pressEnter();
			}
			if (currentPageTitle.equalsIgnoreCase("Site is not secure - Google Chrome")) {
				RPA.sendKeys(KeyUtilities.kCTRL_F);
				RPA.sendKeys("Continue to site");
				RPA.sendKeys(KeyUtilities.kESC);
				RPA.pressEnter();
			}
		}
		RPA.sleep(3000);
	}

	public void handlePageLoading(String selector, Driver driver, int loopTime, int maxLoop) {
		RPA.sleep(2000);
		for (int i = 1; i <= maxLoop; i++) {
			try {
				if (RPA.$(selector).isDisplayed()) {
					break;
				}
			} catch (Exception ex) {
				RPA.sleep(loopTime);
				continue;
			}
		}
	}

	private boolean executeKoozieInvoice(GetSubmissionPojo pojo, boolean validationAlreadyPerformed) throws Exception {
		RPA.switchToExistingWindow(xpathConfigRepository.getByKey(Constants.ORACLE_APPLICATION_TITLE, log));
		Map<String, String> linePo = pojo.getLine_po();
		Map<String, String> lineNumber = pojo.getLine_number();
		Map<String, String> quantity = pojo.getQuantity();
		Map<String, String> extendedPrice = pojo.getExtended_amount();
		String invoiceWorkStream = pojo.getInvoice_workstream();
		
		ebsInvoiceAmt = "";
		ebsReceivedQty = "";
		ebsReceivedUnitPrice = "";
		invoiceExtendedAmt = "";		
		boolean allLineItemsMatched = true;

		Map<String, ArrayList<String>> groupedMap = new HashMap<>(linePo.entrySet().stream()
				.collect(Collectors.groupingBy(Map.Entry::getValue)).values().stream()
				.collect(Collectors.toMap(item -> item.get(0).getValue(),
						item -> new ArrayList<>(item.stream().map(Map.Entry::getKey).collect(Collectors.toList())))));

		log.info(groupedMap.toString());
		double totalLineAmtForValidation = 0.0;
		
		String textLastRecordsXpath = xpathConfigRepository.getByKey(Constants.TEXT_LAST_RECORDS_XPATH, log);	
		String findReceiptsXpath = xpathConfigRepository.getByKey(Constants.FIND_RECEIPTS_XPATH, log);

		for (String key : groupedMap.keySet()) {
			RPA.pressTab();
			String linePoKey = key;
			ArrayList<String> linePoFieldValue = groupedMap.get(key);

			log.info("Line PO: {}", linePoKey);
			log.info("Line PO linePoFieldValue: {}", linePoFieldValue);
			log.info("Line PO totalLineAmtForValidation: {}", totalLineAmtForValidation);

			RPA.sendKeys(KeyUtilities.kALT_M);
			RPA.sleep(10000);
			boolean findReceiptOpened = waitForNewScreen(findReceiptsXpath);
			log.info("findReceiptOpened :" + findReceiptOpened);
            mouseTripleClick(Constants.PURCHASE_ORDER_COORDINATES);

			RPA.sleep(2000);
			RPA.sendKeys(linePoKey);
			log.info("Line PO after entering: {}", linePoKey);
			RPA.sleep(2000);
			RPA.sendKeys(KeyUtilities.kALT_I);
			RPA.sleep(10000);
			String textMatchToReceiptsXpath = xpathConfigRepository.getByKey(Constants.TEXT_MATCH_TO_RECEIPTS_XPATH,
					log);
			boolean matchToReceiptOpened = waitForNewScreen(textMatchToReceiptsXpath);// yet to change
			log.info("Invoice matchToReceiptOpened for koozie: {}", matchToReceiptOpened);

			if (matchToReceiptOpened) {
				String tempLineValue = "";
				for (int i = 1; i <= 20; i++) {
					
					boolean quantitymatched = false;

					log.info("EBS Row Number: {}", i);
					log.info("linePoFieldValue: {} and size: {}", linePoFieldValue, linePoFieldValue.size());
					String copiedEBSLineNumber = "";
					String copiedEBSQuantity = "";
					if (linePoFieldValue.isEmpty()) {						
						break;
					}
					if (i == 1) {
						copiedEBSLineNumber = executeForFirstRecord(i);
					} else {
						// Copy Line Number
						RPA.setClipboardText("");
						RPA.sleep(2000);
						RPA.sendKeys(KeyUtilities.kCTRL_C);
						copiedEBSLineNumber = (String) Toolkit.getDefaultToolkit().getSystemClipboard()
									.getData(stringFlavor);						
					}
					log.info("For koozie copiedEBSLineNumber:" + copiedEBSLineNumber + "  tempLineValue::"
							+ tempLineValue);
					tempLineValue = copiedEBSLineNumber;
					log.info("For koozie tempLineValue:" + tempLineValue);
					String tempLinePoField = "";
					
					for (int j = 0; j < linePoFieldValue.size(); j++) {
						tempLinePoField = linePoFieldValue.get(j);
						log.info("Line number from invoice in loop:" + tempLinePoField);
						
						String linePoFieldIndex = getLineItemFieldIndex(tempLinePoField);
						String lineNumberField = Constants.EXT_FIELD_LINE_NO + "." + linePoFieldIndex;
						log.info("lineNumberField in loop:" + lineNumberField + " lineNumber from invoice pdf :"
								+ lineNumber);
						String invoiceLineNumber = lineNumber.get(lineNumberField);
						log.info("For koozie invoiceLineNumber:" + invoiceLineNumber + "  copiedEBSLineNumber::"
								+ copiedEBSLineNumber);

						if (invoiceLineNumber.equalsIgnoreCase(copiedEBSLineNumber)) {
							
							String quantityField = Constants.EXT_FIELD_LINE_QUANTITY + "." + linePoFieldIndex;
							String invoiceQuantity = quantity.get(quantityField);

							String qtyCoords = xpathConfigRepository.getByKey(Constants.QTY_VALUE_COORDINATES, log);
							String[] qtnCordinatesValues = qtyCoords.split(":");

							copiedEBSQuantity = clickAndGetValuesOnEBSScreen(
									Integer.parseInt(qtnCordinatesValues[0].trim()),
									Integer.parseInt(qtnCordinatesValues[1].trim()), "Quantity on EBS: ");

							log.info("For koozie invoiceQuantity:" + invoiceQuantity + "  copiedEBSQuantity::"
									+ copiedEBSQuantity);

							if (invoiceQuantity.equalsIgnoreCase(copiedEBSQuantity)) {
								quantitymatched = true;
								String extendedPriceField = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT + "." + linePoFieldIndex;
								String invoiceExtendedPrice = extendedPrice.get(extendedPriceField);
								invoiceExtendedPrice = String.valueOf(Double.valueOf(invoiceExtendedPrice));
								
								totalLineAmtForValidation = totalLineAmtForValidation
										+ Double.valueOf(invoiceExtendedPrice);
								log.info("totalLineAmtForValidation: {}", totalLineAmtForValidation);

								if (validationAlreadyPerformed) {
									if(!invoiceWorkStream.equalsIgnoreCase(Constants.WORKSTREAM_FACTORY_DIRECT)){
										enterValues(copiedEBSQuantity, "", invoiceExtendedPrice);
										linePoFieldValue.remove(tempLinePoField);
										log.info("linePoFieldValue after removing element", linePoFieldValue.size());
									} else {
										enterValues(copiedEBSQuantity, "", pojo.getTotal_amount());
										linePoFieldValue.remove(tempLinePoField);
										log.info("linePoFieldValue after removing element", linePoFieldValue.size());
									}
								} else {
									log.info("in else validationAlreadyPerformed:" + validationAlreadyPerformed
											+ "  allLineItemsMatched:" + allLineItemsMatched);
									linePoFieldValue.remove(tempLinePoField);
									break;
								}
							} else {
								log.info("LineNumber matched but Quantity not matched");
								allLineItemsMatched = false;
								break;
							}
						}
					}

					if (!allLineItemsMatched) {
						log.info("Inside EBS for loop, all line items not matched");
						log.info("For PO: {} All line items validated", linePoKey);
						RPA.sendKeys(KeyUtilities.kF4); // Match to receipts window closed
						RPA.sleep(2000);
						isWindowFound(Constants.TEXT_NO_CHANGES_TO_SAVE_XPATH);
						break;
					} else if (!validationAlreadyPerformed) {
						if (linePoFieldValue.isEmpty()) {
							log.info("For PO: {} All line items ", linePoKey);
							RPA.sendKeys(KeyUtilities.kF4); // Match to receipts window closed
							RPA.sleep(2000);
							isWindowFound(Constants.TEXT_NO_CHANGES_TO_SAVE_XPATH);
							break;
							
						} else if (!linePoFieldValue.isEmpty()) {
							log.info("Bot to press Down key");
							RPA.sendKeys(KeyUtilities.kDOWN);
							RPA.sleep(2000);
							if(isWindowFound(Constants.TEXT_LAST_RECORDS_XPATH)) {
								break;
							}
							RPA.setClipboardText("");
							RPA.sleep(2000);
							RPA.sendKeys(KeyUtilities.kCTRL_C);
							copiedEBSLineNumber = (String) Toolkit.getDefaultToolkit().getSystemClipboard()
										.getData(stringFlavor);
							
							if (copiedEBSLineNumber.equalsIgnoreCase(tempLineValue)) {
								log.info("Last row on match to receipt screen, as found repeated Line Number.");
								log.info("copiedEBSLineNumber is: " + copiedEBSLineNumber + " and tempLineValue is :: "
										+ tempLineValue);
								log.info("break the loop");						
								RPA.sendKeys(KeyUtilities.kF4); // Match to receipts window closed
								RPA.sleep(2000);
								isWindowFound(Constants.TEXT_NO_CHANGES_TO_SAVE_XPATH);
								allLineItemsMatched = false;
								break;
							}
						}
					} else if (validationAlreadyPerformed) {
						if (linePoFieldValue.isEmpty()) {
							log.info("For PO: {} All line items matched and values entered", linePoKey);
							//RPA.sendKeys(KeyUtilities.kCTRL_S);
														
							RPA.sendKeys(KeyUtilities.kF4);
							RPA.sleep(3000);
							isWindowFound(Constants.TEXT_WANT_TO_SAVE_XPATH);
							isWindowFound(Constants.TEXT_FORMS_XPATH);	
							
							String invoicWorkBenchXpath = xpathConfigRepository.getByKey(Constants.INVOICE_WORKBENCH_XPATH,
									log);
							waitForNewScreen(invoicWorkBenchXpath);
							break;
						} else if (!linePoFieldValue.isEmpty() && quantitymatched) {
							log.info(
									"!linePoFieldValue.isEmpty():  && validationAlreadyPerformed: {} && quantitymatched: {}",
									!linePoFieldValue.isEmpty(), validationAlreadyPerformed, quantitymatched);
							String poColumnCordinates = xpathConfigRepository.getByKey(Constants.PO_COLUMN_COORDINATES,
									log);
							String[] poColumnCordinatesValues = poColumnCordinates.split(":");

							for (int k = 0; k <= 19; k++) {							
								RPA.mouse().click(Integer.parseInt(poColumnCordinatesValues[0].trim()),
										Integer.parseInt(poColumnCordinatesValues[1].trim()));							
								RPA.sleep(2000);
							}
							executeForLastRow(i);
							if(isWindowFound(Constants.TEXT_LAST_RECORDS_XPATH)) {
								break;
							}					

							RPA.setClipboardText("");
							RPA.sleep(2000);
							RPA.sendKeys(KeyUtilities.kCTRL_C);
							
							copiedEBSLineNumber = (String) Toolkit.getDefaultToolkit().getSystemClipboard()
										.getData(stringFlavor);
							

							if (copiedEBSLineNumber.equalsIgnoreCase(tempLineValue)) {
								log.info("Last row on match to receipt screen, as found repeated Line Number.");
								log.info("copiedEBSLineNumber is: " + copiedEBSLineNumber + " and tempLineValue is :: "
										+ tempLineValue);
								log.info("break the loop");							
								RPA.sendKeys(KeyUtilities.kF4); // Match to receipts window closed
								RPA.sleep(2000);
								isWindowFound(Constants.TEXT_NO_CHANGES_TO_SAVE_XPATH);
								allLineItemsMatched = false;
								break;
							}
						} else if (linePoFieldValue.isEmpty() && quantitymatched) {
							log.info("For PO: {} All line items matched and values entered", linePoKey);
							//RPA.sendKeys(KeyUtilities.kCTRL_S);
														
							RPA.sendKeys(KeyUtilities.kF4);
							RPA.sleep(2000);
							handleWantToSaveWindow();
							isWindowFound(Constants.TEXT_FORMS_XPATH);
							
							String invoicWorkBenchXpath = xpathConfigRepository.getByKey(Constants.INVOICE_WORKBENCH_XPATH,
									log);
							 waitForNewScreen(invoicWorkBenchXpath);
							break;
						} else if (!linePoFieldValue.isEmpty() && validationAlreadyPerformed) {
							log.info(
									"!linePoFieldValue.isEmpty():  && validationAlreadyPerformed: {} && quantitymatched: {}",
									!linePoFieldValue.isEmpty(), validationAlreadyPerformed, quantitymatched);
							executeForLastRow(i);					
							try {	
								RPA.sleep(2000);
								if (RPA.$(textLastRecordsXpath).isDisplayed()) {
									RPA.pressEnter();
									RPA.sleep(2000);
									allLineItemsMatched = false;
									break;
								}
							} catch (NoSuchElementException ex) {
								log.warn("last row not found");
							}

							RPA.setClipboardText("");
							RPA.sleep(2000);
							RPA.sendKeys(KeyUtilities.kCTRL_C);
							copiedEBSLineNumber = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
							
							if (copiedEBSLineNumber.equalsIgnoreCase(tempLineValue)) {
								log.info("Last row on match to receipt screen, as found repeated Line Number.");
								log.info("copiedEBSLineNumber is: " + copiedEBSLineNumber + " and tempLineValue is :: "
										+ tempLineValue);
								log.info("break the loop");						
								RPA.sendKeys(KeyUtilities.kF4); // Match to receipts window closed
								RPA.sleep(2000);							
								isWindowFound(Constants.TEXT_NO_CHANGES_TO_SAVE_XPATH);
								allLineItemsMatched = false;
								break;
							}
						}
					}
				}
			} else {
				RPA.sendKeys(KeyUtilities.kCTRL_F4);// close window
			}
		} 
		log.info("EOM Total line amt from EBS using PO_line:" + totalLineAmtForValidation + "  Invoice total amount:"
				+ pojo.getTotal_amount() + "  allLineItemsMatched:" + allLineItemsMatched);
		if (totalLineAmtForValidation != Double.parseDouble(pojo.getTotal_amount())) {
			allLineItemsMatched = false;
		}
		log.info("EOM  allLineItemsMatched" + allLineItemsMatched);
		return allLineItemsMatched;
	}
	private void handleWantToSaveWindow() throws SQLException {
		try {
			String textWantToSaveXpath = xpathConfigRepository.getByKey(Constants.TEXT_WANT_TO_SAVE_XPATH, log);
			if (RPA.$(textWantToSaveXpath).isDisplayed()) {
				RPA.sendKeys(KeyUtilities.kALT_Y); // Save the form by clcking on Y
				// RPA.sleep(50000);
				log.info("Wait for 50 secs");
				long sleep = Long.parseLong(configRepository.getByName(Constants.TAX_FREIGHT_AND_UPLOAD, log));
				log.info("Wait for 50 secs completed");
				RPA.sleep(sleep);
			}
		} catch (NoSuchElementException ex) {
			log.warn("No want to save window found");
		}
	}


	private void executeForLastRow(int i) throws SQLException, UnsupportedFlavorException, IOException {
		if (i <= 8) {
			String poColumnYCordinates = xpathConfigRepository
					.getByKey(Constants.PO_COLUMN_Y_COORDINATES, log);
			String[] poColumnYCordinatesValues = poColumnYCordinates.split(":");
			getEBSKoozieLineNumber(i, Integer.parseInt(poColumnYCordinatesValues[0].trim()),
					Integer.parseInt(poColumnYCordinatesValues[1].trim()));

			RPA.sendKeys(KeyUtilities.kDOWN);
			RPA.sleep(2000);
		} else {						
			mouseClick(Constants.PRESS_DOWN_COORDINATES);
			RPA.sendKeys(KeyUtilities.kDOWN);
			RPA.sleep(2000);
		}
	}

	private String getUnitPriceFromEBS(String invoiceUnitPrice) throws SQLException {
		String copiedEBSUnitPrice;
		String utCords = xpathConfigRepository.getByKey(Constants.KOOZIE_UNIT_PRICE_COORDINATES,
				log);
		String[] unitPriceCordinatesValues = utCords.split(":");

		copiedEBSUnitPrice = clickAndGetValuesOnEBSScreen(
				Integer.parseInt(unitPriceCordinatesValues[0].trim()),
				Integer.parseInt(unitPriceCordinatesValues[1].trim()), "Unit Price on EBS: ");
		log.info("For koozie invoiceUnitPrice:" + invoiceUnitPrice + "  copiedEBSUnitPrice::"
				+ copiedEBSUnitPrice);

		copiedEBSUnitPrice = String.valueOf(Double.valueOf(copiedEBSUnitPrice));

		log.info("For koozie invoiceUnitPrice:" + invoiceUnitPrice
				+ ":after conversion copiedEBSUnitPrice::" + copiedEBSUnitPrice);
		return copiedEBSUnitPrice;
	}

	private String executeForFirstRecord(int i) throws SQLException, UnsupportedFlavorException, IOException {
		String copiedEBSLineNumber;
		String poColumnCordinates = xpathConfigRepository.getByKey(Constants.PO_COLUMN_COORDINATES,
				log);
		String[] poColumnCordinatesValues = poColumnCordinates.split(":");

		log.info("Navigate to Line PO column");
		for (int j = 0; j <= 19; j++) {							
			RPA.mouse().click(Integer.parseInt(poColumnCordinatesValues[0].trim()),
					Integer.parseInt(poColumnCordinatesValues[1].trim()));						
		}

		String poColumnYCordinates = xpathConfigRepository.getByKey(Constants.PO_COLUMN_Y_COORDINATES,
				log);
		String[] poColumnYCordinatesValues = poColumnYCordinates.split(":");
		copiedEBSLineNumber = getEBSKoozieLineNumber(i,
				Integer.parseInt(poColumnYCordinatesValues[0].trim()),
				Integer.parseInt(poColumnYCordinatesValues[1].trim()));
		
		log.info("Navigate to Line PO column copiedEBSLineNumber:" + copiedEBSLineNumber);
		return copiedEBSLineNumber;
	}

	private String getEBSKoozieLineNumber(int rowNumber, int x, int y)
			throws HeadlessException, UnsupportedFlavorException, IOException {
		
		log.info("getEBSKoozieLineNumber Navigate to Line PO column rowNumber::" + rowNumber);
		String ebsLineNumber = "";
		// Get EBS Received quantity
		RPA.setClipboardText("");
		RPA.mouse().tripleClick(x, y + (rowNumber * 24));
		RPA.sleep(2000);
		RPA.sendKeys(KeyUtilities.kCTRL_C);

		ebsLineNumber = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(stringFlavor);
		log.info("getEBSKoozieLineNumber Navigate to Line PO column ebsLineNumber::" + ebsLineNumber);
		log.info("EBS koozie Line number: {}", ebsLineNumber);

		return ebsLineNumber;
	}
	
	public static void main(String[] args) {
        String invoiceAdd = "SCRIBE OPCO, INC. DBA KOOZIE GROUP 3001 TECH DR ST. PETERSBURG, FL, 33716, United States";
        String dsAdd = "3001 Tech Dr St Petersburg FL 33716";

        // Normalize both strings
        String normalizedInvoice = normalize(invoiceAdd);
        String normalizedDs = normalize(dsAdd);

        if (normalizedInvoice.contains(normalizedDs)) {
            System.out.println("Present");
        } else {
            System.out.println("Not Present");
        }
    }

    public static String normalize(String input) {
        return input.toLowerCase()
                    .replaceAll("[^a-z0-9 ]", "") // remove special characters
                    .replaceAll("\\s+", " ")      // normalize whitespace
                    .trim();
    }
	
}