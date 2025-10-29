package com.apinvoice.task.submission;

import java.util.Collections;
import java.util.Hashtable;
import java.util.Map;
import java.util.stream.Stream;

import javax.inject.Inject;

import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.SubmissionRepository;
import com.apinvoice.datastore.dsRepository.XpathRepository;
import com.apinvoice.datastore.repoModule.SubmissionRepoModule;
import com.apinvoice.datastore.repoModule.XpathRepoModule;
import com.apinvoice.processor.SubmissionProcessor;
import com.apinvoice.utils.ErrorHandler;
import com.apinvoice.utils.KeyUtilities;
import com.workfusion.automation.rpa.driver.DriverSettings;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.cdi.Injector;
import com.workfusion.odf2.core.cdi.Requires;
import com.workfusion.odf2.core.task.generic.GenericTask;
import com.workfusion.odf2.core.task.output.MultipleResults;
import com.workfusion.odf2.core.task.output.SingleResult;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;
import com.workfusion.odf2.core.webharvest.rpa.RpaDriver;
import com.workfusion.odf2.core.webharvest.rpa.RpaFactory;
import com.workfusion.odf2.core.webharvest.rpa.RpaRunner;
import com.workfusion.odf2.service.ControlTowerServicesModule;
import com.workfusion.odf2.service.s3.S3Module;
import com.workfusion.odf2.service.s3.S3Service;
import com.workfusion.odf2.service.vault.SecretsVaultService;
import com.workfusion.rpa.helpers.RPA;

@BotTask(requireRpa = true, roboticsFleet = "koozie2")
@Requires({ControlTowerServicesModule.class, SubmissionRepoModule.class,XpathRepoModule.class, S3Module.class})

public class SubmissionTask implements GenericTask {
	private final InputRepository inputRepository;
	private final Logger log;
	private final RpaRunner rpaRunner;
	private final SubmissionProcessor submissionProcessor;
	private final XpathRepository xpathRepository;
	private final SecretsVaultService secretsVault;
	private final S3Service s3Service;

	@Inject
	public SubmissionTask(Logger log,S3Service s3Service, Injector injector, InputRepository inputRepository, ConfigRepository configRepository, MultipleResults results, SubmissionProcessor submissionProcessor, SubmissionRepository submissionRepository,XpathRepository xpathRepository,SecretsVaultService secretsVault) {
		this.log = log;
		this.inputRepository = inputRepository;
		this.submissionProcessor = submissionProcessor;
		this.xpathRepository = xpathRepository;
		this.secretsVault = secretsVault;
		this.s3Service = s3Service;
		RpaFactory rpaFactory = injector.instance(RpaFactory.class);

		ChromeOptions chromeOptions = new ChromeOptions();
		chromeOptions.addArguments("--disable-notifications");
		chromeOptions.addArguments("disable-infobars");
		chromeOptions.addArguments("--disable-features=InsecureDownloadWarnings");
		chromeOptions.addArguments("--hide-crash-restore-bubble");

		Map<String, Object> chromePrefs = new Hashtable<String, Object>();
		chromePrefs.put("profile.default_content_settings.popups", 0);
		chromePrefs.put("download.prompt_for_download", true);
		chromePrefs.put("safebrowsing.enabled", true);
		chromePrefs.put("SEARCH_ALL_WINDOWS", true);

		chromeOptions.setExperimentalOption("prefs", chromePrefs);
		chromeOptions.setExperimentalOption("useAutomationExtension", false);
		chromeOptions.setExperimentalOption("excludeSwitches", Collections.singletonList("enable_automation"));
		chromeOptions.setExperimentalOption("w3c", false);

		this.rpaRunner = rpaFactory
				.builder(RpaDriver.UNIVERSAL)
				.startInPrivate(false)
				.maximizeOnStartup(true)
				.closeOnCompletion(true)
				.capability("chromeOptions", chromeOptions)
				.build();
	}

	@Override
	public TaskRunnerOutput run() {

		rpaRunner.execute(driver -> {
			DriverSettings settings = new DriverSettings().setElementWaitSeconds(90).setPageLoadWaitSeconds(90)
					.setNeedToLogElementsActions(true);
			log.info("Running Submission.");
			String inputTransactionUuid = null;
			try {
				String systemUser = System.getProperty("user.name");
				log.info("Current system User :."+systemUser);
				inputTransactionUuid = inputRepository.getExtractionCompletedTransactionsUsingSystemName(log,systemUser);
				log.info("New invoice available: {}", inputTransactionUuid);

				if (inputTransactionUuid != null && !inputTransactionUuid.isEmpty()) {
					log.info("Processing input transaction: {}", inputTransactionUuid);
					inputRepository.updateStatusByTransactionUuidAndSystemUser(Constants.STATUS_SUBMISSION_IN_PROGRESS, inputTransactionUuid, log,systemUser);
					submissionProcessor.executeSubmission(driver, inputTransactionUuid,secretsVault);
				}else {
					log.info("No Extraction_completed invoices are present in DS to process");
				}
			
			} catch (Exception ex) {		
				log.error("Exception inside SubmissionTask:"+ex);
				ErrorHandler errorHandler = new ErrorHandler(log, s3Service, driver);
				String s3Url = errorHandler.getScreenShot();
				inputRepository.updateErrorScreenshotByTransactionUuid(s3Url,log,inputTransactionUuid);
				driver.close();
				RPA.close();
			}
			finally {
				try {
					RPA.sendKeys(KeyUtilities.kATL_F4);
					RPA.sleep(1500);
					RPA.sendKeys(KeyUtilities.kALT_O);
					RPA.sleep(90000);
					RPA.sendKeys(KeyUtilities.kCTRL_W);
					RPA.sendKeys(KeyUtilities.kCTRL_W);
					RPA.sendKeys(KeyUtilities.kCTRL_W);
					RPA.sendKeys(KeyUtilities.kCTRL_W);
					RPA.sendKeys(KeyUtilities.kATL_F4);			
					RPA.close();
				} catch (Exception e) {
					log.warn("Error occured while closing the application:" + e);
					driver.close();
					RPA.close();
				}
			}
		});
		return Stream.of(
				new SingleResult().withColumn("some_column", "some_value"),
				new SingleResult().withColumn("some_column", "some_other_value"))
				.collect(MultipleResults.toMultipleResults());
	}

	

}
