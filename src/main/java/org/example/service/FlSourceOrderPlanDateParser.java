package org.example.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 从辅料生产单号的 FXyyMMdd- 前缀解析计划下单日期。 */
public final class FlSourceOrderPlanDateParser {
    private static final Pattern SOURCE_NO_PATTERN = Pattern.compile("^FX(\\d{6})-");
    private static final DateTimeFormatter OUTPUT_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private FlSourceOrderPlanDateParser() {
    }

    public static String parse(String sourceNo) {
        String normalized = sourceNo == null ? "" : sourceNo.trim();
        Matcher matcher = SOURCE_NO_PATTERN.matcher(normalized);
        if (!matcher.find()) {
            throw new IllegalArgumentException("生产单号格式错误，应以FX+6位日期+横杠开头，例如FX260924-0003");
        }

        String datePart = matcher.group(1);
        int year = 2000 + Integer.parseInt(datePart.substring(0, 2));
        int month = Integer.parseInt(datePart.substring(2, 4));
        int day = Integer.parseInt(datePart.substring(4, 6));
        try {
            return LocalDate.of(year, month, day).format(OUTPUT_FORMAT);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("生产单号中的计划下单日期无效：" + datePart);
        }
    }
}
