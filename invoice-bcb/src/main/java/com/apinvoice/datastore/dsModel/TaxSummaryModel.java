package com.apinvoice.datastore.dsModel;


import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.STATE_TAX_CODE_DS;

@Getter
@Setter
@NoArgsConstructor
@DatabaseTable(tableName = STATE_TAX_CODE_DS)
public class TaxSummaryModel {

    public static final String TAX_STATE = Constants.TAX_STATE;
    public static final String TAX_CODE = Constants.TAX_CODE;

    @DatabaseField(columnName = TAX_STATE, dataType = DataType.STRING)
    private String taxState;

    @DatabaseField(columnName = TAX_CODE, dataType = DataType.STRING)
    private String taxCode;

   
}
