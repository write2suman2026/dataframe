package com.geaerospace.dataframe.duckdb;

import com.geaerospace.dataframe.duckdb.internal.DateUtil;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.function.Supplier;

public record DuckDbResult(ResultSet rs) {

	public boolean next() {
		try {
			return rs.next();
		} catch (SQLException e) {
			throw new DuckDbResultException("No result to iterate", e);
		}
	}

	public DuckDbResult first() {
		try {
			rs.next();
			return this;
		} catch (SQLException e) {
			throw new DuckDbResultException("No result to iterate", e);
		}
	}

	public String stringValue(int index) {
		try {
			return rs.getString(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public String stringValueElseGet(int index, Supplier<String> supplier) {
		try {
			return stringValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public boolean booleanValue(int index) {
		try {
			return rs.getBoolean(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public boolean booleanValueElseGet(int index, Supplier<Boolean> supplier) {
		try {
			return booleanValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public byte byteValue(int index) {
		try {
			return rs.getByte(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public byte byteValueElseGet(int index, Supplier<Byte> supplier) {
		try {
			return byteValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public short shortValue(int index) {
		try {
			return rs.getShort(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public short shortValueElseGet(int index, Supplier<Short> supplier) {
		try {
			return shortValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public int intValue(int index) {
		try {
			return rs.getInt(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public int intValueElseGet(int index, Supplier<Integer> supplier) {
		try {
			return intValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public long longValue(int index) {
		try {
			return rs.getLong(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public long longValueElseGet(int index, Supplier<Long> supplier) {
		try {
			return longValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public float floatValue(int index) {
		try {
			return rs.getFloat(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public float floatValueElseGet(int index, Supplier<Float> supplier) {
		try {
			return floatValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public double doubleValue(int index) {
		try {
			return rs.getDouble(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public double doubleValueElseGet(int index, Supplier<Double> supplier) {
		try {
			return doubleValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public BigDecimal numericValue(int index) {
		try {
			return rs.getBigDecimal(index);
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public BigDecimal numericValueElseGet(int index, Supplier<BigDecimal> supplier) {
		try {
			return numericValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public LocalDateTime dateTimeValue(int index, ZoneId zoneId) {
		try {
			return rs.getTimestamp(index).toInstant().atZone(zoneId).toLocalDateTime();
		} catch (Exception e) {
			return dateValue(index);
		}
	}

	public LocalDateTime dateTimeValueElseGet(int index, ZoneId zoneId, Supplier<LocalDateTime> supplier) {
		try {
			return dateTimeValue(index, zoneId);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	static final ZoneId UTC = ZoneId.of("UTC");

	public LocalDateTime dateTimeValue(int index) {
		return dateTimeValue(index, UTC);
	}

	public LocalDateTime dateTimeValueElseGet(int index, Supplier<LocalDateTime> supplier) {
		try {
			return dateTimeValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	private LocalDateTime dateValue(int index) {
		try {
			return rs.getDate(index).toLocalDate().atStartOfDay();
		} catch (IllegalArgumentException e) {
			// Brute force read the value if DuckDB fails to sniff the column as date
			// Needed for DuckDB 1.3.2.0 (remove if future versions fix the type sniffing)
			return DateUtil.getLocalDateTime(doubleValue(index));
		} catch (SQLException e) {
			throw new DuckDbResultException(e);
		}
	}

	public LocalDateTime dateValueElseGet(int index, Supplier<LocalDateTime> supplier) {
		try {
			return dateValue(index);
		} catch (Exception e) {
			return supplier.get();
		}
	}

	public static class DuckDbResultException extends RuntimeException {
		public DuckDbResultException(Throwable cause) {
			super(cause);
		}

		public DuckDbResultException(String message, Throwable cause) {
			super(message, cause);
		}
	}
}
