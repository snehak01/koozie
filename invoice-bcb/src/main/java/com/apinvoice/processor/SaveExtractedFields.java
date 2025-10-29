package com.apinvoice.processor;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.SubmissionRepository;
import com.apinvoice.datastore.dsRepository.VendorNamesRepository;
import com.google.gson.Gson;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

public class SaveExtractedFields {

    private final SubmissionRepository submissionRepository;
    private final InputRepository inputRepository;
    private final VendorNamesRepository vendorNamesRepository;
    private final FieldPostProcessing fieldPostProcessing;

    String fieldSupplierName = Constants.SUPPLIER_NAME;
    String fieldInvoiceUrl = Constants.INVOICE_S3_MINIO_URL;
    String fieldSupplierFullName = Constants.SUPPLIER_FULL_NAME;

    String submissionUuid = "";
    String enrichedValue = "";

    //Single Extractable field
    String fieldInvoiceNumber = Constants.EXT_FIELD_INVOICE_NUMBER;
    String fieldInvoiceDate = Constants.EXT_FIELD_INVOICE_DATE;
    String fieldShipToAddress = Constants.EXT_FIELD_SHIP_TO_ADDRESS;
    String fieldShippedToState = Constants.EXT_FIELD_STATE;
    String fieldPoNumber = Constants.EXT_FIELD_PO_NUMBER;
    String fieldShippingAmount = Constants.EXT_FIELD_SHIPPING_AMOUNT;
    String fieldStandParcelShipping = Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT;
    String fieldFreightAmount = Constants.EXT_FIELD_FREIGHT_AMOUNT;
    String fieldTaxAmount = Constants.EXT_FIELD_TAX_AMOUNT;
    String fieldTotalAmount = Constants.EXT_FIELD_TOTAL_AMOUNT;

    //Group Extractable field
    String fieldLinePurchaseOrder = Constants.EXT_FIELD_LINE_PO;
    String fieldLineNumber = Constants.EXT_FIELD_LINE_NO;
    String fieldLineQuantity = Constants.EXT_FIELD_LINE_QUANTITY;
    String fieldLineUnitPrice = Constants.EXT_FIELD_LINE_UNIT_PRICE;
    String fieldLineExtendedAmount = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT;

    String extractedInvoiceNumber = "";
    String extractedInvoiceDate = "";
    String extractedShipToAddress = "";
    String extractedShippedToState = "";
    String extractedPoNumber = "";
    String extractedShippingAmount = "";
    String extractedStandardParcelShippingAmount = "";
    String extractedFreightAmount = "";
    String extractedTaxAmount = "";
    String extractedTotalAmount = "";

    @Inject
    public SaveExtractedFields(SubmissionRepository submissionRepository, InputRepository inputRepository, VendorNamesRepository vendorNamesRepository, FieldPostProcessing fieldPostProcessing) {
        this.submissionRepository = submissionRepository;
        this.inputRepository = inputRepository;
        this.vendorNamesRepository = vendorNamesRepository;
        this.fieldPostProcessing = fieldPostProcessing;
    }

    public void getExtractedValues(Logger log, String jsonString, String invoiceUrl, String supplierNameValue, String mlModelTaskId) throws JSONException, SQLException {

        //Getting all single items from ML json
        HashMap allItems = new Gson().fromJson(jsonString, HashMap.class);

        List<SubmissionModel> extractedList = new LinkedList<SubmissionModel>();

        String supplierFullNameValue = vendorNamesRepository.getByEmailDomainName(supplierNameValue, log);

        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldSupplierName, supplierNameValue, supplierNameValue));
        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldSupplierFullName, null, supplierFullNameValue));
        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceUrl, invoiceUrl, invoiceUrl));

        //Saving all single fields and values in list.
        if (allItems.get(fieldInvoiceNumber).toString() != null && !allItems.get(fieldInvoiceNumber).toString().isEmpty()) {
            extractedInvoiceNumber = allItems.get(fieldInvoiceNumber).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceNumber, extractedInvoiceNumber, enrichedValue));
        }
        if (allItems.get(fieldInvoiceDate).toString() != null && !allItems.get(fieldInvoiceDate).toString().isEmpty()) {
            extractedInvoiceDate = allItems.get(fieldInvoiceDate).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceDate, extractedInvoiceDate, enrichedValue));
        }
        if (allItems.get(fieldShipToAddress).toString() != null && !allItems.get(fieldShipToAddress).toString().isEmpty()) {
            extractedShipToAddress = allItems.get(fieldShipToAddress).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShipToAddress, extractedShipToAddress, enrichedValue));
        }
        if (allItems.get(fieldShippedToState).toString() != null && !allItems.get(fieldShippedToState).toString().isEmpty()) {
            extractedShippedToState = allItems.get(fieldShippedToState).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShippedToState, extractedShippedToState, enrichedValue));
        }
        if (allItems.get(fieldPoNumber).toString() != null && !allItems.get(fieldPoNumber).toString().isEmpty()) {
            extractedPoNumber = allItems.get(fieldPoNumber).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldPoNumber, extractedPoNumber, enrichedValue));
        }
        if (allItems.get(fieldShippingAmount).toString() != null && !allItems.get(fieldShippingAmount).toString().isEmpty()) {
            extractedShippingAmount = allItems.get(fieldShippingAmount).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShippingAmount, extractedShippingAmount, enrichedValue));
        }
        if (allItems.get(fieldStandParcelShipping).toString() != null && !allItems.get(fieldStandParcelShipping).toString().isEmpty()) {
            extractedStandardParcelShippingAmount = allItems.get(fieldStandParcelShipping).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldStandParcelShipping, extractedStandardParcelShippingAmount, enrichedValue));
        }
        if (allItems.get(fieldFreightAmount).toString() != null && !allItems.get(fieldFreightAmount).toString().isEmpty()) {
            extractedFreightAmount = allItems.get(fieldFreightAmount).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldFreightAmount, extractedFreightAmount, enrichedValue));
        }
        if (allItems.get(fieldTaxAmount).toString() != null && !allItems.get(fieldTaxAmount).toString().isEmpty()) {
            extractedTaxAmount = allItems.get(fieldTaxAmount).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldTaxAmount, extractedTaxAmount, enrichedValue));
        }
        if (allItems.get(fieldTotalAmount).toString() != null && !allItems.get(fieldTotalAmount).toString().isEmpty()) {
            extractedTotalAmount = allItems.get(fieldTotalAmount).toString();
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldTotalAmount, extractedTotalAmount, enrichedValue));
        }

        JSONObject obj = new JSONObject(jsonString);
        JSONArray arr = obj.getJSONArray("line_items");

        //Getting all group items from ML json
        for (int i = 0; i < arr.length(); i++) {
            if (arr.getJSONObject(i).getString(fieldLinePurchaseOrder) != null && !arr.getJSONObject(i).getString(fieldLinePurchaseOrder).isEmpty()) {
                String extractedLinePO = arr.getJSONObject(i).getString(fieldLinePurchaseOrder);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldLinePurchaseOrder + "." + i, extractedLinePO, enrichedValue));
            }
            if (arr.getJSONObject(i).getString(fieldLineNumber) != null && !arr.getJSONObject(i).getString(fieldLineNumber).isEmpty()) {
                String extractedLineNo = arr.getJSONObject(i).getString(fieldLineNumber);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldLineNumber + "." + i, extractedLineNo, enrichedValue));
            }
            if (arr.getJSONObject(i).getString(fieldLineQuantity) != null && !arr.getJSONObject(i).getString(fieldLineQuantity).isEmpty()) {
                String extractedQuantity = arr.getJSONObject(i).getString(fieldLineQuantity);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldLineQuantity + "." + i, extractedQuantity, enrichedValue));
            }
            if (arr.getJSONObject(i).getString(fieldLineUnitPrice) != null && !arr.getJSONObject(i).getString(fieldLineUnitPrice).isEmpty()) {
                String extractedUnitPrice = arr.getJSONObject(i).getString(fieldLineUnitPrice);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldLineUnitPrice + "." + i, extractedUnitPrice, enrichedValue));
            }
            if (arr.getJSONObject(i).getString(fieldLineExtendedAmount) != null && !arr.getJSONObject(i).getString(fieldLineExtendedAmount).isEmpty()) {
                String extractedExtendedAmount = arr.getJSONObject(i).getString(fieldLineExtendedAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldLineExtendedAmount + "." + i, extractedExtendedAmount, enrichedValue));
            }
        }
        try {
            List<SubmissionModel> postProcessedValueList = fieldPostProcessing.fieldsNormalize(extractedList, supplierNameValue, mlModelTaskId, submissionUuid);
            submissionRepository.updateExtractedList(postProcessedValueList, log);
            String statusExtractionCompleted = Constants.STATUS_EXTRACTION_COMPLETED;
            inputRepository.updateTransactionStatus(invoiceUrl, statusExtractionCompleted, log);
            inputRepository.updateTransactionUuid(invoiceUrl, mlModelTaskId, log);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}