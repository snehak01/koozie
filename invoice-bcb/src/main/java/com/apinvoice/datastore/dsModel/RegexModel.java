package com.apinvoice.datastore.dsModel;

import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.REGEX_PATTERN_DS;

@Getter
@Setter
@NoArgsConstructor
@DatabaseTable(tableName = REGEX_PATTERN_DS)
public class RegexModel {

    public static final String REGEX_NAME = Constants.REGEX_NAME;
    public static final String REGEX_PATTERN = Constants.REGEXP;

    @DatabaseField(columnName = REGEX_NAME, dataType = DataType.STRING)
    private String regexName;

    @DatabaseField(columnName = REGEX_PATTERN, dataType = DataType.STRING)
    private String regexPattern;

    
}
