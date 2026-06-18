package com.geaerospace.dataframe.duckdb;

import static com.geaerospace.dataframe.duckdb.Fixtures.SPREADSHEET_EXCEL_FILE;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Collection;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScenarioTest {

	@AutoClose
	private static final DuckDb db = new DuckDb(DuckDbDataSource.INSTANCE.dataSource(), DuckDb.CORE_MACRO_INITIALIZER);

	@BeforeAll
	static void installAndLoadRustySheet() {
		db.sql("INSTALL 'rusty_sheet' from community;").execute();
		db.sql("LOAD 'rusty_sheet';").execute();
	}

	@Test
	@DisplayName("Should read all values as text")
	void shouldReadAllValuesAsText() {
		final var result = db.sql(
						/* language=SQL */ "select #3 from read_sheet(:file, sheet = :sheet, header = false,columns={'*': 'VARCHAR'},analyze_rows=1000000) where #1 = :filter")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "DisjointData")
				.parameter("filter", "Txn ID")
				.executeQuery(r -> r.intValue(1));

		assertThat(result).isEqualTo(1234);
	}

	@Test
	@DisplayName("Should read specific cell")
	void shouldReadSpecificCell() {
		final var result = db.sql(
						/* language=SQL */ "select * from read_sheet(:file, sheet = :sheet, header = false, range = 'C1:C1',analyze_rows=1000000)")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "DisjointData")
				.executeQuery(r -> r.intValue(1));

		assertThat(result).isEqualTo(1234);
	}

	@Test
	@DisplayName("Should read non-contiguous range")
	void shouldReadNonContiguousRange() {
		final var result = db.sql(
						/* language=SQL */ "select * from read_sheet(:file, sheet = :sheet, header = false, range = 'A1:C2', columns={'*': 'VARCHAR'},analyze_rows=1000000) where #1 = :filter")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "DisjointData")
				.parameter("filter", "Txn Comments")
				.executeQuery(r -> r.stringValue(3));

		assertThat(result).isEqualTo("Is this thing working?");
	}

	@Test
	@DisplayName("Should read contiguous range")
	void shouldReadContiguousRange() {
		db.sql(
						/* language=SQL */ "create or replace table imdb as select * from read_sheet(:file, sheet = :sheet, range = 'A1:B3',analyze_rows=1000000)")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "IMDB")
				.execute();
		record MovieFragment(String title, LocalDateTime releaseDate) {
			static final DuckDbResultMapper<MovieFragment> MAPPER =
					r -> new MovieFragment(r.stringValue(1), r.dateTimeValue(2));
		}
		final Collection<MovieFragment> movies =
				db.sql(/* language=SQL */ "select * from imdb").executeQueryAll(MovieFragment.MAPPER);
		assertThat(movies).isNotEmpty().hasSize(2);
	}

	@Test
	@DisplayName("Should read data when header is not at row 1")
	void shouldReadDataWhenHeaderIsNotAtRow1() {
		record Benchmark(String criteria, String excel, String jsonS3, String jsonB, String parquet) {
			static final DuckDbResultMapper<Benchmark> MAPPER = r -> new Benchmark(
					r.stringValue(1), r.stringValue(2), r.stringValue(3), r.stringValue(4), r.stringValue(5));
		}
		final Collection<Benchmark> result = db.sql(
						/* language=SQL */ "select * from read_sheet(:file, sheet = :sheet, range = 'E5:I9', columns={'*': 'VARCHAR'},analyze_rows=1000000)")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "DisjointData")
				.executeQueryAll(Benchmark.MAPPER);
		assertThat(result).isNotEmpty().hasSize(4);
	}

	@Test
	@DisplayName("Should verify DateToMMDDYYYY macros is present")
	void shouldVerifyMacroDatetommddyyyy() {
		final var result = db.sql(
						/* language=SQL */ "select function_name from duckdb_functions() where function_name = 'cast_to_date'")
				.executeQuery(r -> r.stringValue(1));
		assertThat(result).isEqualTo("cast_to_date");
	}

	@Test
	@DisplayName("Should verify excelBooleanToValues macros is present")
	void shouldVerifyMacroBooleanToValue() {
		final var result = db.sql(
						/* language=SQL */ "select function_name from duckdb_functions() where function_name = 'cast_to_boolean'")
				.executeQuery(r -> r.stringValue(1));

		assertThat(result).isEqualTo("cast_to_boolean");
	}

	@Test
	@DisplayName("Should fetch string data only")
	void shouldVerifyMacroBooleanValueAsString() {
		final var result = db.sql(
						/* language=SQL */ "select * from read_sheet(:file, sheet = :sheet, header = false, range = :range,columns={'*': 'VARCHAR'},analyze_rows=1000000)")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "Second Sheet")
				.parameter("range", "C13:C13")
				.executeQuery(r -> r.stringValue(1));

		assertThat(result).isEqualTo("true");
	}
}
