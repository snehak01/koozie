package com.apinvoice.constant;

public class Constants {

    /* --------------------- Datastore Names ---------------------- */
    public static final String CONFIG_DS = "bp_config";
    public static final String XPATH_CONFIG_DS = "xpath_bp_config";
    public static final String INPUT_DS = "bp_input";
    public static final String TRANSACTION_DS = "bp_transaction";
    public static final String SUBMISSION_DS = "bp_submission";
    public static final String INVOICE_REPORT_DS = "bp_invoice_report";
    public static final String EMAIL_ID_DS = "bp_email_id";
    public static final String SUPPLIER_NAME_DS = "bp_supplier_names";
    public static final String REGEX_PATTERN_DS = "bp_regex_pattern";
    public static final String STATE_TAX_CODE_DS = "bp_state_tax_code";
    public static final String INVENTORY_SHIP_TO_ADDRESS_DS = "bp_inventory_ship_to_address";
    public static final String XPATH_DS = "bp_xpath";


    /* --------------------- Datastore Column Names ---------------------- */
    public static final String UUID = "submission_uuid";
    public static final String NAME = "name";
    public static final String KEY = "key";
    public static final String VALUE = "value";
    public static final String INPUT_DATE = "input_date";
    public static final String INPUT_UUID = "uuid";
    public static final String INPUT_DS_TRANSACTION_UUID = "transaction_uuid";
    public static final String SUBMISSION_DS_TRANSACTION_UUID = "uuid";
    public static final String SUBMISSION_UUID = "submission_uuid";

    public static final String RECEIVED_DATE = "date";
    public static final String BATCH = "batch";
    public static final String SUPPLIER_NAME = "supplier_name";
    public static final String EMAIL_SUBJECT = "email_subject";
    public static final String ATTACHED_FILE_NAME = "attached_file_name";
    public static final String INVOICE_S3_MINIO_URL = "minio_url";
    public static final String STATUS = "status";
    public static final String FIELD_NAME = "field_name";
    public static final String EXTRACTED_VALUE = "extracted_value";
    public static final String ENRICHED_VALUE = "enriched_value";
    public static final String EMAIL_ID = "email_id";
    public static final String REPORT_SUPPLIER_NAME = "supplier_name";
    public static final String REPORT_INVOICE_NUMBER = "invoice_number";
    public static final String INVOICE_DATE = "invoice_date";
    public static final String INVOICE_SUBMITTED_DATE = "invoice_submitted_date";
    public static final String YEAR_AND_WEEK = "year_and_week";
    public static final String REGEX_NAME = "regex_name";
    public static final String REGEXP = "regexp";
    public static final String SUPPLIER_EMAIL_DOMAIN = "supplier_email_domain";
    public static final String SUPPLIER_FULL_NAME = "supplier_full_name";
    public static final String SUPPLIER_NUMBER = "supplier_number";
    public static final String SUPPLIER_SITE = "supplier_site";
    public static final String EXCEPTION_REASON = "exception_reason";

    public static final String TAX_STATE = "tax_state";
    public static final String TAX_CODE = "tax_code";
    public static final String SHIP_TO_STATE = "ship_to_state";
    public static final String SHIP_TO_ADDRESS = "ship_to_address";
    public static final String NODE = "node";


    /* ----------------------------- Configs DS field names ----------------------------- */
    public static final String INVOICE_PROD_ONE_LOGIN_URL = "prod_one_login_url";
    public static final String INVOICE_NON_PROD_ONE_LOGIN_URL = "non_prod_one_login_url";
    public static final String INVOICE_ONE_LOGIN_USER_NAME = "invoice_one_login_username";
    public static final String INVOICE_ONE_LOGIN_PASSWORD = "invoice_one_login_password";

    public static final String INVOICE_RPA_EMAIL_BOX = "invoice_rpa_email_box";
    public static final String INVOICE_SEND_EMAIL_BOX = "invoice_send_email_box";
    public static final String INVOICE_REPORT_SEND_TO_EMAIL_ID = "invoice_report_send_to_email_box";
    public static final String INVOICE_REPORT_SEND_FROM_EMAIL_ID = "invoice_report_send_from_email_box";
    public static final String INVOICE_REPORT_SEND_FROM_EMAIL_PASSWORD = "invoice_report_send_from_email_password";

    public static final String INVOICE_SEND_EMAIL_NOTIFICATION_TO = "invoice_email_notification_send_to_email_list";

    public static final String DOWNLOAD_ATTACHMENT_PATH = "download_attachment_path";

    public static final String IS_PROD = "is_prod";
    public static final String IS_UAT = "is_uat";
    public static final String CHROME = "chrome";
    public static final String TAX_REGIME_CODE = "tax_regime_code";
    
    public static final String TAX_SLEEP_WAIT ="tax_sleep_wait";// 180000
    public static final String SCREEN_APPEAR_WAIT ="screen_appear_wait"; //20000
    public static final String FIND_ALL_RECORDS_WAIT ="find_all_records_wait"; //10000
    public static final String RETRY_ELEMENT ="retry_element"; //10
    public static final String TAX_FREIGHT_AND_UPLOAD ="tax_freight_and_upload"; //10
    public static final String DISTRIBUTION_ACCOUNT ="distribution_account"; //10
    
    public static final String NO_OF_NODES ="no_of_nodes"; //3
    public static final String NODES_SYSTEM_NAMES ="nodes_system_names"; 
    
	public static final String ONE_LOGIN_CREDS = "invoice_one_login_app_alias";
    
    
    
    


    /* ---------------------------- Constants ---------------------------- */
    public static final String S3_BUCKET = "koozie-group"; //Bucket Invoice to store invoices
    public static final String S3_INVOICE_FOLDER = "invoices";
    public static final String STATUS_MOVED_TO_MINIO = "moved_to_minio_storage";
    public static final String STATUS_EXTRACTION_IN_PROGRESS = "extraction_in_progress";
    public static final String STATUS_EXTRACTION_COMPLETED = "extraction_completed";
    public static final String STATUS_SUBMISSION_IN_PROGRESS = "submission_in_progress";
    public static final String STATUS_SUBMISSION_COMPLETED = "submission_completed";
    
    public static final String REPORT_STATUS_ON_HOLD = "on_hold";
    public static final String REPORT_STATUS_SUCCESSFULLY_SUBMITTED = "successfully_submitted";
    public static final String REPORT_STATUS_INVOICE_ALREADY_EXIST = "invoice_already_exist";
    public static final String REPORT_STATUS_TRANSACTION_FAILED = "transaction_failed";

    /* ------------------------------- Extractable Fields ----------------------------- */
    public static final String EXT_FIELD_INVOICE_NUMBER = "invoice_number";
    public static final String EXT_FIELD_INVOICE_DATE = "invoice_date";
    public static final String EXT_FIELD_SHIP_TO_ADDRESS = "ship_to_address";
    public static final String EXT_FIELD_STATE = "state";
    public static final String EXT_FIELD_PO_NUMBER = "po_number";
    public static final String EXT_FIELD_TOTAL_AMOUNT = "total_amount";
    public static final String EXT_FIELD_TAX_AMOUNT = "tax_amount";
    public static final String EXT_FIELD_SHIPPING_AMOUNT = "shipping_amount";
    public static final String EXT_FIELD_STAND_PARCEL_SHIPPING_AMOUNT = "stand_parcel_shipping";
    public static final String EXT_FIELD_FREIGHT_AMOUNT = "freight_amount";
    public static final String EXT_FIELD_CREDIT_AMOUNT = "credit_amount";

    //Line Items
    public static final String EXT_FIELD_LINE_QUANTITY = "quantity";
    public static final String EXT_FIELD_ITEM_DESCRIPTION = "item_description";
    public static final String EXT_FIELD_LINE_UNIT_PRICE = "unit_price";
    public static final String EXT_FIELD_LINE_EXTENDED_AMOUNT = "extended_amount";
    public static final String EXT_FIELD_LINE_PO = "line_po";
    public static final String EXT_FIELD_LINE_NO = "line_no";

    //Based on extracted values, set below fields in SUBMISSION DS
    public static final String EXT_FIELD_WORKSTREAM = "workstream";
    public static final String EXT_IS_CREDIT_INVOICE = "is_credit_invoice";

    /* ------------------------------- Vendor Names ----------------------------- */

    public static final String KOOZIE_GROUP_LIMITED = "KOOZIEGROUP";
    public static final String PRIDE_MANUFACTURING_CO_LLC = "PRIDESPORTS";
    public static final String TRANS_TEX_LLC = "NOTIFICATION.INTUIT";
    public static final String GIACONA_CONTAINER_COMPANY_INC = "GIACONA";
    public static final String ACUSHNET_COMPANY = "BILLTRUST";
    public static final String W_W_GRAINGER = "GRAINGER";
    public static final String GARYLINE = "GARYLINE";
    public static final String VERITIV_OPERATING_COMPANY = "VERITIVCORP";
    public static final String MPD_HOLDINGS_INC = "MPDHOLDINGS";
    public static final String MCMASTER_CARR_SUPPLY = "MCMASTER";
    public static final String BALL_PRO_INC = "BALLPRO";
    public static final String ULINE = "ULINE";
    public static final String COLORING_BOOK_SOLUTIONS = "COLORINGBOOKSOLUTIONS";
    public static final String GREEN_BAY_PACKAGING_INC = "GBP";
    public static final String TODDY_GEAR_INC = "TODDYGEAR";
    public static final String PRIMEX_COLOR_COMPOUNDING_AND_ADDITIVES = "PRIMEXPLASTICS";
    public static final String MOSAICA_GROUP_LLC = "PRINTMOSAICA";
    public static final String EMBOSSING_PLUS_INC = "EMBOSSPLUS";
    public static final String SILIPINT_INC = "SILIPINT";
    public static final String ST_CLOUD_ENGRAVING = "KENNINGOUTSOURCE";

    public static final String WORKSTREAM_EXPENSE_WORKFLOW = "EXPENSE WORKFLOW";
    public static final String WORKSTREAM_INVENTORY = "INVENTORY";
    public static final String WORKSTREAM_FACTORY_DIRECT = "FACTORY DIRECT";
    public static final String WORKSTREAM_CONSIGNMENT = "CONSIGNMENT";

    /* ------------------------------- Regex pattern name ----------------------------- */
    public static final String WORKSTREAMS_EXPENSE_WORKFLOW_SUPPLIER_REGEX = "WORKSTREAMS_EXPENSE_WORKFLOW_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_INVENTORY_SUPPLIER_REGEX = "WORKSTREAMS_INVENTORY_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_FACTORY_DIRECT_SUPPLIER_REGEX = "WORKSTREAMS_FACTORY_DIRECT_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_SUPPLIER_REGEX = "WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_INVENTORY_AND_CONSIGNMENT_SUPPLIER_REGEX = "WORKSTREAMS_INVENTORY_AND_CONSIGNMENT_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX = "WORKSTREAMS_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX";
    public static final String WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX = "WORKSTREAMS_EXPENSE_WORKFLOW_AND_INVENTORY_AND_FACTORY_DIRECT_SUPPLIER_REGEX";
    public static final String SUPPLIERS_UNIT_PRICE_CURRENCY_DISCREPANCY = "SUPPLIERS_UNIT_PRICE_CURRENCY_DISCREPANCY";

    /* ---------------------------- Selectors ---------------------------- */
    public static final String TITLE_NEW_CHROME = "New Tab - Google Chrome";
    public static final String TITLE_ONE_LOGIN = "OneLogin - Google Chrome";
    public static final String TITLE_ORACLE_HOME_PAGE = "Oracle Applications Home Page - Google Chrome";
    public static final String TITLE_NON_PROD_WARNING_PAGE = "Form is not secure - Google Chrome";

    public static final String ONE_LOGIN_SKIP_PAGE = "[NAME: OneLogin; TEXT:(?i)(Add OneLogin extension skip)]";

    //* ------------------------------------- EBS & OneLogin----------------------------------------*//*
    public static final String EBS_PROD = "EBS Prod"; // Prod OneLogin portal EBS Prod option
    public static final String EBS_DEV1 = "EBS Dev1";
    public static final String EBS_TRAINING = "EBS Training";

    public static final String EBS_FOLDER = "ebs_folder";
    
    //* ------------------------------------- Xpath DS Fields----------------------------------------*//*
    public static final String XPATH_FIELD = "field_name";
    public static final String XPATH = "xpath";
    
    
    //*--------------------------------------Xpath Key Constants----------------------------------------*//*
    
    public static final String RPA_CLICK_DRAFTS = "draft_xpath";
    public static final String ENABLE_MACROS = "enable_micro_xpath";
    public static final String OUTLOOK_SECURITY_NOTICE = "outlook_security_notice_window_xpath";
    public static final String OUTLOOK_LOADING = "outlook_loading_xpath";
    public static final String EMAIL_SUBJECT_XPATH = "email_subject_xpath";
    public static final String SUPPIER_NAME_XPATH = "supplier_name_xapth";
    public static final String TOTAL_ATTACHEMENTS_XPATH = "total_attachments_xpath";
    public static final String TOTAL_ATTACHEMENTS_SAVE_WINDOW_XPATH = "total_attachments_save_window_xpath";
    public static final String OUTLOOK_WINDOW_TITLE = "outlook_window_title";
    public final static String ONE_LOGIN_TITLE = "one_login_title";
    public final static String SKIP_BUTTON_XPATH = "skip_button_xpath";
	public final static String SEARCH_TEXTBOX_XPATH = "search_textbox_xpath";
	public final static String EBS_JAVA_XPATH = "ebs_java_xpath";
	public final static String SEARCH_TITLE ="search_title";
	public final static String GOOGLE_URL ="google_url";
	public final static String CLEAR_BROWSE_DATA_URL = "clear_browse_data";
	public final static String ONE_LOGIN_USERNAME_XPATH ="one_login_username_xpath";
	public final static String ONE_LOGIN_PASSWORD_XPATH ="one_login_password_xpath";
	public final static String ONE_LOGIN_BROWER_XPATH = "one_login_browser_xpath";
	public final static String ONE_LOGIN_SKIP_XPATH = "one_login_skip_xpath";
	public final static String EBS_SEARCH_INPUT_XPATH = "ebs_search_input_xpath";
	public final static String EBS_PROD_XPATH = "ebs_prod_xpath";
	public final static String EBS_AP_MANAGER_XPATH ="ebs_ap_manager_xpath";
	public final static String EBS_TRAINING_XPATH ="ebs_training_xpath";
	public final static String EBS_DEV1_XPATH ="ebs_dev1_xpath";
	public final static String PROCEED_BUTTON_XPATH = "procced_button_xpath";
	public final static String EBS_INVOICES_XPATH = "ebs_invoices_xpath";
	public final static String EBS_ENTRY_XPATH ="ebs_entry_xpath";
	
	public final static String EBS_INVOICE_BATCHES_XPATH="ebs_invoice_batches_xpath";
	public final static String EBS_LAUNCHER_DOWNLOAD_WINDOW="ebs_launcher_window";
	public final static String CHROME_DOWNLOAD_WINDOW = "chrome_download_window";
	public final static String SCROLL_DOWM_XPATH = "scroll_down_xpath";
	public final static String JAVA_UPDATE_WINDOW = "java_update_window";
	public final static String LATER_BUTTON_XPATH ="later_button_xpath";
	public final static String SECURITY_WINDOW_XPATH ="security_window_xpath";
	public final static String CHECK_BOX_XPATH = "check_box_xpath";
	public final static String RUN_BUTTON_XPATH ="run_button_xpath";
	public static final String TEXT_NOTE_XPATH = "text_note_xpath";
	public static final String INVOICES_BATCHES_SCREEN = "invoces_batches_screen";
	public static final String TEXT_ERROR_XPATH = "text_error_xpath";
	public static final String TEXT_FIELD_XPATH = "text_feild_xpath";
	public static final String FIND_RECEIPTS_XPATH = "find_receipnts_xpath";
	public static final String TEXT_CAUTION_XPATH = "text_caution_xpath";
	
	public static final String TEXT_QUERY_NO_RECORDS_XPATH = "text_query_no_recods_xpath";
	public static final String TEXT_DECISION_XPATH = "text_decision_xpath";
	
	public static final String TEXT_MATCH_TO_RECEIPTS_XPATH = "text_match_to_receipts_xpath";
	public static final String TEXT_FORMS_XPATH = "text_forms_xpath";
	public static final String INVOICE_WORKBENCH_XPATH = "invoice_workbench_xpath";
	public static final String FILE_UPLOAD_XPATH = "file_upload_xpath";
	public static final String CLOSE_FORM_XPATH = "close_form_xpath";
	public static final String UPLOAD_PAGE_XPATH = "upload_page_xpath";	
	public static final String TEXT_OVERBILL_XPATH = "text_overbill_xpath";
	public static final String TEXT_CLOSE_XPATH = "text_close_xpath";
	public static final String TEXT_NO_CHANGES_TO_SAVE_XPATH = "text_no_changes_to_save";
	public static final String TEXT_LAST_RECORDS_XPATH ="text_last_record_xpath";
	public static final String TEXT_WANT_TO_SAVE_XPATH = "text_want_to_save_xpath";
	
	public static final String GENERAL_TAB_COORDINATES = "general_tab_coordinates";
	public static final String LINES_TAB_COORDINATES = "lines_tab_coordinates";
	public static final String PO_COLUMN_COORDINATES = "po_column_coordinates";
	public static final String HOLD_TAB_COORDINATES = "hold_tab_coordinates";
	public static final String PRESS_DOWN_COORDINATES = "press_down_coordinates";
	public static final String LINE_TOTAL_AMOUNT_COORDINATES = "line_total_amount_coordinates";
	public static final String INVOICE_AMOUNT_COORDINATES = "invoice_amount_coordinates";
	public static final String QTY_VALUE_COORDINATES = "qty_value_coordinates";
	public static final String PO_COLUMN_Y_COORDINATES = "po_column_y_oordinates";
	public static final String REASON_LIST_COORDINATES = "reason_list_coordinates";
	public static final String PURCHASE_ORDER_COORDINATES = "purchase_order_coordinates";
	public static final String ORACLE_APPLICATION_TITLE = "oracle_application_title";
	public static final String CHROME_WINDOW = "chrome_window";
	
	public static final String KOOZIE_UNIT_PRICE_COORDINATES = "koozie_unit_price_coordinates";
	
	public static final String S3_EXCEPTION_SCREENSHOT_FOLDER= "exception_screenshots";
	public static final String ERROR_SCRENSHOT = "error_screenshot";
	public static final String ENABLE_MICRO_XPATH = "enable_micro_xpath";
	
	public static final String INVOICE_REPORT_SEND_SUBJECT = "invoice_report_send_subject";
    public static final String INVOICE_REPORT_SEND_EMAIL_BODY = "invoice_report_send_email_body";
    public static final String KOOZIE_MAIL_SMTP_HOST = "koozie_mail_smtp_host";
	public static final String OUTLOOK_WINDOW_XPATH = "outlook_window";
}


