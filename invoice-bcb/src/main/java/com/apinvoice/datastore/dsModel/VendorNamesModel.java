package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.SUPPLIER_NAME_DS;

@Getter
@Setter
@NoArgsConstructor
@DatabaseTable(tableName = SUPPLIER_NAME_DS)
public class VendorNamesModel {

    public static final String SUPPLIER_EMAIL_DOMAIN = Constants.SUPPLIER_EMAIL_DOMAIN;
    public static final String SUPPLIER_FULL_NAME = Constants.SUPPLIER_FULL_NAME;

    public static final String SUPPLIER_NUMBER = Constants.SUPPLIER_NUMBER;
    public static final String SUPPLIER_SITE = Constants.SUPPLIER_SITE;

    @DatabaseField(columnName = SUPPLIER_EMAIL_DOMAIN, dataType = DataType.STRING)
    private String supplierEmailDomain;

    @DatabaseField(columnName = SUPPLIER_FULL_NAME, dataType = DataType.STRING)
    private String supplierFullName;

    @DatabaseField(columnName = SUPPLIER_NUMBER, dataType = DataType.STRING)
    private String supplierNumber;

    @DatabaseField(columnName = SUPPLIER_SITE, dataType = DataType.STRING)
    private String supplierSite;

 
}
