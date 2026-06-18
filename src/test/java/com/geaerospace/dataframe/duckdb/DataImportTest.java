package com.geaerospace.dataframe.duckdb;

import static com.geaerospace.dataframe.duckdb.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DataImportTest {

	@AutoClose
	private static final DuckDb db = new DuckDb(DuckDbDataSource.INSTANCE.dataSource());

	@BeforeAll
	static void installAndLoadRustySheet() {
		db.sql("INSTALL 'rusty_sheet' from community;").execute();
		db.sql("LOAD 'rusty_sheet';").execute();
	}

	@Test
	@DisplayName("Should read parquet file")
	void shouldReadParquetFile() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "Pi")
				.executeQuery(r -> r.floatValue(1));

		assertThat(result).isEqualTo(3.21F);
	}

	@Test
	@DisplayName("Should read excel file")
	void shouldReadExcelFile() {
		final var result = db.sql(
						/* language=SQL */ "select #2 from read_sheet(:file, sheet = :sheet, header = false,analyze_rows=1000000) where #1 = :filter")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "FirstSheet")
				.parameter("filter", "Independence Day")
				.executeQuery(r -> r.dateTimeValue(1));

		assertThat(result).isEqualTo(LocalDateTime.of(1947, 8, 15, 0, 0));
	}

	@Test
	@DisplayName("Should read csv file")
	void shouldReadCsvFile() {
		record Flight(
				LocalDateTime flightDate,
				int departureDelay,
				int arrivalDelay,
				int airTime,
				int distance,
				float departureTime,
				float arrivalTime) {
			static final DuckDbResultMapper<Flight> MAPPER = r -> new Flight(
					r.dateTimeValue(1),
					r.intValue(2),
					r.intValue(3),
					r.intValue(4),
					r.intValue(5),
					r.floatValue(6),
					r.floatValue(7));
		}
		final var result = db.sql(
						/* language=SQL */ "select * from read_csv(:file, columns = { 'FL_DATE': 'DATE', 'DEP_DELAY': 'NUMERIC', 'ARR_DELAY': 'NUMERIC', 'AIR_TIME': 'NUMERIC', 'DISTANCE': 'NUMERIC', 'DEP_TIME': 'NUMERIC', 'ARR_TIME': 'NUMERIC' })")
				.parameter("file", FLIGHTS_1K_CSV_FILE)
				.executeQueryAll(Flight.MAPPER);

		assertThat(result).isNotEmpty().hasSize(1000);
	}
}
