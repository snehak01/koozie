package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.InventoryShipToAddressRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;
import org.codejargon.feather.Provides;

import javax.inject.Singleton;
import java.sql.SQLException;

public class InventoryShipToAddressRepoModule implements OdfModule {

    @Provides
    @Singleton
    InventoryShipToAddressRepository inventoryShipToAddressRepository(ConnectionSource connectionSource) throws SQLException {
        return new InventoryShipToAddressRepository(connectionSource);
    }
}
