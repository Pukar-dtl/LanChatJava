package com.lanchat.ui;

import javax.swing.*;
import java.awt.*;

public final class Theme {

    public static boolean dark = false;

    private Theme() {}

    public static void apply() {
        Color bg       = dark ? new Color(0x1E1E1E) : new Color(0xFAFAFA);
        Color fg       = dark ? new Color(0xE6E6E6) : new Color(0x1E1E1E);
        Color panel    = dark ? new Color(0x252526) : new Color(0xF4F7FB);
        Color header   = dark ? new Color(0x1B3A72) : new Color(0x2A5DB0);
        Color inputBg  = dark ? new Color(0x2D2D30) : Color.WHITE;
        Color border   = dark ? new Color(0x3C3C3C) : new Color(0xC8D2E0);
        Color sel      = dark ? new Color(0x264F78) : new Color(0xBBD4F5);

        UIManager.put("Panel.background",              panel);
        UIManager.put("OptionPane.background",         panel);
        UIManager.put("Label.foreground",              fg);
        UIManager.put("Label.background",              panel);
        UIManager.put("Button.background",             panel);
        UIManager.put("Button.foreground",             fg);
        UIManager.put("TextField.background",          inputBg);
        UIManager.put("TextField.foreground",          fg);
        UIManager.put("TextField.caretForeground",     fg);
        UIManager.put("PasswordField.background",      inputBg);
        UIManager.put("PasswordField.foreground",      fg);
        UIManager.put("List.background",               bg);
        UIManager.put("List.foreground",               fg);
        UIManager.put("List.selectionBackground",      sel);
        UIManager.put("List.selectionForeground",      fg);
        UIManager.put("TextPane.background",           bg);
        UIManager.put("TextPane.foreground",           fg);
        UIManager.put("ScrollPane.background",         panel);
        UIManager.put("Viewport.background",           bg);
        UIManager.put("TitledBorder.titleColor",       fg);
        UIManager.put("Separator.foreground",          border);
        UIManager.put("ToolTip.background",            panel);
        UIManager.put("ToolTip.foreground",            fg);
        UIManager.put("Menu.background",               panel);
        UIManager.put("Menu.foreground",               fg);
        UIManager.put("MenuItem.background",           panel);
        UIManager.put("MenuItem.foreground",           fg);
    }

    public static Color headerBg()  { return dark ? new Color(0x1B3A72) : new Color(0x2A5DB0); }
    public static Color bodyBg()    { return dark ? new Color(0x1E1E1E) : new Color(0xFAFAFA); }
    public static Color bodyFg()    { return dark ? new Color(0xE6E6E6) : new Color(0x1E1E1E); }
    public static Color metaFg()    { return dark ? new Color(0x9A9A9A) : Color.GRAY; }
    public static Color nameMine()  { return dark ? new Color(0x8ED08E) : new Color(0x1B8A3A); }
    public static Color nameOther() { return dark ? new Color(0x6FA8F0) : new Color(0x2A5DB0); }
    public static Color msgMine()   { return dark ? new Color(0xBFD8FF) : new Color(0x1B4A8A); }
    public static Color msgOther()  { return dark ? new Color(0xE6E6E6) : new Color(0x222222); }
    public static Color sysFg()     { return dark ? new Color(0xB0B0B0) : new Color(0x777777); }
}