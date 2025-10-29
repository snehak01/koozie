package com.apinvoice.processor;
 
import com.apinvoice.datastore.dsModel.InvoiceReportModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.InvoiceReportRepository;
import com.apinvoice.utils.DateUtil;
import com.workfusion.odf2.service.s3.S3Service;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
 
import javax.activation.DataHandler;
import javax.activation.DataSource;
import javax.activation.FileDataSource;
import javax.inject.Inject;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.text.ParseException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
 
import static com.apinvoice.constant.Constants.*;
import static com.apinvoice.constant.Constants.INVOICE_REPORT_SEND_FROM_EMAIL_ID;
import static com.apinvoice.constant.Constants.INVOICE_REPORT_SEND_FROM_EMAIL_PASSWORD;
import static com.apinvoice.constant.Constants.INVOICE_SEND_EMAIL_NOTIFICATION_TO;
 
public class SendReport {
 
    private final ConfigRepository configRepository;
    private final InvoiceReportRepository invoiceReportRepository;
    private DateUtil dateUtil;
    private final Logger log;
    MinioStorage minioStorage;
    S3Service s3Service;
    //private FileManipulation fileManipulation;
 
    @Inject
    public SendReport(S3Service s3Service, MinioStorage minioStorage, ConfigRepository configRepository, InvoiceReportRepository invoiceReportRepository, DateUtil dateUtil, Logger log) {
        this.s3Service = s3Service;
        this.configRepository = configRepository;
        this.invoiceReportRepository = invoiceReportRepository;
        this.dateUtil = dateUtil;
        this.log = log;
    }
 
    public void sendEmailNotification(String subject, String errorMessage) throws MessagingException, SQLException {
        log.info("Sending email notification");
        String username = configRepository.getByName(INVOICE_REPORT_SEND_FROM_EMAIL_ID, log);
        String password = configRepository.getByName(INVOICE_REPORT_SEND_FROM_EMAIL_PASSWORD, log);
        String sendToList = configRepository.getByName(INVOICE_SEND_EMAIL_NOTIFICATION_TO, log);
        String emailBody = "Error details\n"+errorMessage;
        String koozieMailSmtpHost = configRepository.getByName(KOOZIE_MAIL_SMTP_HOST, log);
 
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", koozieMailSmtpHost);
        props.put("mail.smtp.port", "25");
        props.put("mail.smtp.connectiontimeout", "10000"); // 10 seconds
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        props.put("mail.smtp.ssl.trust", koozieMailSmtpHost);
        log.info("Sending Email 2");
        Session session = Session.getInstance(props,
                new Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(username, password);
                    }
                });
        System.setProperty("javax.net.debug", "ssl");
        session.setDebug(true);
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO,
                    InternetAddress.parse(sendToList));
            message.setSubject(subject);
            message.setText(emailBody);
            Transport.send(message);
            log.info("Notification email sent successfully.");
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
    }
 
    public void sendDailyReport() throws MessagingException, SQLException {
        log.info("Sending Report");
        String username = configRepository.getByName(INVOICE_REPORT_SEND_FROM_EMAIL_ID, log);
        String password = configRepository.getByName(INVOICE_REPORT_SEND_FROM_EMAIL_PASSWORD, log);
        String sendToList = configRepository.getByName(INVOICE_REPORT_SEND_TO_EMAIL_ID, log);
        String subject = configRepository.getByName(INVOICE_REPORT_SEND_SUBJECT, log);
        String emailBody = configRepository.getByName(INVOICE_REPORT_SEND_EMAIL_BODY, log);
        String koozieMailSmtpHost = configRepository.getByName(KOOZIE_MAIL_SMTP_HOST, log);
 
        String preparedReportPath = "";
        try {
            preparedReportPath = prepareReport();
            log.info("Report Path: {}", preparedReportPath);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
 
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", koozieMailSmtpHost);
        props.put("mail.smtp.port", "25");
        props.put("mail.smtp.connectiontimeout", "10000"); // 10 seconds
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        props.put("mail.smtp.ssl.trust", koozieMailSmtpHost);
        log.info("Sending report 1");
 
        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
        System.setProperty("javax.net.debug", "ssl");
        session.setDebug(true);
 
        String currentYearAndWeek = "";
        try {
            currentYearAndWeek = dateUtil.getYearAndWeek();
            log.info("Current Year and Week: {}", currentYearAndWeek);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }
 
 
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO,
                    InternetAddress.parse(sendToList));
            message.setSubject(subject);
 
            // Create a multipart message
            Multipart multipart = new MimeMultipart();
 
            // Part one is the message body
            BodyPart messageBodyPart = new MimeBodyPart();
            messageBodyPart.setText(emailBody);
            multipart.addBodyPart(messageBodyPart);
 
            log.info("Attaching report to email");
            // Part two is the attachment
            messageBodyPart = new MimeBodyPart();
            DataSource source = new FileDataSource(preparedReportPath);
            messageBodyPart.setDataHandler(new DataHandler(source));
            messageBodyPart.setFileName(new File(preparedReportPath).getName());
            multipart.addBodyPart(messageBodyPart);
 
            // Set the complete message parts
            message.setContent(multipart);
            Transport.send(message);
 
            log.info("Report sent.");
        } catch (MessagingException ex) {
            throw new RuntimeException(ex);
        }
    }
 
    String prepareReport() throws IOException {
        
        String yearAndWeek = "";
        List<InvoiceReportModel> reportData = new ArrayList<>();
 
        List<String> columnHeaders = Arrays.asList("Batch", "Supplier Name", "Invoice Number", "Invoice Date", "Status");
 
        try {
            yearAndWeek = dateUtil.getYearAndWeek();
            reportData = invoiceReportRepository.getByYearAndWeek(yearAndWeek);
        } catch (ParseException | SQLException e) {
            throw new RuntimeException(e);
        }
 
        String filePath = "invoice weekly report.xlsx";
 
        // Create Excel file
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Invoice Weekly Report");
            Row row = sheet.createRow(0);
            int j;
            for (j = 0; j < columnHeaders.size(); ++j) {
                row.createCell(j).setCellValue((String) columnHeaders.get(j));
            }
 
            AtomicInteger row_number = new AtomicInteger(1);
 
            reportData.forEach(i -> {
                //create the 1st row
                Row row1 = sheet.createRow(row_number.getAndIncrement());
 
                //insert data in the first row
                row1.createCell(0).setCellValue(i.getBatch());
                row1.createCell(1).setCellValue(i.getSupplierName());
                row1.createCell(2).setCellValue(i.getInvoiceNumber());
                row1.createCell(3).setCellValue(i.getInvoiceDate());
                row1.createCell(4).setCellValue(i.getStatus());
              
            });
 
            try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
                workbook.write(fileOut);
            }
        } catch (IOException e) {
        	 log.error("Exception inside report generation");
        }
 
        return filePath;
    }
}