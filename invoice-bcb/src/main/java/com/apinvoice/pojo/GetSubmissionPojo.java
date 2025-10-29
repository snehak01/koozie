package com.apinvoice.pojo;

import com.apinvoice.constant.Constants;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
@ToString
public class GetSubmissionPojo {

    //Extracted single fields name
    public static final String SUPPLIER_NAME = Constants.SUPPLIER_NAME;
    public static final String SUPPLIER_FULL_NAME = Constants.SUPPLIER_FULL_NAME;
    public static final String MINIO_URL = Constants.INVOICE_S3_MINIO_URL;
    public static final String STATE = Constants.EXT_FIELD_STATE;
    public static final String SHIP_TO_ADDRESS = Constants.EXT_FIELD_SHIP_TO_ADDRESS;
    public static final String INVOICE_NUMBER = Constants.EXT_FIELD_INVOICE_NUMBER;
    public static final String INVOICE_DATE = Constants.EXT_FIELD_INVOICE_DATE;
    public static final String SHIPPING_AMOUNT = Constants.EXT_FIELD_SHIPPING_AMOUNT;
    public static final String TOTAL_AMOUNT = Constants.EXT_FIELD_TOTAL_AMOUNT;
    public static final String IS_CREDIT_INVOICE = Constants.EXT_IS_CREDIT_INVOICE;

    public static final String PO_NUMBER = Constants.EXT_FIELD_PO_NUMBER;
    public static final String TAX_AMOUNT = Constants.EXT_FIELD_TAX_AMOUNT;
    public static final String STAND_PARCEL_SHIPPING_AMOUNT = Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT;
    public static final String FREIGHT_AMOUNT = Constants.EXT_FIELD_FREIGHT_AMOUNT;
    public static final String INVOICE_WORKSTREAM = Constants.EXT_FIELD_WORKSTREAM;


    //Extracted group fields name
    public static final String LINE_PO = Constants.EXT_FIELD_LINE_PO;
    public static final String LINE_NUMBER = Constants.EXT_FIELD_LINE_NO;
    public static final String QUANTITY = Constants.EXT_FIELD_LINE_QUANTITY;
    public static final String ITEM_DESCRIPTION = Constants.EXT_FIELD_ITEM_DESCRIPTION;
    public static final String UNIT_PRICE = Constants.EXT_FIELD_LINE_UNIT_PRICE;
    public static final String EXTENDED_AMOUNT = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT;


    public String uuid = "";
    public String supplier_name = "";
    public String supplier_full_name = "";
    public String minio_url = "";
    public String po_number = "";
    public String state = "";
    public String ship_to_address = "";
    public String invoice_number = "";
    public String invoice_date = "";

    public String total_amount = "";
    public String is_credit_invoice = "";

    public String tax_amount = "";
    public String shipping_amount = "";
    public String stand_parcel_shipping = "";
    public String freight_amount = "";
    public String invoice_workstream = "";

    public Map<String, String> line_po = new LinkedHashMap<>();
    public Map<String, String> line_number = new LinkedHashMap<>();
    public Map<String, String> quantity = new LinkedHashMap<>();
    public Map<String, String> item_description = new LinkedHashMap<>();
    public Map<String, String> unit_price = new LinkedHashMap<>();
    public Map<String, String> extended_amount = new LinkedHashMap<>();

  
}
