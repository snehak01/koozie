package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.INPUT_DS;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@DatabaseTable(tableName = INPUT_DS)
public class TransactionModel {

    public static final String INPUT_DATE = Constants.INPUT_DATE;
    public static final String BATCH = Constants.BATCH;
    public static final String INPUT_UUID = Constants.INPUT_UUID;


    @DatabaseField(columnName = INPUT_DATE, dataType = DataType.STRING)
    private String input_date;

    @DatabaseField(columnName = BATCH, dataType = DataType.STRING)
    private String batch;

    @DatabaseField(columnName = INPUT_UUID, dataType = DataType.STRING)
    private String input_uuid;


}
