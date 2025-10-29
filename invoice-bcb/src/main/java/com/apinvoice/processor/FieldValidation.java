package com.apinvoice.processor;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.RegexRepository;
import com.apinvoice.datastore.dsRepository.SubmissionRepository;
import com.apinvoice.datastore.dsRepository.VendorNamesRepository;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FieldValidation {

    private final Logger log;
    private final SubmissionRepository submissionRepository;
    private final InputRepository inputRepository;
    private final VendorNamesRepository vendorNamesRepository;
    private final FieldPostProcessing fieldPostProcessing;
    private final RegexRepository regexRepository;

    //Single values fields
    String fieldInvoiceUrl = Constants.INVOICE_S3_MINIO_URL;
    String fieldSupplierName = Constants.SUPPLIER_NAME;
    String fieldSupplierFullName = Constants.SUPPLIER_FULL_NAME;
    String fieldInvoiceNumber = Constants.EXT_FIELD_INVOICE_NUMBER;
    String fieldInvoiceDate = Constants.EXT_FIELD_INVOICE_DATE;
    String fieldShipToAddress = Constants.EXT_FIELD_SHIP_TO_ADDRESS;
    String fieldShippedToState = Constants.EXT_FIELD_STATE;
    String fieldPoNumber = Constants.EXT_FIELD_PO_NUMBER;
    String fieldShippingAmount = Constants.EXT_FIELD_SHIPPING_AMOUNT;
    String fieldStandardParcelShippingAmount = Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT;
    String fieldFreightAmount = Constants.EXT_FIELD_FREIGHT_AMOUNT;
    String fieldTaxAmount = Constants.EXT_FIELD_TAX_AMOUNT;
    String fieldCreditAmount = Constants.EXT_FIELD_CREDIT_AMOUNT;
    String fieldTotalAmount = Constants.EXT_FIELD_TOTAL_AMOUNT;

    //Group value fields
    String feildLinePurchaseOrder = Constants.EXT_FIELD_LINE_PO;
    String feildLineNo = Constants.EXT_FIELD_LINE_NO;
    String feildLineQuantity = Constants.EXT_FIELD_LINE_QUANTITY;
    String feildLineUnitPrice = Constants.EXT_FIELD_LINE_UNIT_PRICE;
    String feildLineExtendedAmount = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT;

    String submissionUuid = "";
    String enrichedValue = "";

    //Getting all single items from json
    String extractedInvoiceNumber = "";
    String extractedInvoiceDate = "";
    String extractedShipToAddress = "";
    String extractedShippedToState = "";
    String extractedPoNumber = "";
    String extractedTotalAmount = "";
    String extractedTaxAmount = "";
    String extractedShippingAmount = "";
    String extractedStandardParcelShippingAmount = "";
    String extractedFreightAmount = "";
    String extractedCreditAmount = "";

    //Getting Line items from json
    String linePO = "";
    String lineNo = "";
    String lineQuantity = "";
    String lineUnitPrice = "";
    String lineExtendedAmount = "";

    String amountsRegexp = "^([0-9]*)([.])([0-9]*)$";
    String invoiceNumberRegexp = "";
    String invoiceDateRegexp = "^([0-9]{2})([-])([A-Za-z]{3})([-])([0-9]{4})$";
    String poRegexp = "^([0-9]{7})";
    String lineNoRegexp = "^([0-9])?([0-9])$";
    String linePoRegexp = "^([0-9]{7})";
    String stateRegexp = "^([A-Za-z]{2})";

    @Inject
    public FieldValidation(Logger log, SubmissionRepository submissionRepository, InputRepository inputRepository, VendorNamesRepository vendorNamesRepository, FieldPostProcessing fieldPostProcessing, RegexRepository regexRepository) {
        this.log = log;
        this.submissionRepository = submissionRepository;
        this.inputRepository = inputRepository;
        this.vendorNamesRepository = vendorNamesRepository;
        this.fieldPostProcessing = fieldPostProcessing;
        this.regexRepository = regexRepository;
    }

    public boolean validateExtractedValues(String jsonString, String invoiceUrl, String mlModelTaskId, String supplierNameValue) throws SQLException, JSONException, ParseException {
        List<SubmissionModel> extractedList = getExtractedValues(jsonString, invoiceUrl, mlModelTaskId, supplierNameValue);
        List<SubmissionModel> enrichedList = fieldPostProcessing.fieldsNormalize(extractedList, supplierNameValue, mlModelTaskId, submissionUuid);
        boolean isReviewNeeded = validateVendorSpecificValues(enrichedList, invoiceUrl, supplierNameValue);
        boolean mandatoryFieldsMissing = checkMandatoryFields(enrichedList);
        
        if(mandatoryFieldsMissing)
        	isReviewNeeded = true;

        if (!isReviewNeeded) {
            submissionRepository.updateExtractedList(enrichedList, log);
            inputRepository.updateTransactionUuid(invoiceUrl, mlModelTaskId, log);
            inputRepository.updateTransactionStatus(invoiceUrl, Constants.STATUS_EXTRACTION_COMPLETED, log);
        }
        return isReviewNeeded;
    }

    private List<SubmissionModel> getExtractedValues(String jsonString, String invoiceUrl, String mlModelTaskId, String supplierNameValue) throws JSONException, SQLException {
        log.info("Validating extracted field for ML Task ID : {}", mlModelTaskId);

        JSONObject obj = new JSONObject(jsonString);
        JSONArray arr = obj.getJSONArray("tags");

        List<SubmissionModel> extractedList = new LinkedList<SubmissionModel>();

        String supplierFullNameValue = vendorNamesRepository.getByEmailDomainName(supplierNameValue, log);

        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldSupplierName, supplierNameValue, supplierNameValue));
        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldSupplierFullName, null, supplierFullNameValue));
        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceUrl, invoiceUrl, invoiceUrl));

        log.info("Supplier Full Name: {}", supplierFullNameValue);
        log.info("Invoice URL: {}", invoiceUrl);

        for (int i = 0; i < arr.length(); i++) {
            JSONObject tag = (JSONObject) arr.get(i);

            if (tag.get("tag").equals(fieldInvoiceNumber)) {
                extractedInvoiceNumber = (String) tag.get("text");
                log.info("Invoice Number {}", extractedInvoiceNumber);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceNumber, extractedInvoiceNumber, enrichedValue));
            }

            if (tag.get("tag").equals(fieldInvoiceDate)) {
                extractedInvoiceDate = (String) tag.get("text");
                log.info("Invoice Date {}", extractedInvoiceDate);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldInvoiceDate, extractedInvoiceDate, enrichedValue));
            }

            if (tag.get("tag").equals(fieldShipToAddress)) {
                extractedShipToAddress = (String) tag.get("text");
                log.info("Ship to address {}", extractedTotalAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShipToAddress, extractedShipToAddress, enrichedValue));
            }

            if (tag.get("tag").equals(fieldShippedToState)) {
                extractedShippedToState = (String) tag.get("text");
                log.info("State {}", extractedShippedToState);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShippedToState, extractedShippedToState, enrichedValue));
            }
            if (tag.get("tag").equals(fieldPoNumber)) {
                extractedPoNumber = (String) tag.get("text");
                log.info("PO Number {}", extractedPoNumber);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldPoNumber, extractedPoNumber, enrichedValue));
            }
            if (tag.get("tag").equals(fieldShippingAmount)) {
                extractedShippingAmount = (String) tag.get("text");
                log.info("Shipping Amount {}", extractedShippingAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldShippingAmount, extractedShippingAmount, enrichedValue));
            }
            if (tag.get("tag").equals(fieldStandardParcelShippingAmount)) {
                extractedStandardParcelShippingAmount = (String) tag.get("text");
                log.info("Standard Parcel Shipping Amount {}", extractedStandardParcelShippingAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldStandardParcelShippingAmount, extractedStandardParcelShippingAmount, enrichedValue));
            }
            if (tag.get("tag").equals(fieldFreightAmount)) {
                extractedFreightAmount = (String) tag.get("text");
                log.info("Freight Amount {}", extractedFreightAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldFreightAmount, extractedFreightAmount, enrichedValue));
            }
            if (tag.get("tag").equals(fieldTaxAmount)) {
                extractedTaxAmount = (String) tag.get("text");
                log.info("Tax Amount {}", extractedTaxAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldTaxAmount, extractedTaxAmount, enrichedValue));
            }
            if (tag.get("tag").equals(fieldCreditAmount)) {
                extractedCreditAmount = (String) tag.get("text");
                log.info("Credit Amount {}", extractedCreditAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldCreditAmount, extractedCreditAmount, enrichedValue));
            }
            if (tag.get("tag").equals(fieldTotalAmount)) {
                extractedTotalAmount = (String) tag.get("text");
                log.info("Total Amount {}", extractedTotalAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, fieldTotalAmount, extractedTotalAmount, enrichedValue));
            }

            //Line items
            if (tag.get("tag").equals(feildLinePurchaseOrder)) {
                linePO = (String) tag.get("text");
                String tabNumber = (String) tag.get("tabnumber");
                log.info("Line PO {} : {}", tabNumber, linePO);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, feildLinePurchaseOrder + "." + tabNumber, linePO, enrichedValue));
            }
            if (tag.get("tag").equals(feildLineNo)) {
                lineNo = (String) tag.get("text");
                String tabNumber = (String) tag.get("tabnumber");
                log.info("Line No {} : {}", tabNumber, lineNo);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, feildLineNo + "." + tabNumber, lineNo, enrichedValue));
            }
            if (tag.get("tag").equals(feildLineQuantity)) {
                lineQuantity = (String) tag.get("text");
                String tabNumber = (String) tag.get("tabnumber");
                log.info("Quantity {} : {}", tabNumber, lineQuantity);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, feildLineQuantity + "." + tabNumber, lineQuantity, enrichedValue));
            }
            if (tag.get("tag").equals(feildLineUnitPrice)) {
                lineUnitPrice = (String) tag.get("text");
                String tabNumber = (String) tag.get("tabnumber");
                log.info("Unit Price {} : {}", tabNumber, lineUnitPrice);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, feildLineUnitPrice + "." + tabNumber, lineUnitPrice, enrichedValue));
            }
            if (tag.get("tag").equals(feildLineExtendedAmount)) {
                lineExtendedAmount = (String) tag.get("text");
                String tabNumber = (String) tag.get("tabnumber");
                log.info("Line Extended Amount {} : {}", tabNumber, lineExtendedAmount);
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, feildLineExtendedAmount + "." + tabNumber, lineExtendedAmount, enrichedValue));
            }
        }
        return extractedList;
    }

    public boolean validateVendorSpecificValues(List<SubmissionModel> extractedList, String invoiceUrl, String supplierName) throws SQLException {
        boolean isReviewNeeded = false;

        if (supplierName.equalsIgnoreCase(Constants.ACUSHNET_COMPANY)) {
            isReviewNeeded = validateAcushnet(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.BALL_PRO_INC)) {
            isReviewNeeded = validateBallPro(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.EMBOSSING_PLUS_INC)) {
            isReviewNeeded = validateEmbossing(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.GARYLINE)) {
            isReviewNeeded = validateGaryLine(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.GIACONA_CONTAINER_COMPANY_INC)) {
            isReviewNeeded = validateGiacona(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.W_W_GRAINGER)) {
            isReviewNeeded = validateGrainger(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.GREEN_BAY_PACKAGING_INC)) {
            isReviewNeeded = validateGreenBay(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.KOOZIE_GROUP_LIMITED)) {
            isReviewNeeded = validateKoozie(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.MCMASTER_CARR_SUPPLY)) {
            isReviewNeeded = validateMcMaster(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.PRIDE_MANUFACTURING_CO_LLC)) {
            isReviewNeeded = validatePrideManufacturing(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.TRANS_TEX_LLC)) {
            isReviewNeeded = validateTransTex(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.VERITIV_OPERATING_COMPANY)) {
            isReviewNeeded = validateVeritiv(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.MPD_HOLDINGS_INC)) {
            isReviewNeeded = validateMpdHoldings(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.ULINE)) {
            isReviewNeeded = validateUline(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.COLORING_BOOK_SOLUTIONS)) {
            isReviewNeeded = validatePrimexColor(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.TODDY_GEAR_INC)) {
            isReviewNeeded = validateToddyGear(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.PRIMEX_COLOR_COMPOUNDING_AND_ADDITIVES)) {
            isReviewNeeded = validatePrimexColor(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.SILIPINT_INC)) {
            isReviewNeeded = validateSilipint(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.MOSAICA_GROUP_LLC)) {
            isReviewNeeded = validateMosaica(extractedList, supplierName);
        } else if (supplierName.equalsIgnoreCase(Constants.ST_CLOUD_ENGRAVING)) {
            isReviewNeeded = validateStCloud(extractedList, supplierName);
        }
        return isReviewNeeded;
    }

    public boolean validateAcushnet(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{9})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateBallPro(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateEmbossing(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([A-Za-z])([0-9]{5})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateGaryLine(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateGiacona(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([A-Za-z]{3})([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateGrainger(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{10})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_PO_NUMBER)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateGreenBay(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{8})?([0-9]{6})([-])?([0-9]{2})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateKoozie(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{7})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);
        Pattern lineNoPattern = Pattern.compile(lineNoRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_NO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                    if (fields.getFieldName().contains(Constants.EXT_FIELD_LINE_NO)) {
                        Matcher lineNoMatcher = lineNoPattern.matcher(fields.getEnrichedValue());
                        if (!lineNoMatcher.find()) {
                            log.info("Koozie vendor: line number  not matched");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateMcMaster(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{8})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateMosaica(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateMpdHoldings(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{5})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validatePrideManufacturing(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([A-Za-z]{4})([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validatePrimexColor(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{5})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateSilipint(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([A-Za-z]{3})([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateStCloud(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{6}([A-Za-z]))$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateToddyGear(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{5}([A-Za-z]{2}))$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateTransTex(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{6})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateUline(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{9})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        
        return isReviewNeeded;
    }

    public boolean validateVeritiv(List<SubmissionModel> extractedList, String supplierName) {
        invoiceNumberRegexp = "^([0-9]{11})$";
        Pattern invoiceNumberPattern = Pattern.compile(invoiceNumberRegexp);

        boolean isReviewNeeded = false;

        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                    || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fields.getFieldName().contains(Constants.EXT_FIELD_TAX_AMOUNT)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)
                    || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO) || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                isReviewNeeded = validateCommonFields(fields.getFieldName(), fields.getEnrichedValue(), supplierName);
            }

            if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                if (fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                        Matcher invoiceNumberMatcher = invoiceNumberPattern.matcher(fields.getEnrichedValue());
                        if (!invoiceNumberMatcher.find()) {
                            log.info("Invoice number not matched.");
                            isReviewNeeded = true;
                        }
                    }
                } else {
                    isReviewNeeded = true;
                }
            }
        }
        return isReviewNeeded;
    }

    public boolean validateCommonFields(String fieldName, String fieldValue, String supplier) {
        boolean isReviewNeeded = false;

        Pattern amountRegexPattern = Pattern.compile(amountsRegexp);
        Pattern stateRegexPattern = Pattern.compile(stateRegexp);
        Pattern dateRegexPattern = Pattern.compile(invoiceDateRegexp);
        Pattern poRegexPattern = Pattern.compile(poRegexp);
        Pattern linePoRegexPattern = Pattern.compile(linePoRegexp);

        if (fieldName.equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fieldName.equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT)
                || fieldName.equalsIgnoreCase(Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT) || fieldName.contains(Constants.EXT_FIELD_LINE_UNIT_PRICE)
                || fieldName.contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT) || fieldName.contains(Constants.EXT_FIELD_TAX_AMOUNT)) {
            Matcher amountMatcher = amountRegexPattern.matcher(fieldValue);
            if (!amountMatcher.find()) {
                log.info("Supplier: {}, Field Name: {} not matched, review needed.", supplier, fieldName);
                isReviewNeeded = true;
            }
        }
        if (fieldName.equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_DATE)) {
            Matcher dateMatcher = dateRegexPattern.matcher(fieldValue);
            if (!dateMatcher.find()) {
                log.info("Supplier: {}, Field Name: {} not matched, review needed.", supplier, fieldName);
                isReviewNeeded = true;
            }
        }
        if (fieldName.equalsIgnoreCase(Constants.EXT_FIELD_PO_NUMBER)) {
            Matcher poMatcher = poRegexPattern.matcher(fieldValue);
            if (!poMatcher.find()) {
                log.info("Supplier: {}, Field Name: {} not matched, review needed.", supplier, fieldName);
                isReviewNeeded = true;
            }
        }
        if (fieldName.equalsIgnoreCase(Constants.EXT_FIELD_LINE_PO)) {
            Matcher linePoMatcher = linePoRegexPattern.matcher(fieldValue);
            if (!linePoMatcher.find()) {
                log.info("Supplier: {}, Field Name: {} not matched, review needed.", supplier, fieldName);
                isReviewNeeded = true;
            }
        }

        if (fieldName.equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
            Matcher stateMatcher = stateRegexPattern.matcher(fieldValue);
            if (!stateMatcher.find()) {
                log.info("Supplier: {}, Field Name: {} not matched, review needed.", supplier, fieldName);
                isReviewNeeded = true;
            }
        }
        return isReviewNeeded;
    }
    
    /*
    private boolean checkMandatoryFields(List<SubmissionModel> extractedList){
        LinkedList<String> mandatoryFieldList = new LinkedList<>();
        mandatoryFieldList.add(Constants.EXT_FIELD_PO_NUMBER);
        mandatoryFieldList.add(Constants.EXT_FIELD_INVOICE_DATE);
        mandatoryFieldList.add(Constants.EXT_FIELD_INVOICE_NUMBER);
        mandatoryFieldList.add(Constants.EXT_FIELD_TOTAL_AMOUNT);
        boolean mandatoryFieldMissing = false;

        for(String listElement : mandatoryFieldList){
        	boolean fieldMissing = true;
            for(SubmissionModel fields : extractedList){
                if(fields.getFieldName().equalsIgnoreCase(listElement)){
                	fieldMissing = false;
                    break;
                }
            }
            if(fieldMissing){
            	mandatoryFieldMissing = true;
                log.info("Mandatory field: {} is missing.", listElement);
            }
        }
        return mandatoryFieldMissing;
    }
    */
    
    private boolean checkMandatoryFields(List<SubmissionModel> extractedList) {
        //Line Items
    	String quantityFieldName = Constants.EXT_FIELD_LINE_QUANTITY;
        String unitPriceFieldName = Constants.EXT_FIELD_LINE_UNIT_PRICE;
        String extendedPriceFieldName = Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT;

        String linePOFieldName = Constants.EXT_FIELD_LINE_PO;
        String lineNumberFieldName = Constants.EXT_FIELD_LINE_NO;

        //Mandatory Fields
        String poFieldName = Constants.EXT_FIELD_PO_NUMBER;
        String invoiceNumber = Constants.EXT_FIELD_INVOICE_NUMBER;
        String invoiceDate = Constants.EXT_FIELD_INVOICE_DATE;
        String invoiceAmount = Constants.EXT_FIELD_TOTAL_AMOUNT;
        
        //Other Fields
        String taxFieldName = Constants.EXT_FIELD_TAX_AMOUNT;
        String freightFieldName = Constants.EXT_FIELD_FREIGHT_AMOUNT;

        boolean PoMissing = true;
        boolean invoiceNumberMissing = true;
        boolean invoiceDateMissing = true;
        boolean invoiceAmountMissing = true;

        //Extra fields
        String suppliersUnitPriceCurrencyDiscrepancyRegexp = "";
        String suppliersOnlyFactoryDirectRegexp = "";
        String suppliersOnlyInventoryRegexp = "";
        String suppliersOnlyExpenseRegexp = "";
        String suppliersExpenseAndInventoryRegexp = "";
        String suppliersInventoryAndFactoryRegexp = "";
        String suppliersInventoryAndConsignmentRegexp = "";
        String suppliersExpenseAndInventoryAndFactoryRegexp = "";


        boolean mandatoryFieldMissing = false;
        boolean qtyAndUnitPriceNotMatched = false;
        boolean qtyAndExtendedPriceNotMatched = false;
        boolean calculatedAndInvoiceAmtNotMatched = false;
        boolean linePoAndLineNumberNotMatched = false;
        boolean isCredit = false;

        String supplierFullName = "";

        int quantityCount = 0;
        int unitPriceCount = 0;
        int extendedPriceCount = 0;
        int linePOCount = 0;
        int lineNumberCount = 0;

        double extendedPriceValue = 0;
        double freightPriceValue = 0;
        double taxPriceValue = 0;
        
        double invoiceAmountValue = 0;

        for (SubmissionModel fields : extractedList) {
            if(fields.getFieldName().equalsIgnoreCase(Constants.SUPPLIER_FULL_NAME)) {
            	log.info("Supplier Name: {}", fields.getEnrichedValue());
                supplierFullName = fields.getEnrichedValue();
            }

            if(fields.getFieldName().equalsIgnoreCase(Constants.EXT_IS_CREDIT_INVOICE)){
                if(fields.getEnrichedValue().equalsIgnoreCase("true"))
                    isCredit = true;
                else
                    isCredit = false;
            }

            if(fields.getFieldName().contains(quantityFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()){
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                quantityCount++;
            }

            if(fields.getFieldName().contains(unitPriceFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                unitPriceCount++;
            }

            if(fields.getFieldName().contains(extendedPriceFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                extendedPriceCount++;
                try{
                	DecimalFormat df = new DecimalFormat("0.00");      
                	extendedPriceValue = extendedPriceValue + Double.valueOf(df.format(Double.valueOf(fields.getEnrichedValue())));
                    //extendedPriceValue = extendedPriceValue + Double.valueOf(fields.getEnrichedValue());
                } catch (NumberFormatException ex) {
                    log.info("Invalid Extended Amount extracted.");
                    return true;
                }
            }

            if(fields.getFieldName().contains(linePOFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                linePOCount++;
            }

            if(fields.getFieldName().contains(lineNumberFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                lineNumberCount++;
            }

            if(fields.getFieldName().equalsIgnoreCase(poFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                PoMissing = false;
            }

            if(fields.getFieldName().equalsIgnoreCase(invoiceNumber) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                invoiceNumberMissing = false;
            }
            if(fields.getFieldName().equalsIgnoreCase(invoiceDate) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
                invoiceDateMissing = false;
            }

            if(fields.getFieldName().equalsIgnoreCase(invoiceAmount) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
            	invoiceAmountMissing = false;
            	try{
                	log.info("Validating invoice Amount: {}", fields.getEnrichedValue());
                	DecimalFormat df = new DecimalFormat("0.00");      
                	invoiceAmountValue = Double.valueOf(df.format(Double.valueOf(fields.getEnrichedValue())));
                	//invoiceAmountValue = Double.valueOf(fields.getEnrichedValue());
                } catch (NumberFormatException ex) {
                    log.info("Invalid Amount Extracted");
                    return true;
                }
            }
            
            if(fields.getFieldName().equalsIgnoreCase(invoiceDate) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
            	invoiceDateMissing = false;
            }
            
            if(fields.getFieldName().equalsIgnoreCase(taxFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
            	
            	try{
            		//taxPriceValue = Double.valueOf(fields.getEnrichedValue());
            		DecimalFormat df = new DecimalFormat("0.00");      
            		taxPriceValue = Double.valueOf(df.format(Double.valueOf(fields.getEnrichedValue())));
                } catch (NumberFormatException ex) {
                    log.info("Invalid Tax value Extracted");
                    return true;
                }
            	invoiceDateMissing = false;
            }
            
            if(fields.getFieldName().equalsIgnoreCase(freightFieldName) && fields.getEnrichedValue() != null && !fields.getEnrichedValue().isEmpty()) {
            	log.info("Field: {}, Extracted Value: {}",fields.getFieldName(), fields.getEnrichedValue());
            	try{
            		DecimalFormat df = new DecimalFormat("0.00");      
                	freightPriceValue = Double.valueOf(df.format(Double.valueOf(fields.getEnrichedValue())));
                } catch (NumberFormatException ex) {
                    log.info("Invalid Freight value Extracted");
                    return true;
                }
            	
            	
            	invoiceDateMissing = false;
            }
                
        }


        try {
            //Suppliers having currency issues
            suppliersUnitPriceCurrencyDiscrepancyRegexp = regexRepository.getByName(Constants.SUPPLIERS_UNIT_PRICE_CURRENCY_DISCREPANCY, log);

            //Suppliers having only one Workstream
            suppliersOnlyFactoryDirectRegexp = regexRepository.getByName(Constants.WORKSTREAMS_FACTORY_DIRECT_SUPPLIER_REGEX, log);
            suppliersOnlyInventoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_SUPPLIER_REGEX, log);
            suppliersOnlyExpenseRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_SUPPLIER_REGEX, log);

            //Suppliers having Expense + Inventory
            suppliersExpenseAndInventoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_SUPPLIER_REGEX, log);

            //Suppliers having Inventory + 1
            suppliersInventoryAndFactoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX, log);
            suppliersInventoryAndConsignmentRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_AND_CONSIGNMENT_SUPPLIER_REGEX, log);

            //Suppliers having Expense + Inventory + Factory
            suppliersExpenseAndInventoryAndFactoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX, log);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        log.info("Extracted Tax = {}", taxPriceValue);
        log.info("Extracted Freight = {}", freightPriceValue);
        log.info("Extracted ExtendedAmount total = {}", extendedPriceValue);
        log.info("Extracted Invoice Amount = {}", invoiceAmountValue);
        
        DecimalFormat df = new DecimalFormat("0.00");      
    
        double calculatedValue = Double.valueOf(df.format(extendedPriceValue + taxPriceValue + freightPriceValue));
       
        if(calculatedValue != invoiceAmountValue) {
            log.info("extendedPriceValue + taxPriceValue + freightPriceValue = {}", calculatedValue);
            log.info("Invoice Amount = {}", invoiceAmountValue);
            log.info("Invoice Amount and Calculated amount not matched.");
            calculatedAndInvoiceAmtNotMatched = true;
        }
        if(quantityCount != unitPriceCount){
            log.info("Line item Quantity or Unit Price missing");
            qtyAndUnitPriceNotMatched = true;
        }
        if(quantityCount != extendedPriceCount) {
            log.info("Line item Quantity or Extended price missing");
            qtyAndExtendedPriceNotMatched = true;
        }
        if(linePOCount != lineNumberCount) {
            log.info("Line item Line Number or Line PO missing");
            linePoAndLineNumberNotMatched = true;
        }


        if(supplierFullName.matches(suppliersUnitPriceCurrencyDiscrepancyRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if(supplierFullName.matches(suppliersOnlyFactoryDirectRegexp)) {
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersOnlyInventoryRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersOnlyExpenseRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersExpenseAndInventoryRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersInventoryAndFactoryRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersInventoryAndConsignmentRegexp)){
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        } else if (supplierFullName.matches(suppliersExpenseAndInventoryAndFactoryRegexp)){
            try {
                if(supplierFullName.matches(vendorNamesRepository.getByEmailDomainName(Constants.KOOZIE_GROUP_LIMITED, log))){
                    if(linePoAndLineNumberNotMatched){
                        linePoAndLineNumberNotMatched = true;
                    }

                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            if(qtyAndUnitPriceNotMatched){
                mandatoryFieldMissing = true;
            }
            if(qtyAndExtendedPriceNotMatched) {
                mandatoryFieldMissing = true;
            }
            if(calculatedAndInvoiceAmtNotMatched){
                mandatoryFieldMissing = true;
            }
        }

        if(!isCredit){
            if(PoMissing) {
                log.info("PO Number is missing.");
                mandatoryFieldMissing = true;
            }
        }
        if(invoiceNumberMissing){
            log.info("Invoice Number Missing.");
            mandatoryFieldMissing = true;
        }
        if(invoiceDateMissing){
            log.info("Invoice Date Missing.");
            mandatoryFieldMissing = true;
        }
        if(invoiceAmountMissing){
            log.info("Invoice Amount Missing.");
            mandatoryFieldMissing = true;
        }
        return mandatoryFieldMissing;
    }
}
