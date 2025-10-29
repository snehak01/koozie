package com.apinvoice.datastore.dsRepository;

import java.sql.SQLException;
import java.util.List;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.VendorNamesModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;

public class VendorNamesRepository extends OrmLiteRepository<VendorNamesModel> {

    @Inject
    public VendorNamesRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, VendorNamesModel.class);
    }

    public List<VendorNamesModel> getAll() {
        return findAll();
    }

    public String getByEmailDomainName(String supplierEmailDomainName, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.SUPPLIER_FULL_NAME)
                .where()
                .like(Constants.SUPPLIER_EMAIL_DOMAIN, supplierEmailDomainName)
                .query().get(0).getSupplierFullName();
    }
    
    public VendorNamesModel getSupplierDetail(String supplierFullName, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.SUPPLIER_FULL_NAME,Constants.SUPPLIER_NUMBER,Constants.SUPPLIER_SITE)
                .where()
                .like(Constants.SUPPLIER_FULL_NAME, supplierFullName)
                .query().get(0);
    }
}