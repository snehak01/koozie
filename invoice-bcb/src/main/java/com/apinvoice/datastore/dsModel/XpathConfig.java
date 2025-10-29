package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import static com.apinvoice.constant.Constants.XPATH_CONFIG_DS;

@Getter
@Setter
@NoArgsConstructor
@ToString
@DatabaseTable(tableName = XPATH_CONFIG_DS)
public class XpathConfig {

    public static final String CONFIG_KEY = Constants.KEY;
    public static final String CONFIG_VALUE = Constants.VALUE;

    @DatabaseField(columnName = CONFIG_KEY, dataType = DataType.STRING)
    private String key;

    @DatabaseField(columnName = CONFIG_VALUE, dataType = DataType.STRING)
    private String value;

   
}