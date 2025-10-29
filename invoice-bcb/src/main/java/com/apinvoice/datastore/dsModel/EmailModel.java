package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.EMAIL_ID_DS;

@Getter
@Setter
@NoArgsConstructor
@DatabaseTable(tableName = EMAIL_ID_DS)
public class EmailModel {

    public static final String NAME = Constants.NAME;
    public static final String VALUE = Constants.VALUE;

    @DatabaseField(columnName = NAME, dataType = DataType.STRING)
    private String Name;

    @DatabaseField(columnName = VALUE, dataType = DataType.STRING)
    private String Value;

    
}
