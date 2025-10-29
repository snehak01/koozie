package com.apinvoice.task.runner;

import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.task.AdHocTask;
import com.workfusion.odf2.core.task.TaskInput;
import com.workfusion.odf2.core.task.output.MultipleResults;
import com.workfusion.odf2.core.task.output.SingleResult;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;

import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.List;

import static com.apinvoice.constant.Constants.STATUS_EXTRACTION_IN_PROGRESS;
import static com.apinvoice.constant.Constants.STATUS_MOVED_TO_MINIO;

@BotTask()
public class InvoiceListTask implements AdHocTask {

    private final InputRepository inputRepository;
    private final Logger log;
    MultipleResults results;
    List<InputModel> extractableInvoiceList;

    @Inject
    public InvoiceListTask(Logger log, InputRepository inputRepository, TaskInput taskInput) {
        this.log = log;
        this.inputRepository = inputRepository;
    }

    @Override
    public TaskRunnerOutput run(TaskInput taskInput) {
        log.info("Sending invoices for extraction.");
        try {
            extractableInvoiceList = inputRepository.getReadyForExctractionInvoice(STATUS_MOVED_TO_MINIO);
            inputRepository.updateStatusToExtractionInProgress(extractableInvoiceList, STATUS_EXTRACTION_IN_PROGRESS, log);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        log.info("extractableInvoiceList :"+extractableInvoiceList);
        results = new MultipleResults();
        if (!extractableInvoiceList.isEmpty()) {
            extractableInvoiceList.forEach(inv -> {
                results.addRow(new SingleResult().withColumn("document", inv.getMinioUrl()));
            });
        } else {
            results.addRow(new SingleResult().withColumn("document", ""));
        }

        return results;
    }
}