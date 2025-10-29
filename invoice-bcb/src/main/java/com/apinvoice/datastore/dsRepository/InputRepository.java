package com.apinvoice.datastore.dsRepository;

import static com.apinvoice.constant.Constants.ATTACHED_FILE_NAME;
import static com.apinvoice.constant.Constants.BATCH;
import static com.apinvoice.constant.Constants.ERROR_SCRENSHOT;
import static com.apinvoice.constant.Constants.INPUT_DS_TRANSACTION_UUID;
import static com.apinvoice.constant.Constants.INVOICE_S3_MINIO_URL;
import static com.apinvoice.constant.Constants.NODE;
import static com.apinvoice.constant.Constants.STATUS;
import static com.apinvoice.constant.Constants.STATUS_EXTRACTION_COMPLETED;
import static com.apinvoice.constant.Constants.SUPPLIER_NAME;

import java.sql.SQLException;
import java.util.List;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InputModel;
import com.j256.ormlite.stmt.UpdateBuilder;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;

public class InputRepository extends OrmLiteRepository<InputModel> {


	@Inject
	public InputRepository(ConnectionSource connectionSource) throws SQLException {
		super(connectionSource, InputModel.class);
	}

	/* Update data to input datastore */
	public void updateTransactionList(List<InputModel> list, Logger log) throws SQLException {
		log.info("Saving emails details in datastore.");
		getDao().create(list);
		log.info("Email details Saved in datastore.");	
	}

	public List<InputModel> getReadyForExctractionInvoice(String status) throws SQLException {
		return this.getDao().queryForEq(STATUS, status);
	}

	public String getExtractionCompletedTransactions(Logger log) throws SQLException {
		return this.getDao().queryBuilder().selectColumns(INPUT_DS_TRANSACTION_UUID)
				.where()
				.like(STATUS, STATUS_EXTRACTION_COMPLETED)
				.query().get(0).getTransactionUuid();
	}

	public String getSupplierName(String invoiceUrl, Logger log) throws SQLException {
		return this.getDao().queryBuilder().selectColumns(SUPPLIER_NAME)
				.where()
				.like(INVOICE_S3_MINIO_URL, invoiceUrl)
				.query().get(0).getSupplierName();
	}

	public String getFileName(String invoiceUrl, Logger log) throws SQLException {
		return this.getDao().queryBuilder().selectColumns(ATTACHED_FILE_NAME)
				.where()
				.like(INVOICE_S3_MINIO_URL, invoiceUrl)
				.query().get(0).getAttachedFileName();
	}

	public void updateStatusToExtractionInProgress(List<InputModel> list, String status, Logger log) throws SQLException {
		log.info("Invoices ready for extractions are:");
		list.forEach(i -> log.info(i.getMinioUrl()));

		list.forEach(tr -> {
			try {
				UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
				updateBuilder
				.updateColumnValue(STATUS, status)
				.where()
				.like(INVOICE_S3_MINIO_URL, tr.getMinioUrl());

				updateBuilder.update();

			} catch (SQLException e) {
				throw new RuntimeException(e);
			}
		});
		log.info("Status updated to Extraction in progress.");
	}

	public void updateTransactionStatus(String invoiceUrl, String status, Logger log) throws SQLException {
		log.info("Updating status to Extraction Completed.");

		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(STATUS, status)
			.where()
			.like(INVOICE_S3_MINIO_URL, invoiceUrl);
			updateBuilder.update();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		log.info("Status updated to Extraction Completed.");
	}

	public void updateTransactionUuid(String invoiceUrl, String mlModelTaskId, Logger log) throws SQLException {
		log.info("Updating transaction status");
		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(INPUT_DS_TRANSACTION_UUID, java.util.UUID.fromString(mlModelTaskId))
			.where()
			.like(INVOICE_S3_MINIO_URL, invoiceUrl);
			updateBuilder.update();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		log.info("Status updated to Extraction Completed.");
	}

	public void updateStatusByTransactionUuid(String status, String uuid, Logger log) throws SQLException {
		log.info("Updating input transaction status");
		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(STATUS, status)
			.where()
			.like(INPUT_DS_TRANSACTION_UUID, java.util.UUID.fromString(uuid));
			updateBuilder.update();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		log.info("Status updated to {}.", status);
	}

	public void updateCompleteTxnStatus(String uuid, Logger log) throws SQLException {
		log.info("Updating status of data");
		getDao().updateBuilder().updateColumnValue("status", "COMPLETED").update();
	}

	public void updateInProgressTxnStatus(String uuid, Logger log) throws SQLException {
		log.info("Updating status of data");
		getDao().updateBuilder().updateColumnValue("status", "IN_PROGRESS").update();
	}

	public void updateBatchNameByTransactionUuid(String batchName, String uuid, Logger log) throws SQLException {
		log.info("Updating input transaction status");
		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(BATCH, batchName)
			.where()
			.like(INPUT_DS_TRANSACTION_UUID, java.util.UUID.fromString(uuid));
			updateBuilder.update();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		log.info("Batch updated to {}.", batchName);
	}

	public void updateNodeDetails(List<InputModel> list,Logger log,String nodeName) throws SQLException {
		
		list.forEach(tr -> {
			try {
				log.info("Invoices status updating for node wise execution:"+nodeName+ "::uuid:"+tr.getUuid());
				UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
				updateBuilder.updateColumnValue(NODE, nodeName).where().eq(Constants.INPUT_UUID, tr.getUuid());//eq(tr.getUuid(), java.util.UUID.fromString(uuid).update();
				updateBuilder.update();

			} catch (SQLException e) {
				throw new RuntimeException(e);
			}
		});
	}
	
	public String getExtractionCompletedTransactionsUsingSystemName(Logger log,String systemName) throws SQLException {
		List<InputModel> list =  this.getDao().queryBuilder().selectColumns(INPUT_DS_TRANSACTION_UUID)
				.where()
				.like(STATUS, STATUS_EXTRACTION_COMPLETED).and().eq(Constants.NODE, systemName)
				.query();
		if(list.size()>0) {
			return list.get(0).getTransactionUuid();
		}else {
			return "";
		}
	}

	public void updateStatusByTransactionUuidAndSystemUser(String status, String uuid, Logger log,String systemUser) throws SQLException {
		log.info("Updating input transaction status");
		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(STATUS, status)
			.where()
			.like(INPUT_DS_TRANSACTION_UUID, java.util.UUID.fromString(uuid)).and().eq(Constants.NODE, systemUser);
			updateBuilder.update();

		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		log.info("Status updated to {}.", status);
	}
	
	public void updateErrorScreenshotByTransactionUuid(String screenShotUrl, Logger log,String uuid) {
		log.info("Updating error screnshot");
		try {
			UpdateBuilder<InputModel, java.util.UUID> updateBuilder = this.getDao().updateBuilder();
			updateBuilder
			.updateColumnValue(ERROR_SCRENSHOT, screenShotUrl)
			.where()
			.like(INPUT_DS_TRANSACTION_UUID, java.util.UUID.fromString(uuid));
			updateBuilder.update();
 
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
     log.info("URL updated to {}.", screenShotUrl);
	}
	
	
}
