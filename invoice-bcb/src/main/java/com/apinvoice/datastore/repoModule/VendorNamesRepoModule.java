package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.VendorNamesRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;
import org.codejargon.feather.Provides;

import javax.inject.Singleton;
import java.sql.SQLException;

public class VendorNamesRepoModule implements OdfModule {

    @Provides
    @Singleton
    public VendorNamesRepository vendorNamesRepository(ConnectionSource connectionSource) throws SQLException {
        return new VendorNamesRepository(connectionSource);
    }
}
