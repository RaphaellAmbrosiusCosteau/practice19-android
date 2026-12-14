package ru.practice19.messenger;

import static ru.practice19.messenger.UserStaticInfo.LOGIN;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Vibrator;

public class Transform {
    // это будет именем файла настроек
    public static final String APP_PREFERENCES = "mysettings";

    /**
     * Перевод строки в число
     * @param whatParse строка
     * @param defaultValue дефолтное значение (в случае неудачи)
     * @return число
     */
    public static int parseIntOrDefault(String whatParse, int defaultValue) {
        int parse;
        //проверяем на возможность перевода
        try {
            parse = Integer.parseInt(whatParse);
        }
        catch (Exception NumberFormatException) {
            //устанавливаем defaultValue если не получилось
            parse = defaultValue;
        }
        return parse;
    }

    public static Boolean StringNoNull(String string) {
        if (string == null)
            return false;
        else
            return string.length() != 0;
    }

    public static void Vibrate(Context context) {
        long mills = 1000L;
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(mills);
        }
    }

    public static void SaveUser(SharedPreferences sp, String login) {
        SharedPreferences.Editor e = sp.edit();
        e.putString(LOGIN, login);
        e.apply();
    }
}
