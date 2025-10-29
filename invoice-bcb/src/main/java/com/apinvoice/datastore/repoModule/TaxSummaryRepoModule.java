package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.TaxSummaryRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;
import org.codejargon.feather.Provides;

import javax.inject.Singleton;
import java.sql.SQLException;

public class TaxSummaryRepoModule implements OdfModule {

    @Provides
    @Singleton
    TaxSummaryRepository taxSummaryRepository(ConnectionSource connectionSource) throws SQLException {
        return new TaxSummaryRepository(connectionSource);
    }
}
