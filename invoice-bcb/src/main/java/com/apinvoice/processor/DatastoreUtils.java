package com.apinvoice.processor;

import java.sql.SQLException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.List;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.TransactionModel;
import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.TransactionRepository;

public class DatastoreUtils {

    
    public void getData(ConfigRepository configRepository, Logger log) throws SQLException {
        log.info("Inside GetData");
        String configValue = configRepository.getByName(Constants.INVOICE_ONE_LOGIN_USER_NAME, log);
        log.info("invoice_one_login_username: {}", configValue);
    }

    
    public void updateInputData(TransactionRepository inputRepository, Logger log) throws SQLException {
        log.info("Inside updateInputData");
        List<TransactionModel> temp_list = new LinkedList<TransactionModel>();     
        String batch = "batch";
        String input_uuid = "input_uuid";

        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        String formatedDateTime1 = usaZone.format(formattedDate);

        for (int i = 0; i <= 5; i++) {

            batch = batch + i;
            input_uuid = input_uuid + i;
            log.info("iteration : {}", i);
            log.info("input_date : {}", formatedDateTime1);
            log.info("batch : {}", batch);
            log.info("input_uuid : {}", input_uuid);

            temp_list.add(new TransactionModel(formatedDateTime1, batch, input_uuid));
        }
        inputRepository.updateInputTransaction(temp_list, log);
    }

}
