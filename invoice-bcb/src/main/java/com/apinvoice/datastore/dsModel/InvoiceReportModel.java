package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.INVOICE_REPORT_DS;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@DatabaseTable(tableName = INVOICE_REPORT_DS)
public class InvoiceReportModel {

    public static final String INPUT_TRANSACTION_UUID = Constants.INPUT_DS_TRANSACTION_UUID;
    public static final String BATCH = Constants.BATCH;
    public static final String SUPPLIER_NAME = Constants.REPORT_SUPPLIER_NAME;
    public static final String INVOICE_NUMBER = Constants.REPORT_INVOICE_NUMBER;
    public static final String INVOICE_DATE = Constants.INVOICE_DATE;
    public static final String STATUS = Constants.STATUS;
    public static final String YEAR_AND_WEEK = Constants.YEAR_AND_WEEK;
    public static final String EXCEPTION_REASON = Constants.EXCEPTION_REASON;

    @DatabaseField(columnName = INPUT_TRANSACTION_UUID, dataType = DataType.STRING)
    private String inputTransactionUuid;

    @DatabaseField(columnName = BATCH, dataType = DataType.STRING)
    private String batch;

    @DatabaseField(columnName = SUPPLIER_NAME, dataType = DataType.STRING)
    private String supplierName;

    @DatabaseField(columnName = INVOICE_NUMBER, dataType = DataType.STRING)
    private String invoiceNumber;

    @DatabaseField(columnName = INVOICE_DATE, dataType = DataType.STRING)
    private String invoiceDate;

    @DatabaseField(columnName = STATUS, dataType = DataType.STRING)
    private String status;

    @DatabaseField(columnName = YEAR_AND_WEEK, dataType = DataType.STRING)
    private String yearAndWeek;
    
    @DatabaseField(columnName = EXCEPTION_REASON, dataType = DataType.STRING)
    private String exceptionReason;

   
}
