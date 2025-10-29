package com.apinvoice.rpa;


import com.workfusion.rpa.helpers.RPA;
import com.workfusion.studio.rpa.recorder.api.WindowDescriptor;

public class FunctionsViews {
    private boolean recarga = false;
    private int cargaTimeout = 0;

    public void loadPages(String titlePage) {
        cargaTimeout = 0;
        recarga = false;

        while ((recarga) == false) {
            recarga = true;
            try {
                RPA.switchToExistingWindow(titlePage).toString();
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

    public void loadTitleOutlook(String titlePage_EMAIL_CONFIGURATION) {
        String vTitleEmail = "(?i).*\\Q" + titlePage_EMAIL_CONFIGURATION + " - Outlook\\E.*";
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

    public void loadUntitledPages(String titlePage) {
        cargaTimeout = 0;
        recarga = false;

        while ((recarga) == false) {
            recarga = true;
            try {
                RPA.switchToExistingWindow(new WindowDescriptor("", titlePage, false, true).toString());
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

