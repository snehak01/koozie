package com.apinvoice.task.runner;

import java.sql.SQLException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import org.json.JSONException;
import org.slf4j.Logger;

import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.processor.FieldValidation;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.task.AdHocTask;
import com.workfusion.odf2.core.task.TaskInput;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;

@BotTask
public class FieldValidationTask implements AdHocTask {
	private final Logger log;
	private final InputRepository inputRepository;
	private final FieldValidation fieldValidation;
	private final ConfigRepository configRepository;

	@Inject
	public FieldValidationTask(Logger log, InputRepository inputRepository, FieldValidation fieldValidation,ConfigRepository configRepository) {
		this.log = log;
		this.inputRepository = inputRepository;
		this.fieldValidation = fieldValidation;
		this.configRepository = configRepository;
	}

	@Override
	public TaskRunnerOutput run(TaskInput taskInput) {
		log.warn("Running FieldValidationTask ");
		Map<String, String> varLists = taskInput.getVariables();
		String extFieldJson = varLists.get("model_result");
		String invoiceUrl = varLists.get("document");
		String taskId = varLists.get("task_id");
		String supplierName = "";
		boolean reviewNeeded = false;

		try {
			supplierName = inputRepository.getSupplierName(invoiceUrl, log);

			log.info("Extracted Field json: \n{}", extFieldJson);
			log.info("invoice URL: \n{}", invoiceUrl);
			log.info("ML Model Task ID: \n{}", taskId);
			log.info("Supplier Name: \n{}", supplierName);

			reviewNeeded = fieldValidation.validateExtractedValues(extFieldJson, invoiceUrl, taskId, supplierName);

			
		} catch (SQLException | JSONException | ParseException e) {
			throw new RuntimeException(e);
		}
		return taskInput.asResult().withColumn("isReviewNeeded", String.valueOf(reviewNeeded));
	}

	public static List<List<InputModel>> divideDataInNodes(List<InputModel> list, int noOfNodes) {
		List<List<InputModel>> result = new ArrayList<>();
		int size = list.size();
		int partSize = size / noOfNodes;
		int remainder = size % noOfNodes;

		int startIndex = 0;
		for (int i = 0; i < 3; i++) {
			int endIndex = startIndex + partSize + (remainder-- > 0 ? 1 : 0);
			result.add(new ArrayList<>(list.subList(startIndex, endIndex)));
			startIndex = endIndex;
		}

		return result;
	}

}