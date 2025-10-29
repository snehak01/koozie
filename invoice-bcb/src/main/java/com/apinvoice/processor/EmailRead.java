package com.apinvoice.processor;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.InputModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InputRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.apinvoice.email.DownloadAttachmentMails;
import com.apinvoice.utils.DateUtil;
import com.apinvoice.utils.FunctionsViews;
import com.workfusion.automation.rpa.driver.RobotDriverWrapper;
import com.workfusion.odf2.service.s3.S3Service;
import lombok.Getter;
import org.slf4j.Logger;

import javax.inject.Inject;

import java.util.*;

@Getter
public class EmailRead {

    S3Service s3Service;
    List<InputModel> inputTransactionList;

    @Inject
    public EmailRead(S3Service s3Service) {
        this.s3Service = s3Service;
    }

    public List<InputModel> readEmails(Logger log, RobotDriverWrapper wrapper, DownloadAttachmentMails downloadAttachmentMails, FunctionsViews functionsViews, InputRepository transactionRepository, ConfigRepository configRepository, XpathConfigRepository xpathConfigRepository) throws Exception {
        log.info("Email Processing.");
        String rpaEmailBox = configRepository.getByName(Constants.INVOICE_RPA_EMAIL_BOX, log);
        String sendEMailBox = configRepository.getByName(Constants.INVOICE_REPORT_SEND_FROM_EMAIL_ID, log);
        String downloadAttachmentsPath = configRepository.getByName(Constants.DOWNLOAD_ATTACHMENT_PATH, log); 
        MinioStorage minioStorage = new MinioStorage(s3Service, log);
        DateUtil dateUtil = new DateUtil();
        log.info("Inside EmailRead readEmails ");
        List<DownloadAttachmentMails> emailDetailsList = downloadAttachmentMails.initProcess(rpaEmailBox, sendEMailBox, downloadAttachmentsPath);
        log.info("Moving invoices to minio ");
        inputTransactionList = minioStorage.moveInvoicesToMinio(s3Service, log, wrapper, emailDetailsList, dateUtil);
        transactionRepository.updateTransactionList(inputTransactionList, log);
        downloadAttachmentMails.markAllReadAndMove(rpaEmailBox);
       
        return inputTransactionList;
    }

}