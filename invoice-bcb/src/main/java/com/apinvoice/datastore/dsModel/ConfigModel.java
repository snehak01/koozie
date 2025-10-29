package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import static com.apinvoice.constant.Constants.CONFIG_DS;

@Getter
@Setter
@ToString
@NoArgsConstructor
@DatabaseTable(tableName = CONFIG_DS)
public class ConfigModel {

    public static final String CONFIG_NAME = Constants.NAME;
    public static final String CONFIG_VALUE = Constants.VALUE;

    @DatabaseField(columnName = CONFIG_NAME, dataType = DataType.STRING)
    private String configName;

    @DatabaseField(columnName = CONFIG_VALUE, dataType = DataType.STRING)
    private String configValue;

    
   
}