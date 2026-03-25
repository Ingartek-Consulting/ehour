package net.rrm.ehour.ui.common.converter;

import net.rrm.ehour.report.reports.element.LockableDate;
import org.apache.wicket.util.convert.IConverter;

import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.Locale;

public class DateToWeekConverter implements IConverter<LockableDate> {
    private static final long serialVersionUID = -5004560809428503944L;

    @Override
    public LockableDate convertToObject(String value, Locale locale) {
        return null;
    }

    @Override
    public String convertToString(LockableDate lockableDate, Locale locale) {
        if (lockableDate == null) {
            return "";
        }

        java.time.LocalDate localDate = lockableDate.getDate().toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        int weekOfYear = localDate.get(WeekFields.ISO.weekOfWeekBasedYear());
        return String.format("%d week %d", localDate.getYear(), weekOfYear);
    }
}
