package com.geaerospace.dataframe.duckdb;

import static com.geaerospace.dataframe.duckdb.Fixtures.KV_PARQUET_FILE;
import static com.geaerospace.dataframe.duckdb.Fixtures.MOVIES_PARQUET_FILE;
import static com.geaerospace.dataframe.duckdb.Fixtures.Movie;
import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Collection;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DataTypeTest {

	@AutoClose
	private static final DuckDb db = new DuckDb(DuckDbDataSource.INSTANCE.dataSource());

	@BeforeAll
	static void installAndLoadRustySheet() {
		db.sql("INSTALL 'rusty_sheet' from community;").execute();
		db.sql("LOAD 'rusty_sheet';").execute();
	}

	@Test
	@DisplayName("Should read text value")
	void shouldReadTextValue() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "The Borg")
				.executeQuery(r -> r.stringValue(1));

		assertThat(result).isEqualTo("Resistance is futile");
	}

	@Test
	@DisplayName("Should read integer value")
	void shouldReadIntegerValue() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "Number of Planets")
				.executeQuery(r -> r.intValue(1));

		assertThat(result).isEqualTo(8);
	}

	@Test
	@DisplayName("Should read float value")
	void shouldReadFloatValue() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "Pi")
				.executeQuery(r -> r.floatValue(1));

		assertThat(result).isEqualTo(3.21F);
	}

	@Test
	@DisplayName("Should read long value")
	void shouldReadLongValue() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "Speed of Light (m/s)")
				.executeQuery(r -> r.longValue(1));

		assertThat(result).isEqualTo(299792458);
	}

	@Test
	@DisplayName("Should read date value")
	void shouldReadDateValue() {
		final var result = db.sql(/* language=SQL */ "select #2 from read_parquet(:file) where #1 = :filter")
				.parameter("file", KV_PARQUET_FILE)
				.parameter("filter", "Independence Day")
				.executeQuery(r -> r.dateTimeValue(1));

		assertThat(result).isEqualTo(LocalDateTime.of(1947, 8, 15, 0, 0));
	}

	@Test
	@DisplayName("Should read entire sheet")
	void shouldReadEntireSheet() {
		db.sql(/* language=SQL */ "create or replace table imdb as select * from read_parquet(:file)")
				.parameter("file", MOVIES_PARQUET_FILE)
				.execute();
		final Collection<Movie> movies =
				db.sql(/* language=SQL */ "select * from imdb").executeQueryAll(Movie.MAPPER);
		assertThat(movies).isNotEmpty().hasSize(3725);
	}
}
