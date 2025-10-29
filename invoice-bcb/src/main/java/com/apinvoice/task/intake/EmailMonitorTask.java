package com.apinvoice.task.intake;

import java.util.List;
import java.util.stream.Stream;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.apinvoice.datastore.repoModule.InputRepoModule;
import com.apinvoice.email.DownloadAttachmentMails;
import com.apinvoice.processor.EmailRead;
import com.apinvoice.utils.ErrorHandler;
import com.apinvoice.utils.FunctionsViews;
import com.workfusion.automation.rpa.driver.DriverSettings;
import com.workfusion.automation.rpa.driver.RobotDriverWrapper;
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
import com.workfusion.odf2.service.s3.S3Module;
import com.workfusion.odf2.service.s3.S3Service;
import com.workfusion.rpa.helpers.RPA;

@BotTask(requireRpa = true, roboticsFleet = "koozie1")
@Requires({InputRepoModule.class, S3Module.class})
public class EmailMonitorTask implements GenericTask {
	private static List<InputModel> transactionList;
	private final InputRepository inputRepository;
	private final Logger log;
	private final ConfigRepository configRepository;
	private final XpathConfigRepository xpathConfigRepository;
	private final RpaRunner rpaRunner;
	private final EmailRead emailRead;
	private final DownloadAttachmentMails downloadAttachmentMails;
	FunctionsViews functionsViews;
	
	RPA rpa;
	private S3Service s3Service;
	

	@Inject
	public EmailMonitorTask(Logger log,S3Service s3Service, Injector injector, InputRepository inputRepository, ConfigRepository configRepository,XpathConfigRepository xpathConfigRepository, EmailRead emailRead, DownloadAttachmentMails downloadAttachmentMails, MultipleResults results, SingleResult singleResult) {
		this.log = log;
		this.inputRepository = inputRepository;
		this.configRepository = configRepository;
		this.xpathConfigRepository = xpathConfigRepository;
		this.emailRead = emailRead;
		this.downloadAttachmentMails = downloadAttachmentMails;
		this.rpa = injector.instance(RPA.class);
		this.s3Service = s3Service;
		RpaFactory rpaFactory = injector.instance(RpaFactory.class);
		this.rpaRunner = rpaFactory.builder(RpaDriver.DESKTOP)
				.closeOnCompletion(true).build();
	}

	@Override
	public TaskRunnerOutput run() {
		rpaRunner.execute(driver -> {
			DriverSettings settings = new DriverSettings().setElementWaitSeconds(90).setPageLoadWaitSeconds(90)
					.setNeedToLogElementsActions(true);
			RobotDriverWrapper wrapper = new RobotDriverWrapper(log, settings);
			try {
				transactionList = emailRead.readEmails(log, wrapper, downloadAttachmentMails, functionsViews, inputRepository, configRepository,xpathConfigRepository);
			} catch (Exception e) {
				log.error("Exception insdie EmailMonitorTask "+e.toString());
				ErrorHandler errorHandler = new ErrorHandler(log, s3Service, driver);
				String s3Url = errorHandler.getScreenShot();
				RPA.close();
				driver.close();
				log.info("s3Url for error screenshot: "+s3Url);				
			}
		});

		log.info("Total transaction size after extraction_completed status :"+transactionList.size());		

		return Stream.of(
				new SingleResult().withColumn("total_invoices_to_process", ""+transactionList.size()))
				.collect(MultipleResults.toMultipleResults());
	}
	
	
	/*
	 * public TaskRunnerOutput run1() { System.out.println("sample method"); return
	 * null; }
	 */

}
