package com.apinvoice.utils;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;

import com.workfusion.rpa.helpers.RPA;
import com.workfusion.studio.rpa.recorder.api.WindowDescriptor;

public class FunctionsViews {
    static Calendar cal = Calendar.getInstance();
    static LocalDate dateObj = LocalDate.now();
    static SimpleDateFormat sdf = new SimpleDateFormat("MMddyyyy");
    static SimpleDateFormat sdf2 = new SimpleDateFormat("dd-MM-yyyy");
    static DateTimeFormatter lformat = DateTimeFormatter.ofPattern("MM-dd-yyyy");
    private boolean recarga = false;
    private int cargaTimeout = 0;

    public static String functionDate(double days) {
        int conDay = (int) days;
        cal.add(Calendar.DAY_OF_MONTH, conDay);
        String dateAfter = sdf2.format(cal.getTime());
        return dateAfter;
    }

    public static String functionGetDateToday() {
        String dateAfter = sdf.format(cal.getTime());
        return dateAfter;
    }

    public static String functionGetLocalDateTime() {
        String dateAfter = lformat.format(dateObj.now());
        return dateAfter;
    }

    public static String functionGetMondayDay() {
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        String dateMonday = sdf.format(cal.getTime());
        return dateMonday;
    }

  

   
    public void loadNetToolWindow() {
        cargaTimeout = 0;
        recarga = false;
        while ((recarga) == false) {
            recarga = true;
            try {
                RPA.switchToExistingWindow(new WindowDescriptor("Net UI Tool Window", "", false, false).toString());
            } catch (Exception ex) {
                recarga = false;
                cargaTimeout++;
                if (cargaTimeout == 40) {
                    recarga = true;
                    throw ex;
                }
            }
        }
    }

    public void loadTitleOutlook(String TITLE_PAGE_EMAIL_CONFIGURATION) {
        String vTitleEmail = "(?i).*\\Q" + TITLE_PAGE_EMAIL_CONFIGURATION + " - Outlook\\E.*";
        cargaTimeout = 0;
        recarga = false;
        while ((recarga) == false) {
            recarga = true;
            try {
                RPA.switchToExistingWindow(new WindowDescriptor("", vTitleEmail, false, true).toString());
            } catch (Exception ex) {
                recarga = false;
                cargaTimeout++;
                if (cargaTimeout == 40) {
                    recarga = true;
                    throw ex;
                }
            }
        }
    }

   
}
