package com.apinvoice.datastore.dsRepository;

import com.apinvoice.datastore.dsModel.TransactionModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.List;

import static com.apinvoice.constant.Constants.BATCH;
import static com.apinvoice.constant.Constants.INPUT_UUID;

public class TransactionRepository extends OrmLiteRepository<TransactionModel> {

    @Inject
    public TransactionRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, TransactionModel.class);
    }

    public List<TransactionModel> getAll() {
        return findAll();
    }

    /* Update data to input datastore */
    public void updateInputTransaction(List<TransactionModel> list, Logger log) throws SQLException {
        log.info("Updating Input datastore.");
        getDao().create(list);
    }

    /* Get batch name by input uuid */
    public String getByInputUuid(String uuid, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(BATCH)
                .where()
                .like(INPUT_UUID, uuid)
                .query().get(0).getBatch();
    }

    

}
