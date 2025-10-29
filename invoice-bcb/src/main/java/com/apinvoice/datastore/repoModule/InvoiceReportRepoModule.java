package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.InvoiceReportRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;
import org.codejargon.feather.Provides;

import javax.inject.Singleton;
import java.sql.SQLException;

public class InvoiceReportRepoModule implements OdfModule {

    @Provides
    @Singleton
    public InvoiceReportRepository invoiceReportRepository(ConnectionSource connectionSource) throws SQLException {
        return new InvoiceReportRepository(connectionSource);
    }
}
