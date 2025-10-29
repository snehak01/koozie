package com.apinvoice.datastore.dsModel;

import static com.apinvoice.constant.Constants.SUBMISSION_DS;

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
@NoArgsConstructor
@AllArgsConstructor
@DatabaseTable(tableName = SUBMISSION_DS)
public class SubmissionModel {

    public static final String TRANSACTION_UUID = Constants.SUBMISSION_DS_TRANSACTION_UUID;
    public static final String SUBMISSION_UUID = Constants.SUBMISSION_UUID;
    public static final String FIELD_NAME = Constants.FIELD_NAME;
    public static final String EXTRACTED_VALUE = Constants.EXTRACTED_VALUE;
    public static final String ENRICHED_VALUE = Constants.ENRICHED_VALUE;

    @DatabaseField(columnName = TRANSACTION_UUID, dataType = DataType.STRING)
    private String transactionUuid;

    @DatabaseField(columnName = SUBMISSION_UUID, dataType = DataType.STRING)
    private String submissionUuid;

    @DatabaseField(columnName = FIELD_NAME, dataType = DataType.STRING)
    private String fieldName;

    @DatabaseField(columnName = EXTRACTED_VALUE, dataType = DataType.STRING)
    private String extractedValue;

    @DatabaseField(columnName = ENRICHED_VALUE, dataType = DataType.STRING)
    private String enrichedValue;

	
}
