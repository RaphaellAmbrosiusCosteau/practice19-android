package ru.practice19.messenger;

public class Transform {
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
}
