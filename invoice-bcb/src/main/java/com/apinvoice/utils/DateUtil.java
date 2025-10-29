package com.apinvoice.utils;

import org.slf4j.Logger;

import javax.inject.Inject;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;

public class DateUtil {
    private static final String MONITOR_TIME_END = "monitor_time_end";
    private static final String MONITOR_TIME_END_PATTERN = "monitor_time_end_pattern";
    static Calendar cal = Calendar.getInstance();
    static LocalDate dateObj = LocalDate.now();
    static SimpleDateFormat sdf = new SimpleDateFormat("MMddyyyy");
    static SimpleDateFormat sdf2 = new SimpleDateFormat("dd-MM-yyyy");
    static DateTimeFormatter lformat = DateTimeFormatter.ofPattern("MM-dd-yyyy");

    @Inject
    public DateUtil() {
    }

    public static boolean isEndDatePassed(Map<String, String> configs) {
        LocalTime currentLocalTime = getCurrentTime("");
        String endTimeConfig = configs.get(MONITOR_TIME_END);
        LocalTime endLocalTime = LocalTime.parse(endTimeConfig, DateTimeFormatter.ofPattern(configs.get(MONITOR_TIME_END_PATTERN)));
        return endLocalTime.isBefore(currentLocalTime);
    }

    public static LocalTime getCurrentTime(String zoneId) {
        return LocalTime.now(ZoneId.of(zoneId));
    }

    public static String functionDate(double days) {
        int conDay = (int) days;
        cal.add(Calendar.DAY_OF_MONTH, conDay);
        return sdf2.format(cal.getTime());
    }

    public static String functionGetDateToday() {
        return sdf.format(cal.getTime());
    }

    public static String functionGetLocalDateTime() {
        return lformat.format(dateObj.now());
    }

    public static String functionGetMondayDay() {
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        return sdf.format(cal.getTime());
    }

    public String getCurrentDate() {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        // DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
        return usaZone.format(formattedDate);
    }

    public String getCurrentDateYearFirst() throws ParseException {
        // for yyyymmdd
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
        return usaZone.format(formattedDate);
    }

    public String getYear() throws ParseException {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);

        return Integer.toString(usaZone.getYear());
    }

    public String getMonth() {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);

        return usaZone.getMonth().toString();
    }

    public String getWeek() throws ParseException {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        // DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
        String formatedDateTime1 = usaZone.format(formattedDate);

        SimpleDateFormat df = new SimpleDateFormat("dd-MMM-yyyy");
        Date date = df.parse(formatedDateTime1);
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);

        String week = Integer.toString(cal.get(Calendar.WEEK_OF_YEAR));

        return "-Week" + week;
    }

    public String getYearAndWeek() throws ParseException {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        // DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
        String formatedDateTime1 = usaZone.format(formattedDate);

        SimpleDateFormat df = new SimpleDateFormat("dd-MMM-yyyy");
        Date date = df.parse(formatedDateTime1);
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);

        String week = Integer.toString(cal.get(Calendar.WEEK_OF_YEAR));

        String year = Integer.toString(cal.get(Calendar.YEAR));

        return year + "_" + week;
    }

    public String getCurrentTime() throws ParseException {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("HH:mm:ss");
        return usaZone.format(formattedDate);
    }

    public String getBatchName() throws ParseException {
        ZonedDateTime currentZone = ZonedDateTime.now();
        ZoneId usa = ZoneId.of("America/New_York");
        ZonedDateTime usaZone = currentZone.withZoneSameInstant(usa);
        // DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");
        DateTimeFormatter formattedDate = DateTimeFormatter.ofPattern("dd-MMM-yyyy");
        String formatedDateTime1 = usaZone.format(formattedDate);

        SimpleDateFormat df = new SimpleDateFormat("dd-MMM-yyyy");
        Date date = df.parse(formatedDateTime1);
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);

        String date_str = formatedDateTime1.replace("-", "");

        return "BOT" + date_str + "SLS";
    }

    public String extractedDateNormalize(String invoiceDate, Logger log) throws ParseException {
        // Normalize date format month-date-year (12-18-2024) into dd-MMM-yyyy (18-DEC-2024)
        if (invoiceDate.matches("([0-9]{2})([-])([0-9]{2})([-])([0-9]{4})")) {
            // Normalize 01-03-2024 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9])([-])([0-9])([-])([0-9]{4})")) {
            // Normalize 1-3-2024 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("M-d-yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9])([-])([0-9])([-])([0-9]{2})")) {
            // Normalize 1-3-24 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("M-d-yy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9]{2})([-])([0-9]{2})([-])([0-9]{2})")) {
            // Normalize 01-03-24 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9])([-])([0-9]{2})([-])([0-9]{2})")) {
            // Normalize 1-03-24 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("M-dd-yy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }

        } else if (invoiceDate.matches("([0-9])([-])([0-9]{2})([-])([0-9]{4})")) {
            // Normalize 1-03-2024 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("M-dd-yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9]{2})([-])([0-9])([-])([0-9]{4})")) {
            // Normalize 01-3-2024 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("MM-d-yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9]{2})([-])([0-9])([-])([0-9]{2})")) {
            // Normalize 01-3-24 (MM-d-yy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("MM-d-yy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9]{2})([/])([0-9])([/])([0-9]{4})")) {
            // Normalize 01/03/2024 (MM/dd/yyyy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("MM/d/yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        } else if (invoiceDate.matches("([0-9])([/])([0-9]{2})([/])([0-9]{4})")) {
            // Normalize 01/03/2024 (MM/dd/yyyy) to 03-JAN-2024 (dd-MMM-yyyy)
            log.info("Converting date: {} to dd-MMM-yyyy", invoiceDate);
            SimpleDateFormat format1 = new SimpleDateFormat("M/dd/yyyy");
            SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
            try {
                Date date = format1.parse(invoiceDate);
                log.info("Date converted to: {}", format2.format(date));
                return format2.format(date);
            } catch (ParseException ex) {
                throw new RuntimeException(ex);
            }
        }
        return invoiceDate;
    }
}
