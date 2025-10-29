package com.apinvoice.utils;

import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.apinvoice.pojo.GetSubmissionPojo;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

public class SubmissionDataManipulation {

    private final Logger log;

    public SubmissionDataManipulation(Logger log) {
        this.log = log;
    }

    public GetSubmissionPojo getFetchedData(List<SubmissionModel> list) {
        GetSubmissionPojo p = new GetSubmissionPojo();

        for (SubmissionModel d : list) {
            p.setUuid(d.getTransactionUuid());
            if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.SUPPLIER_NAME)) {
                p.setSupplier_name(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.SUPPLIER_FULL_NAME)) {
                p.setSupplier_full_name(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.MINIO_URL)) {
                p.setMinio_url(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.PO_NUMBER)) {
                p.setPo_number(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.TAX_AMOUNT)) {
                p.setTax_amount(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.STAND_PARCEL_SHIPPING_AMOUNT)) {
                p.setStand_parcel_shipping(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.FREIGHT_AMOUNT)) {
                p.setFreight_amount(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.SHIP_TO_ADDRESS)) {
                p.setState(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.STATE)) {
                p.setState(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.INVOICE_NUMBER)) {
                p.setInvoice_number(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.INVOICE_DATE)) {
                p.setInvoice_date(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.SHIPPING_AMOUNT)) {
                p.setShipping_amount(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.TOTAL_AMOUNT)) {
                p.setTotal_amount(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.IS_CREDIT_INVOICE)) {
                p.setIs_credit_invoice(d.getEnrichedValue());
            } else if (d.getFieldName().equalsIgnoreCase(GetSubmissionPojo.INVOICE_WORKSTREAM)) {
                p.setInvoice_workstream(d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.LINE_PO)) {
                p.getLine_po().put(d.getFieldName(), d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.LINE_NUMBER)) {
                p.getLine_number().put(d.getFieldName(), d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.QUANTITY)) {
                p.getQuantity().put(d.getFieldName(), d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.ITEM_DESCRIPTION)) {
                p.getItem_description().put(d.getFieldName(), d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.UNIT_PRICE)) {
                p.getUnit_price().put(d.getFieldName(), d.getEnrichedValue());
            } else if (d.getFieldName().contains(GetSubmissionPojo.EXTENDED_AMOUNT)) {
                p.getExtended_amount().put(d.getFieldName(), d.getEnrichedValue());
            }
        }

        int size = p.getQuantity().size();
        log.info(String.valueOf(size));

        if (!p.getLine_po().isEmpty()) {
            for (Map.Entry<String, String> m : p.getLine_po().entrySet())
                log.info("Line PO Key: {} : Line PO Value: {}", m.getKey(), m.getValue());
        }

        if (!p.getLine_number().isEmpty()) {
            for (Map.Entry<String, String> m : p.getLine_number().entrySet())
                log.info("Line Number Key: {} : Line Number Value: {}", m.getKey(), m.getValue());
        }

        if (!p.getQuantity().isEmpty()) {
            for (Map.Entry<String, String> m : p.getQuantity().entrySet())
                log.info("Line Qunatity Key: {} : Line Quantity Value: {}", m.getKey(), m.getValue());
        }

        if (!p.getItem_description().isEmpty()) {
            for (Map.Entry<String, String> m : p.getItem_description().entrySet())
                log.info("Line Item Description Key: {} : Line Item Description Value: {}", m.getKey(), m.getValue());
        }

        if (!p.getUnit_price().isEmpty()) {
            for (Map.Entry<String, String> m : p.getUnit_price().entrySet())
                log.info("Line Unit Price Key: {} : Line Unit Price Value: {}", m.getKey(), m.getValue());
        }

        if (!p.getExtended_amount().isEmpty()) {
            for (Map.Entry<String, String> m : p.getExtended_amount().entrySet())
                log.info("Line Extended Amount Key: {} : Line Extended Amount Value: {}", m.getKey(), m.getValue());
        }
        log.info(p.toString());
        return p;
    }
}
