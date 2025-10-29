package com.apinvoice.task;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.datastore.repoModule.InvoiceReportRepoModule;
import com.apinvoice.processor.SendReport;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.cdi.Injector;
import com.workfusion.odf2.core.cdi.Requires;
import com.workfusion.odf2.core.task.generic.GenericTask;
import com.workfusion.odf2.core.task.output.SingleResult;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;
import com.workfusion.odf2.service.ControlTowerServicesModule;

@BotTask
@Requires({InvoiceReportRepoModule.class, ControlTowerServicesModule.class})
public class SendEmail implements GenericTask {

    private final Logger log;
    SendReport sendReport;
    
    @Inject
    public SendEmail(Logger log, Injector injector, SendReport sendReport) {
        this.log = log;
        this.sendReport = sendReport;

    }

    @Override
    public TaskRunnerOutput run() {
        try {  
        	log.info("Started creating a report");
            sendReport.sendDailyReport();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        SingleResult singleResult = new SingleResult();
        singleResult.getColumns();
        return singleResult;
    }

}
