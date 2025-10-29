package com.apinvoice.datastore.dsModel;

import static com.apinvoice.constant.Constants.INPUT_DS;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@DatabaseTable(tableName = INPUT_DS)
@NoArgsConstructor
@AllArgsConstructor
public class InputModel {

    public static final String RECEIVED_DATE = Constants.RECEIVED_DATE;
    public static final String BATCH = Constants.BATCH;
    public static final String SUPPLIER_NAME = Constants.SUPPLIER_NAME;
    public static final String EMAIL_SUBJECT = Constants.EMAIL_SUBJECT;
    public static final String ATTACHED_FILE_NAME = Constants.ATTACHED_FILE_NAME;
    public static final String INVOICE_S3_MINIO_URL = Constants.INVOICE_S3_MINIO_URL;
    public static final String STATUS = Constants.STATUS;
    public static final String TRANSACTION_UUID = Constants.INPUT_DS_TRANSACTION_UUID;
    public static final String UUID = Constants.INPUT_UUID;
    
    public static final String NODE = Constants.NODE;
    public static final String ERROR_SCREENSHOT = Constants.ERROR_SCRENSHOT;
    @DatabaseField(columnName = RECEIVED_DATE, dataType = DataType.STRING)
    private String receivedDate;

    @DatabaseField(columnName = BATCH, dataType = DataType.STRING)
    private String batch;

    @DatabaseField(columnName = SUPPLIER_NAME, dataType = DataType.STRING)
    private String supplierName;

    @DatabaseField(columnName = EMAIL_SUBJECT, dataType = DataType.STRING)
    private String emailSubject;

    @DatabaseField(columnName = ATTACHED_FILE_NAME, dataType = DataType.STRING)
    private String attachedFileName;

    @DatabaseField(columnName = INVOICE_S3_MINIO_URL, dataType = DataType.STRING)
    private String minioUrl;

    @DatabaseField(columnName = STATUS, dataType = DataType.STRING)
    private String status;

    @DatabaseField(columnName = TRANSACTION_UUID, dataType = DataType.STRING)
    private String transactionUuid;

    @DatabaseField(columnName = UUID, dataType = DataType.STRING)
    private String uuid;
    
    @DatabaseField(columnName = NODE, dataType = DataType.STRING)
    private String node;
    
    @DatabaseField(columnName = ERROR_SCREENSHOT, dataType = DataType.STRING)
    private String errorScreenshot;
    
    
}
