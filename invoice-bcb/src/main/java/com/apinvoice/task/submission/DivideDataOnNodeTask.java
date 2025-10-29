package com.apinvoice.task.submission;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.workfusion.odf2.compiler.BotTask;
import com.workfusion.odf2.core.task.AdHocTask;
import com.workfusion.odf2.core.task.TaskInput;
import com.workfusion.odf2.core.task.output.MultipleResults;
import com.workfusion.odf2.core.task.output.SingleResult;
import com.workfusion.odf2.core.task.output.TaskRunnerOutput;

@BotTask
public class DivideDataOnNodeTask implements AdHocTask {

	private final Logger log;
	private final InputRepository inputRepository;
	private final ConfigRepository configRepository;

	@Inject
	public DivideDataOnNodeTask(Logger log, InputRepository inputRepository, ConfigRepository configRepository) {
		this.log = log;
		this.inputRepository = inputRepository;
		this.configRepository = configRepository;
	}


	@Override
	public TaskRunnerOutput run(TaskInput taskInput) {

		MultipleResults mulitpleResult = new MultipleResults();
		List<InputModel> transactionList = new ArrayList<InputModel>();
		try {
			Map<String,String> mapConfig = configRepository.getConfigurationMap();
			String nodesStr = mapConfig.get("no_of_nodes");
			String nodeNames = mapConfig.get("nodes_system_names");

			transactionList = inputRepository.getReadyForExctractionInvoice(Constants.STATUS_EXTRACTION_COMPLETED);
			log.info("Total transaction size after extraction_completed status :"+transactionList.size());

			List<List<InputModel>> result = multiNodeDataCreation(transactionList, nodesStr, nodeNames);

			for(int i =0;i<result.size();i++) {
				SingleResult singleResult = new SingleResult();
				singleResult.setColumn("divided_result", ""+result.get(i).size());
				mulitpleResult.addRow(singleResult);
			}
		} catch (SQLException e) {
			log.error("Exception inside TaskRunnerOutput");
		}
		return mulitpleResult;
	}


	private List<List<InputModel>> multiNodeDataCreation(List<InputModel> transactionList,String nodesStr,String nodeSystemNames) {
		List<List<InputModel>> result = new ArrayList<>();
		int noOfNodes = 0;
		try {
			noOfNodes = Integer.parseInt(nodesStr);
		} catch (NumberFormatException e1) {
			e1.printStackTrace();
			log.error("Error while conversion :"+e1.getStackTrace());
		}

		String[] nodesNameArr = nodeSystemNames.split(";");
		log.info("Node names configured in DS :"+nodeSystemNames+" and its size :"+nodesNameArr.length);

		if (nodesNameArr.length == noOfNodes) {
			result = divideDataInNodes(transactionList, noOfNodes);
			log.info("Divided data size:"+result.size());

			for (int i = 0; i < result.size(); i++) {
				List<InputModel> list = result.get(i);
				try {
					inputRepository.updateNodeDetails(list, log, nodesNameArr[i]);
				} catch (SQLException e) {				
					log.error("Error while update node details :"+e.getStackTrace());
				}
			}
		} else {
			log.error("Node configuration in DS is not proper");
		}


		return result;
	}



	public static List<List<InputModel>> divideDataInNodes(List<InputModel> list, int noOfNodes) {
		List<List<InputModel>> result = new ArrayList<>();
		int size = list.size();

		if (noOfNodes <= 0) {
			throw new IllegalArgumentException("Number of nodes must be greater than 0");
		}

		// If nodes are more than elements, reduce nodes to size
		noOfNodes = Math.min(noOfNodes, size);

		int partSize = size / noOfNodes;
		int remainder = size % noOfNodes;

		int startIndex = 0;
		for (int i = 0; i < noOfNodes; i++) {
			int endIndex = startIndex + partSize + (remainder-- > 0 ? 1 : 0);
			result.add(new ArrayList<>(list.subList(startIndex, endIndex)));
			startIndex = endIndex;
		}

		return result;
	}


}
