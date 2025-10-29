package com.apinvoice.task.runner;

import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.processor.SaveExtractedFields;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.task.AdHocTask;
import com.workfusion.odf2.core.task.TaskInput;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.Map;

import org.json.JSONException;
import org.slf4j.Logger;

@BotTask
public class JsonProcessorTask implements AdHocTask {
    private final Logger log;
    private final SaveExtractedFields saveExtractedFields;
    private final InputRepository inputRepository;

    @Inject
    public JsonProcessorTask(Logger log, SaveExtractedFields saveExtractedFields, InputRepository inputRepository) {
        this.log = log;
        this.saveExtractedFields = saveExtractedFields;
        this.inputRepository = inputRepository;
    }

    @Override
    public TaskRunnerOutput run(TaskInput taskInput) {
        log.warn("Running JSON Processor Task");
        Map<String, String> varLists = taskInput.getVariables();
        String extFieldJson = varLists.get("task_result");
        String invoiceUrl = varLists.get("document");
        String taskId = varLists.get("task_id");
        String supplierName = "";
        try {
            supplierName = inputRepository.getSupplierName(invoiceUrl, log);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        log.info("invoice URL: \n{}", invoiceUrl);
        log.info("Supplier Name: \n{}", supplierName);
        log.info("ML Model Task ID: \n{}", taskId);
        log.info("Extracted Field json: \n{}", extFieldJson);


        try {
            saveExtractedFields.getExtractedValues(log, extFieldJson, invoiceUrl, supplierName, taskId);
        } catch (JSONException | SQLException e) {
            throw new RuntimeException(e);
        }

        return taskInput.asResult();
    }
}
