package net.rrm.ehour.config;

import org.apache.commons.lang3.StringUtils;

import java.time.ZoneId;
import java.util.TimeZone;

public class EhourConfigUtil {
    private EhourConfigUtil() {
    }

    public static TimeZone getTzAsTimeZone(EhourConfig config) {
        if (StringUtils.isNotBlank(config.getTimeZone())) {
            return TimeZone.getTimeZone(ZoneId.of(config.getTimeZone()));
        } else {
            return TimeZone.getDefault();
        }
    }
}
