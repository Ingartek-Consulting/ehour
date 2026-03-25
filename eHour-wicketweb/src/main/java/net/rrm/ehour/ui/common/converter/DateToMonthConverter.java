package net.rrm.ehour.ui.common.converter;

import net.rrm.ehour.report.reports.element.LockableDate;
import org.apache.wicket.util.convert.IConverter;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DateToMonthConverter implements IConverter<LockableDate> {
    private static final long serialVersionUID = -5004560809428503944L;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy MMMM");

    @Override
    public LockableDate convertToObject(String value, Locale locale) {
        return null;
    }

    @Override
    public String convertToString(LockableDate lockableDate, Locale locale) {
        if (lockableDate == null) {
            return "";
        }

        return lockableDate.getDate().toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(FORMATTER.withLocale(locale));
    }
}
