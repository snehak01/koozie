package com.apinvoice.datastore.dsRepository;

import static com.apinvoice.constant.Constants.YEAR_AND_WEEK;

import java.sql.SQLException;
import java.util.List;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.datastore.dsModel.InvoiceReportModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;

public class InvoiceReportRepository extends OrmLiteRepository<InvoiceReportModel> {

    private static final String PENDING_COLUMN = "";
    private static final String PENDING_STATUS = "";

    @Inject
    public InvoiceReportRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, InvoiceReportModel.class);
    }

    public void updateInvoiceReport(List<InvoiceReportModel> list, Logger log) throws SQLException {
        log.info("Updating invoice report datastore.");
        getDao().create(list);
    }

    public List<InvoiceReportModel> getByYearAndWeek(String year_and_week) throws SQLException {
        return this.getDao().queryForEq(YEAR_AND_WEEK, year_and_week);
    }

    public long getPendingRecordsCount() {
        try {
            return this.getDao().queryBuilder().where().eq(PENDING_COLUMN, PENDING_STATUS).countOf(); //actual column name and values
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
