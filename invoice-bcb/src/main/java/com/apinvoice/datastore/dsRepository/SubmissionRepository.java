package com.apinvoice.datastore.dsRepository;

import static com.apinvoice.constant.Constants.SUBMISSION_DS_TRANSACTION_UUID;

import java.sql.SQLException;
import java.util.List;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;

public class SubmissionRepository extends OrmLiteRepository<SubmissionModel> {

    @Inject
    public SubmissionRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, SubmissionModel.class);
    }

    public void updateExtractedList(List<SubmissionModel> list, Logger log) throws SQLException {
        log.info("Saving Extracted data to datastore.");
        getDao().create(list);
        log.info("Extracted value saved in datastore.");
    }

    public List<SubmissionModel> getEnrichedFieldValues(String inputTransactionUuid, Logger log) throws SQLException {
       
        return this.getDao().queryBuilder()
                .where().eq(SUBMISSION_DS_TRANSACTION_UUID, java.util.UUID.fromString(inputTransactionUuid)).query();
      
    }

    public List<SubmissionModel> getExtractedDetailsFromInvoice(String uuid, Logger log) throws SQLException {
        log.info("Fetching data from datastore.");
        return getDao().queryBuilder().groupBy(SUBMISSION_DS_TRANSACTION_UUID)
                .where().eq(SUBMISSION_DS_TRANSACTION_UUID, java.util.UUID.fromString(uuid)).query();
    }
}
