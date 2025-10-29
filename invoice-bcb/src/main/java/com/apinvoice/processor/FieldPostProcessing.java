package com.apinvoice.processor;

import static com.apinvoice.constant.Constants.EXT_FIELD_CREDIT_AMOUNT;
import static com.apinvoice.constant.Constants.EXT_FIELD_FREIGHT_AMOUNT;
import static com.apinvoice.constant.Constants.EXT_FIELD_INVOICE_DATE;
import static com.apinvoice.constant.Constants.EXT_FIELD_LINE_NO;
import static com.apinvoice.constant.Constants.EXT_FIELD_LINE_QUANTITY;
import static com.apinvoice.constant.Constants.EXT_FIELD_LINE_UNIT_PRICE;
import static com.apinvoice.constant.Constants.EXT_FIELD_PO_NUMBER;
import static com.apinvoice.constant.Constants.EXT_FIELD_SHIP_TO_ADDRESS;
import static com.apinvoice.constant.Constants.EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT;
import static com.apinvoice.constant.Constants.EXT_FIELD_TAX_AMOUNT;
import static com.apinvoice.constant.Constants.EXT_FIELD_WORKSTREAM;
import static com.apinvoice.constant.Constants.EXT_IS_CREDIT_INVOICE;
import static com.apinvoice.constant.Constants.GREEN_BAY_PACKAGING_INC;
import static com.apinvoice.constant.Constants.KOOZIE_GROUP_LIMITED;
import static com.apinvoice.constant.Constants.MOSAICA_GROUP_LLC;
import static com.apinvoice.constant.Constants.WORKSTREAM_CONSIGNMENT;
import static com.apinvoice.constant.Constants.WORKSTREAM_EXPENSE_WORKFLOW;
import static com.apinvoice.constant.Constants.WORKSTREAM_FACTORY_DIRECT;
import static com.apinvoice.constant.Constants.WORKSTREAM_INVENTORY;

import java.sql.SQLException;
import java.text.ParseException;
import java.util.List;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InventoryShipToAddressModel;
import com.apinvoice.datastore.dsModel.SubmissionModel;
import com.apinvoice.datastore.dsRepository.InventoryShipToAddressRepository;
import com.apinvoice.datastore.dsRepository.RegexRepository;
import com.apinvoice.utils.DateUtil;

public class FieldPostProcessing {
    private final Logger log;
    private final InventoryShipToAddressRepository inventoryShipToAddressRepository;
    private final RegexRepository regexRepository;
    //supplier having only one workstream invoices
    String supplierHavingOnlyExpenseRegexp = "";
    String supplierHavingOnlyInventoryRegexp = "";
    String supplierHavingOnlyFactoryDirectRegexp = "";
    //supplier having two workstream invoices
    String supplierHavingExpenseAndInventoryRegexp = "";
    String supplierHavingInventoryAndFactoryRegexp = "";
    String supplierHavingInventoryAndConsignmentRegexp = "";
    //supplier having three workstream invoices
    String supplierHavingExpenseAndInventoryAndFactoryRegexp = "";
    boolean isCredit = false;
    double taxAmount = 0.0;
    double freightAmount = 0.0;
    String supplierFullName = "";
    String poNumber = "";
    String koozieLinePo = "";
    String shipToState = "";
    String shipToAddress;
    boolean inventoryAddressMatched = false;
    List<InventoryShipToAddressModel> shipToAddresses;
    private DateUtil dateUtil;


    @Inject
    public FieldPostProcessing(Logger log, InventoryShipToAddressRepository inventoryShipToAddressRepository, RegexRepository regexRepository) {
        this.log = log;
        this.inventoryShipToAddressRepository = inventoryShipToAddressRepository;
        this.regexRepository = regexRepository;
    }

    public List<SubmissionModel> fieldsNormalize(List<SubmissionModel> extractedList, String supplierName, String mlModelTaskId, String submissionUuid) throws ParseException {
        log.info("Field post processing started...");

        for (SubmissionModel fields : extractedList) {
            try {
                if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT) || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_TAX_AMOUNT)
                        || fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT) || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT)
                        || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_FREIGHT_AMOUNT) || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_CREDIT_AMOUNT)
                        || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_UNIT_PRICE) || fields.getFieldName().contains(Constants.EXT_FIELD_LINE_EXTENDED_AMOUNT)) {

                    if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT)) {
                        //check if credit invoice
                        isCredit = checkIfCreditInvoice(fields.getExtractedValue());
                    }

                    //Normalize & update amount values
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String amountValue = normalizeAmounts(supplierName, fields.getFieldName(), fields.getExtractedValue());

                    if (isCredit && fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_TOTAL_AMOUNT)) {
                        // Set -ve amount if credit invoice found.
                        fields.setEnrichedValue("-" + amountValue);
                    } else if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_SHIPPING_AMOUNT) || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT)
                            || fields.getFieldName().equalsIgnoreCase(EXT_FIELD_FREIGHT_AMOUNT)) {
                        try {
                            fields.setEnrichedValue(amountValue);
                            double amountNumericValue = Double.parseDouble(amountValue);
                            freightAmount = freightAmount + amountNumericValue;
                        } catch (NumberFormatException ex) {
                            log.info("Invalid amount value.");
                        }
                    } else if (fields.getFieldName().equalsIgnoreCase(EXT_FIELD_TAX_AMOUNT)) {
                        try {
                            fields.setEnrichedValue(amountValue);
                            taxAmount = Double.parseDouble(amountValue);
                        } catch (NumberFormatException ex) {
                            log.info("Invalid amount value.");
                        }
                    } else {
                        fields.setEnrichedValue(amountValue);
                    }

                } else if (fields.getFieldName().equalsIgnoreCase(Constants.SUPPLIER_FULL_NAME)) {
                    supplierFullName = fields.getEnrichedValue();
                } else if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_INVOICE_NUMBER)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceNumber = normalizeInvoiceNumber(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoiceNumber);
                } else if (fields.getFieldName().equalsIgnoreCase(EXT_FIELD_INVOICE_DATE)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceDate = normalizeInvoiceDate(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoiceDate);
                } else if (fields.getFieldName().equalsIgnoreCase(EXT_FIELD_SHIP_TO_ADDRESS)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceShipToAddress = normalizeShipToAddress(supplierName, fields.getExtractedValue());
                    shipToAddress = invoiceShipToAddress.trim();
                    fields.setEnrichedValue(invoiceShipToAddress);
                } else if (fields.getFieldName().equalsIgnoreCase(Constants.EXT_FIELD_STATE)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceState = normalizeState(supplierName, fields.getExtractedValue());
                    shipToState = invoiceState;
                    fields.setEnrichedValue(invoiceState);
                } else if (fields.getFieldName().equalsIgnoreCase(EXT_FIELD_PO_NUMBER)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoicePo = normalizePoNumber(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoicePo);
                    poNumber = invoicePo;
                } else if (fields.getFieldName().contains(EXT_FIELD_LINE_NO)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceLineNumber = normalizeLineNumber(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoiceLineNumber);
                } else if (fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceLinePo = normalizeLinePo(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoiceLinePo);
                    koozieLinePo = invoiceLinePo;
                } else if (fields.getFieldName().contains(EXT_FIELD_LINE_QUANTITY)) {
                    log.info("Post processing field: {} , extracted value: {} ", fields.getFieldName(), fields.getExtractedValue());
                    String invoiceLineQuantity = normalizeQuantity(supplierName, fields.getExtractedValue());
                    fields.setEnrichedValue(invoiceLineQuantity);
                }
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }

        //Cant add new values in the list while traversing.
        //It will throw java.util.ConcurrentModificationException error
        //Hence adding credit value after loop complete.
        extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_IS_CREDIT_INVOICE, "", String.valueOf(isCredit)));
        log.info("Updated credit in invoice");

        return worktreamIdentification(extractedList, mlModelTaskId, submissionUuid);
    }

    private boolean checkIfCreditInvoice(String str) {
        if ((str != null && !str.isEmpty())) {
            log.info("Checking for credit invoice. Extracted Total Amount: {}", str);
            if ((str.charAt(0) == '(' && str.charAt(str.length() - 1) == ')') || str.charAt(0) == '-'
                    || (str.charAt(0) == '$' && str.charAt(1) == '(' && str.charAt(str.length() - 1) == ')')
                    || (str.charAt(0) == '$' && str.charAt(1) == '-') || (str.charAt(0) == '-' && str.charAt(1) == '$')) {
                log.info("Found Credit Invoice.");
                return true;
            }
        }
        return false;
    }

    private String normalizeAmounts(String supplierName, String fieldName, String extractedAmount) {
        if (extractedAmount != null && !extractedAmount.isEmpty()) {
            log.info("Normalizing Amounts. Field Name: {} , Extracted value: {}", fieldName, extractedAmount);

            if ((extractedAmount.charAt(0) == '(' && extractedAmount.charAt(extractedAmount.length() - 1) == ')')) {
                extractedAmount = extractedAmount.replace("(", "");
                extractedAmount = extractedAmount.replace(")", "");
            }
            if ((extractedAmount.charAt(0) == '$' && extractedAmount.charAt(1) == '(' && extractedAmount.charAt(extractedAmount.length() - 1) == ')')) {
                extractedAmount = extractedAmount.replace("$(", "");
                extractedAmount = extractedAmount.replace(")", "");
            }
            if (extractedAmount.charAt(0) == '$') {
                extractedAmount = extractedAmount.replace("$", "");
            }
            if (extractedAmount.charAt(0) == 'S') {
                extractedAmount = extractedAmount.replace("S", "");
            }
            if (extractedAmount.charAt(0) == '#') {
                extractedAmount = extractedAmount.replace("#", "");
            }
            if ((extractedAmount.charAt(extractedAmount.length() - 1) == 'T') || (extractedAmount.charAt(extractedAmount.length() - 1)) == 't') {
                extractedAmount = extractedAmount.toUpperCase();
                extractedAmount = extractedAmount.replace("T", "");
            }
            if (extractedAmount.matches("([0-9]*)([.])([0-9]*)([ ])?([Tt])")) {
                extractedAmount = extractedAmount.replaceFirst("([ ])([Tt])", "");
            }
            if (extractedAmount.charAt(extractedAmount.length() - 1) == ',') {
                extractedAmount = extractedAmount.replace(",", "");
            }
            if (extractedAmount.contains("_")) {
                extractedAmount = extractedAmount.replace("_", "0");
            }

            if (extractedAmount.contains("-")) {
                extractedAmount = extractedAmount.replace("-", "");
            }
            extractedAmount = extractedAmount.replaceAll(",", "");

            if (supplierName.equalsIgnoreCase(GREEN_BAY_PACKAGING_INC) && (fieldName.contains(EXT_FIELD_LINE_UNIT_PRICE))
                    && extractedAmount.matches("^([0-9]*)([0-9]*)([.])([0]{2})$")) {
                extractedAmount = extractedAmount.replaceFirst("([.])([0]{2})", "");

                StringBuilder sb = new StringBuilder(extractedAmount);
                sb.insert(extractedAmount.length() - 3, '.');
                extractedAmount = sb.toString();
            }
            extractedAmount = extractedAmount.trim();

            try {
                // Normalize .12 values to 0.12
                double doubleValue = Double.parseDouble(extractedAmount);
                extractedAmount = String.valueOf(doubleValue);
            } catch (NumberFormatException ex) {
                log.info("Invalid amount value.");
            }
            log.info("{} Value post processing: {}", fieldName, extractedAmount);
            return extractedAmount;
        }
        return extractedAmount;
    }

    private String normalizeInvoiceNumber(String supplier, String invoiceNumber) {
        if (invoiceNumber != null && !invoiceNumber.isEmpty()) {
            log.info("Normalizing Invoice Number. Extracted Invoice Number: {}", invoiceNumber);
            invoiceNumber = invoiceNumber.replace("#", "");
            
            if ((supplier.equalsIgnoreCase(MOSAICA_GROUP_LLC) && (invoiceNumber.charAt(invoiceNumber.length() - 2) == '-'))) {
                invoiceNumber = invoiceNumber.replaceFirst("-[A-Za-z]", "");
            } else {
                invoiceNumber = invoiceNumber.replace("-", "");
                invoiceNumber = invoiceNumber.replace("#", "");
            }
        }
        return invoiceNumber;
    }

    private String normalizeInvoiceDate(String supplier, String invoiceDate) throws ParseException {
        dateUtil = new DateUtil();
        if (invoiceDate != null && !invoiceDate.isEmpty()) {
            log.info("Normalizing Invoice Date. Extracted Invoice Date: {}", invoiceDate);
            invoiceDate = invoiceDate.replaceAll("/", "-");
            if (supplier.equalsIgnoreCase(KOOZIE_GROUP_LIMITED)) {
                return invoiceDate;
            } else {
                return dateUtil.extractedDateNormalize(invoiceDate, log);
            }
        }
        return invoiceDate;
    }

    private String normalizePoNumber(String supplier, String poNumber) {
        if (poNumber != null && !poNumber.isEmpty()) {
            log.info("Normalizing PO Number. Extracted PO Number: {}", poNumber);
            if (poNumber.contains("-SPEC")) {
                return poNumber.replace("-SPEC", "");
            }
            if (poNumber.contains("-")) {
                return poNumber.replace("-", "");
            }
            if (poNumber.contains("#")) {
                return poNumber.replace("#", "");
            }
            if (poNumber.matches("[0-9]{7}[-][0-9]")) {
                //remove index number in the line PO ex: 7203754-1 Replace to 7203754
                poNumber = poNumber.replaceFirst("-[0-9]", "");
            }
            if (poNumber.matches("[0-9]{7}[A-Za-z]{3}[0-9][-]")) {
                //remove last characters in the line PO ex: 7202517REV1- Replace to 7202517
                poNumber = poNumber.replaceFirst("[A-Za-z]{3}[0-9][-]", "");
            }
            if (poNumber.contains("_")) {
                poNumber = poNumber.replaceAll("_", "");
            }
            if (poNumber.matches("^(PO)?([:])?([0-9]{7})([-])(RMA)")) {
                poNumber = poNumber.replaceAll("PO:", "");
                poNumber = poNumber.replaceAll("-RMA", "");
            }
        }
        return poNumber;
    }

    private String normalizeState(String supplier, String state) {
        if (state != null && !state.isEmpty()) {
            log.info("Normalizing State. Extracted State: {}", state);
            if (state.length() == 3 && state.charAt(2) == ',') {
                return state.replace(",", "");
            } else if (state.length() > 3 && state.charAt(state.length() - 3) == ',') {
                return state.charAt(state.length() - 2) + "" + state.charAt(state.length() - 1);
            } else if (state.length() == 3 && state.charAt(0) == ',') {
                return state.replace(",", "");
            } else {
                return state;
            }
        } else {
            return state;
        }
    }

    private String normalizeLinePo(String supplier, String linePoNumber) {
        if (linePoNumber != null && !linePoNumber.isEmpty()) {
            log.info("Normalizing Line PO. Extracted Line PO: {}", linePoNumber);

            if (linePoNumber.matches("(PO)(:)([0-9]{7})")) {
                // remove "PO:" from line PO ex: PO:7215278 replace to 7215278
                linePoNumber = linePoNumber.replaceFirst("(PO)(:)", "");
            }
            if (linePoNumber.matches("[0-9]{7}([-])([0-9]*)")) {
                //remove index number in the line PO ex: 7203754-1 Replace to 7203754
                linePoNumber = linePoNumber.replaceFirst("([-])([0-9]*)", "");
            }
            if (linePoNumber.matches("[0-9]{7}[A-Za-z]{3}[0-9][-]")) {
                //remove last characters in the line PO ex: 7202517REV1- Replace to 7202517
                linePoNumber = linePoNumber.replaceFirst("[A-Za-z]{3}[0-9][-]", "");
            }
            
            if (linePoNumber.contains("_")) {
                linePoNumber = linePoNumber.replaceAll("_", "");
            }
            if (linePoNumber.matches("^([0-9]{7})([-])(RMA)")) {
                linePoNumber = linePoNumber.replaceAll("-RMA", "");
            }
        }
        return linePoNumber;
    }

    
    private String normalizeQuantity(String supplier, String quantity) {
        if (quantity.matches("[0-9,.]*")) { // Allow digits, commas, and periods
            quantity = quantity.replaceAll(",", "");
            try {
                double doubleQuantity = Double.parseDouble(quantity);
                int intQuantity = (int) doubleQuantity;
                quantity = String.valueOf(intQuantity);
            } catch (NumberFormatException e) {
                throw new RuntimeException(e);
            }
        }

        if (quantity.matches("([-])([0-9]*)")) {
            quantity = quantity.replace("-", "");
        }
        return quantity;
    }
        
    private String normalizeLineNumber(String supplier, String lineNumber) {
        log.info("Normalizing Line Number. Extracted Line Number: {}", lineNumber);
        if (lineNumber.matches("^(SO)?(:)?([0-9]*)?( )?([L])?([:])?([0-9])?([0-9])$")) {
            lineNumber = lineNumber.replaceAll("^(SO)?(:)?([0-9]*)?( )?([L])?([:])?", "");
        }
        return lineNumber;
    }

    private String normalizeShipToAddress(String supplier, String address) {
        log.info("Normalizing Ship to address. Extracted address: {}", address);
        if (address.contains("|_")) {
            address = address.replaceAll("|_", "");
        }
        if (address.contains("^")) {
            address = address.replaceAll("\\^", "");
        }
        return address.trim();
    }

    private List<SubmissionModel> worktreamIdentification(List<SubmissionModel> extractedList, String mlModelTaskId, String submissionUuid) {
        log.info("Identifying invoice workstream for supplier: {}", supplierFullName);
        boolean isTotalFreightAdded = false;
        boolean isGreenBaySupplier = false;
        boolean isKoozieSupplier = false;
       
        for (SubmissionModel fields : extractedList) {
            if (fields.getFieldName().equalsIgnoreCase(EXT_FIELD_FREIGHT_AMOUNT)) {
                fields.setEnrichedValue(String.valueOf(freightAmount));
                isTotalFreightAdded = true;
            }
            if (fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO) && supplierFullName.matches("(\\bGREEN BAY PACKAGING INC\\b)") && !isGreenBaySupplier) {
                poNumber = fields.getEnrichedValue();
                isGreenBaySupplier = true;
            }
            if (fields.getFieldName().contains(Constants.EXT_FIELD_LINE_PO) && supplierFullName.matches("(\\bKOOZIE GROUP LIMITED\\b)") && !isKoozieSupplier) {
                poNumber = fields.getEnrichedValue();
                isKoozieSupplier = true;
            }
        }

        if (!isTotalFreightAdded) {
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, Constants.EXT_FIELD_FREIGHT_AMOUNT, "", String.valueOf(freightAmount)));
        }
        if (isGreenBaySupplier) {
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_PO_NUMBER, "", poNumber));
        }
        if (isKoozieSupplier) {
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_PO_NUMBER, "", poNumber));
        }

        try {
            //supplier having one workstream invoice
            supplierHavingOnlyExpenseRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_SUPPLIER_REGEX, log);
            supplierHavingOnlyInventoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_SUPPLIER_REGEX, log);
            supplierHavingOnlyFactoryDirectRegexp = regexRepository.getByName(Constants.WORKSTREAMS_FACTORY_DIRECT_SUPPLIER_REGEX, log);

            //supplier having two workstream invoices
            supplierHavingExpenseAndInventoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_SUPPLIER_REGEX, log);
            supplierHavingInventoryAndConsignmentRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_AND_CONSIGNMENT_SUPPLIER_REGEX, log);
            supplierHavingInventoryAndFactoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX, log);

            //supplier having three workstream invoices
            supplierHavingExpenseAndInventoryAndFactoryRegexp = regexRepository.getByName(Constants.WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX, log);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        try {
            shipToAddresses = inventoryShipToAddressRepository.getAddressByState(shipToState, log);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        for (InventoryShipToAddressModel fields : shipToAddresses) {
            if (fields.getShipToAddress().equalsIgnoreCase(shipToAddress)) {
                inventoryAddressMatched = true;
                break;
            }
        }     

        if (supplierFullName.matches(supplierHavingOnlyExpenseRegexp)) {
            log.info("This supplier have only Expense Workflow WS");
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_EXPENSE_WORKFLOW));
        } else if (supplierFullName.matches(supplierHavingOnlyInventoryRegexp)) {
            log.info("This supplier have only Inventory WS");
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_INVENTORY));
        } else if (supplierFullName.matches(supplierHavingOnlyFactoryDirectRegexp)) {
            log.info("This supplier have only Factory Direct WS");
            extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_FACTORY_DIRECT));
        } else if (supplierFullName.matches(supplierHavingExpenseAndInventoryRegexp)) {
            log.info("This supplier have two Expense Workflow and Inventory WS");
            if ((poNumber.matches("^([4])([0-9]{6})$"))) {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_EXPENSE_WORKFLOW));
            } else {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_INVENTORY));
            }
        } else if (supplierFullName.matches(supplierHavingInventoryAndConsignmentRegexp)) {
            log.info("This supplier have two Inventory and Consignment WS");
            if (inventoryAddressMatched) {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_INVENTORY));
            } else {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_CONSIGNMENT));
            }
        } else if (supplierFullName.matches(supplierHavingInventoryAndFactoryRegexp)) {
            log.info("This supplier have two Inventory and Factory Direct WS");
            if (inventoryAddressMatched) {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_INVENTORY));
            } else {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_FACTORY_DIRECT));
            }
        } else if (supplierFullName.matches(supplierHavingExpenseAndInventoryAndFactoryRegexp)) {
            log.info("This supplier have three Expense Workflow, Inventory and Factory Direct WS");
            if ((koozieLinePo.matches("^([4])([0-9]{6})$"))) {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_EXPENSE_WORKFLOW));
            } else if (inventoryAddressMatched) {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_INVENTORY));
            } else {
                extractedList.add(new SubmissionModel(mlModelTaskId, submissionUuid, EXT_FIELD_WORKSTREAM, "", WORKSTREAM_FACTORY_DIRECT));
            }
        }
     

        return extractedList;
    }
    
}