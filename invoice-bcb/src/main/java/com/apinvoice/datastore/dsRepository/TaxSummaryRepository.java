package com.apinvoice.datastore.dsRepository;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.TaxSummaryModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.List;

public class TaxSummaryRepository extends OrmLiteRepository<TaxSummaryModel> {

    @Inject
    public TaxSummaryRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, TaxSummaryModel.class);
    }

    public List<TaxSummaryModel> getAll() {
        return findAll();
    }

    public String getTaxCodeByState(String state, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.TAX_CODE)
                .where()
                .like(Constants.TAX_STATE, state)
                .query().get(0).getTaxCode();
    }
}
