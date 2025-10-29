package com.apinvoice.datastore.dsModel;


import com.apinvoice.constant.Constants;
import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import static com.apinvoice.constant.Constants.INVENTORY_SHIP_TO_ADDRESS_DS;

@Getter
@Setter
@NoArgsConstructor
@DatabaseTable(tableName = INVENTORY_SHIP_TO_ADDRESS_DS)
public class InventoryShipToAddressModel {

    public static final String SHIP_TO_STATE = Constants.SHIP_TO_STATE;
    public static final String SHIP_TO_ADDRESS = Constants.SHIP_TO_ADDRESS;

    @DatabaseField(columnName = SHIP_TO_STATE, dataType = DataType.STRING)
    private String shipToState;

    @DatabaseField(columnName = SHIP_TO_ADDRESS, dataType = DataType.STRING)
    private String shipToAddress;
   
}
