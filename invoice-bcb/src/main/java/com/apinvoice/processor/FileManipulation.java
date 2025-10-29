package com.apinvoice.processor;

import com.apinvoice.datastore.dsModel.InvoiceReportModel;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class FileManipulation {

    public FileManipulation() {
    }

    String prepareReport(String report_name, Logger log, List<InvoiceReportModel> transactionList) throws IOException {
        log.info("Preparing final report");

        Path report_path = Files.createTempFile(report_name, ".xlsx");
        log.info("report_path {}", report_path);
        File file = report_path.toFile();
        log.info("FILE: {}", file);
        String path1 = file.getAbsolutePath();
        log.info("path: {}", path1);

        FileOutputStream out = new FileOutputStream(file);
        List<String> headers = Arrays.asList("Name of Vendor", "Invoice Number", "Invoice Date", "Status", "Invoice Entered Date", "Year and Week");

        XSSFWorkbook wb = new XSSFWorkbook();
        Throwable var4 = null;

        try {
            XSSFSheet sheet = wb.createSheet();
            XSSFRow headerRow = sheet.createRow(0);

            int j;
            for (j = 0; j < headers.size(); ++j) {
                headerRow.createCell(j).setCellValue((String) headers.get(j));
            }

            AtomicInteger row_number = new AtomicInteger(1);

            transactionList.forEach(i -> {
                //create the 1st row
                Row row1 = sheet.createRow(row_number.getAndIncrement());

                //insert data in the first row
                row1.createCell(0).setCellValue(i.getInputTransactionUuid());
                row1.createCell(1).setCellValue(i.getBatch());
                row1.createCell(2).setCellValue(i.getSupplierName());
                row1.createCell(4).setCellValue(i.getInvoiceNumber());
                row1.createCell(5).setCellValue(i.getInvoiceDate());
                row1.createCell(3).setCellValue(i.getStatus());
                row1.createCell(5).setCellValue(i.getYearAndWeek());

            });
            wb.write(out);

        } catch (Throwable var17) {
            var4 = var17;
            throw var17;
        } finally {
            if (wb != null) {
                if (var4 != null) {
                    try {
                        wb.close();
                    } catch (Throwable var16) {
                        var4.addSuppressed(var16);
                    }
                } else {
                    wb.close();
                }
            }
        }

        log.info("file.exists(): {}", file.exists());

        log.info("Final Report Created Path: {}", file.getAbsolutePath());

        return file.getAbsolutePath();
    }
}
