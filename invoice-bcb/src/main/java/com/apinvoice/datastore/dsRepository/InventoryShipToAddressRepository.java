package com.apinvoice.datastore.dsRepository;

import com.apinvoice.datastore.dsModel.InventoryShipToAddressModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.List;

import static com.apinvoice.constant.Constants.*;

public class InventoryShipToAddressRepository extends OrmLiteRepository<InventoryShipToAddressModel> {

    @Inject
    public InventoryShipToAddressRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, InventoryShipToAddressModel.class);
    }

    public List<InventoryShipToAddressModel> getAll() {
        return findAll();
    }

    public List<InventoryShipToAddressModel> getAddressByState(String state, Logger log) throws SQLException {
        log.info("Fetching Ship to addresses from DS.");
        return this.getDao().queryBuilder()
                .where().eq(SHIP_TO_STATE, state).query();
    }
}
