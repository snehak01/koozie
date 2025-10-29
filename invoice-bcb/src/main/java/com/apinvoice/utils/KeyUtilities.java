package com.apinvoice.utils;


import com.workfusion.studio.rpa.recorder.api.StringTransformations;
import org.openqa.selenium.Keys;

import static com.workfusion.rpa.helpers.RPA.sendKeys;

public class KeyUtilities {
    public final static String kA_F = Keys.chord("a", "f");
    public final static Keys kENTER = Keys.ENTER;

    public final static Keys kALT = Keys.ALT;

    public final static Keys kESC = Keys.ESCAPE;

    public final static Keys kLEFT = Keys.LEFT;

    public final static Keys kRIGHT = Keys.RIGHT;

    public final static Keys kUP = Keys.ARROW_UP;

    public final static Keys kDOWN = Keys.ARROW_DOWN;

    public final static Keys kF3 = Keys.F3;

    public final static Keys kF4 = Keys.F4;

    public final static Keys kF5 = Keys.F5;

    public final static String kRUN = StringTransformations.getHotKeyText(114, 4);

    public final static String kWIN = StringTransformations.getHotKeyText(0, 4);

    public final static Keys kTAB = Keys.TAB;

    public final static String kHOME = Keys.chord(Keys.HOME);
    public final static String kCTRL_HOME = Keys.chord(Keys.CONTROL, Keys.HOME);

    public final static String kCTRL_DOWN = Keys.chord(Keys.CONTROL, Keys.DOWN);

    public final static String kCTRL_ENTER = Keys.chord(Keys.CONTROL, Keys.ENTER);

    public final static String kCTRL_SHIFT_DELETE = Keys.chord(Keys.CONTROL, Keys.SHIFT, Keys.DELETE);

    public final static String kCTRL_SHIFT_DOWN = Keys.chord(Keys.CONTROL, Keys.SHIFT, Keys.DOWN);

    public final static String kCTRL_SHIFT_END = Keys.chord(Keys.CONTROL, Keys.SHIFT, Keys.END);

    public final static String kCTRL_L = Keys.chord(Keys.CONTROL, "l");

    public final static String kCTRL_SHIFT_L = Keys.chord(Keys.CONTROL, Keys.SHIFT, "l");

    public final static String kCTRL_SHIFT_M = Keys.chord(Keys.CONTROL, Keys.SHIFT, "m");

    public final static String kCTRL_PLULESS = StringTransformations.getHotKeyText(45, 2);

    public final static String kCTRL_A = Keys.chord(Keys.CONTROL, "a");

    public final static String kCTRL_C = Keys.chord(Keys.CONTROL, "c");

    public final static String kCTRL_F = Keys.chord(Keys.CONTROL, "f");

    public final static String kCTRL_J = Keys.chord(Keys.CONTROL, "j");

    public final static String kCTRL_Q = Keys.chord(Keys.CONTROL, "q");

    public final static String kCTRL_S = Keys.chord(Keys.CONTROL, "s");

    public final static String kCTRL_U = Keys.chord(Keys.CONTROL, "u");

    public final static String kCTRL_T = Keys.chord(Keys.CONTROL, "t");

    public final static String kCTRL_V = Keys.chord(Keys.CONTROL, "v");

    public final static String kCTRL_W = Keys.chord(Keys.CONTROL, "w");

    public final static String kCTRL_ARROW_UP = Keys.chord(Keys.CONTROL, Keys.ARROW_UP);

    public final static String kALT_DOWN = Keys.chord(Keys.ALT, Keys.DOWN);

    public final static String kALT_D = Keys.chord(Keys.LEFT_ALT, "d");

    public final static String kALT_P = Keys.chord(Keys.LEFT_ALT, "p");

    public final static String kCTRL_F4 = Keys.chord(Keys.CONTROL, Keys.F4);

    public final static String kALT_UP = Keys.chord(Keys.ALT, Keys.UP);

    public final static String kALT_F = Keys.chord(Keys.ALT, "f");

    public final static String kALT_H = Keys.chord(Keys.ALT, "h");

    public final static String kALT_I = Keys.chord(Keys.ALT, "i");

    public final static String kALT_JS = Keys.chord(Keys.ALT, "j", "s");

    public final static String kALT_JS1 = Keys.chord(Keys.ALT, "j", "s", "1");

    public final static String kALT_N = Keys.chord(Keys.ALT, "n");

    public final static String kALT_L = Keys.chord(Keys.ALT, "l");

    public final static String kALT_O = Keys.chord(Keys.ALT, "o");

    public final static String kALT_M = Keys.chord(Keys.LEFT_ALT, "m");

    public final static String kALT_V = Keys.chord(Keys.LEFT_ALT, "v");

    public final static String kALT_Y = Keys.chord(Keys.LEFT_ALT, "y");

    public final static String kALT_X = Keys.chord(Keys.LEFT_ALT, "x");

    public final static String kSHIFT_SPACE = Keys.chord(Keys.SHIFT, Keys.SPACE);

    public final static String kSHIFT_TAB = Keys.chord(Keys.SHIFT, Keys.TAB);
    
    public final static String kCTRL_R = Keys.chord(Keys.CONTROL, "r");
    
    public final static Keys kBACKSPACE = Keys.BACK_SPACE;
    
    public final static Keys kDELETE = Keys.DELETE;
    
    public final static String kATL_F4 = Keys.chord(Keys.ALT, Keys.F4);
    
    public final static String kCTRL_SHIFT_W = Keys.chord(Keys.CONTROL, Keys.SHIFT, "w");
    public final static String kCTRL_SHIFT_V = Keys.chord(Keys.CONTROL, Keys.SHIFT, "v");

    public static void kCTRL_J() {
        sendKeys((Object) Keys.chord(new CharSequence[]{Keys.CONTROL, "J"}));
    }

}

