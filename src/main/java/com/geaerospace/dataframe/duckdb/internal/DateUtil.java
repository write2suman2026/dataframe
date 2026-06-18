package com.geaerospace.dataframe.duckdb.internal;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

// Utility to brute force read the value if DuckDB fails to sniff the column as date
// Needed for DuckDB 1.3.2.0 (can be removed if future versions fix the type sniffing)
public class DateUtil {

	private static final BigDecimal BD_NANOSEC_DAY = BigDecimal.valueOf(8.64E13);
	private static final BigDecimal BD_MILISEC_RND = BigDecimal.valueOf(500000.0F);
	private static final BigDecimal BD_SECOND_RND = BigDecimal.valueOf(5.0E8F);

	public static LocalDateTime getLocalDateTime(double date) {
		return getLocalDateTime(date, false, false);
	}

	public static LocalDateTime getLocalDateTime(double date, boolean use1904windowing) {
		return getLocalDateTime(date, use1904windowing, false);
	}

	public static LocalDateTime getLocalDateTime(double date, boolean use1904windowing, boolean roundSeconds) {
		if (!isValidExcelDate(date)) {
			return null;
		} else {
			BigDecimal bd = BigDecimal.valueOf(date);
			int wholeDays = bd.intValue();
			int startYear = 1900;
			int dayAdjust = -1;
			if (use1904windowing) {
				startYear = 1904;
				dayAdjust = 1;
			} else if (wholeDays < 61) {
				dayAdjust = 0;
			}

			LocalDateTime ldt = LocalDateTime.of(startYear, 1, 1, 0, 0);
			ldt = ldt.plusDays((long) (wholeDays + dayAdjust) - 1L);
			long nanosTime = bd.subtract(BigDecimal.valueOf((long) wholeDays))
					.multiply(BD_NANOSEC_DAY)
					.add(roundSeconds ? BD_SECOND_RND : BD_MILISEC_RND)
					.longValue();
			ldt = ldt.plusNanos(nanosTime);
			ldt = ldt.truncatedTo(roundSeconds ? ChronoUnit.SECONDS : ChronoUnit.MILLIS);
			return ldt;
		}
	}

	public static boolean isValidExcelDate(double value) {
		return value > -Double.MIN_VALUE;
	}
}
