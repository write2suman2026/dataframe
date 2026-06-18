package com.geaerospace.dataframe.duckdb;

import static com.geaerospace.dataframe.duckdb.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import org.junit.jupiter.api.*;

class DataExportTest {

	@AutoClose
	private static final DuckDb db = new DuckDb(DuckDbDataSource.INSTANCE.dataSource());

	@BeforeAll
	static void installAndLoadRustySheet() {
		db.sql("INSTALL 'rusty_sheet' from community;").execute();
		db.sql("LOAD 'rusty_sheet';").execute();
	}

	@Test
	@DisplayName("Should write parquet file")
	void shouldWriteParquetFile() {
		var output = "movies.parquet";
		db.sql(
						/* language=SQL */ "copy (select * from read_sheet(:file, sheet = :sheet,analyze_rows=1000000)) to '"
								+ output + "' (format parquet)")
				.parameter("file", SPREADSHEET_EXCEL_FILE)
				.parameter("sheet", "IMDB")
				.execute();

		var outputFileContext = new LocalFileContext(output);
		try {
			db.sql(/* language=SQL */ "create or replace table imdb as select * from read_parquet(:file)")
					.parameter("file", outputFileContext)
					.execute();
			final Collection<Movie> movies =
					db.sql(/* language=SQL */ "select * from imdb").executeQueryAll(Movie.MAPPER);
			assertThat(movies).isNotEmpty().hasSize(3725);
		} finally {
			outputFileContext.cleanUp();
		}
	}

	@Disabled
	@Test
	@DisplayName("Should write excel file")
	void shouldWriteExcelFile() {
		var output = "movies.xlsx";
		db.sql(
						/* language=SQL */ "copy (select * from read_parquet(:file)) to '" + output
								+ "' (format xlsx, sheet 'IMDB')")
				.parameter("file", MOVIES_PARQUET_FILE)
				.execute();

		var outputFileContext = new LocalFileContext(output);
		try {
			db.sql(
							/* language=SQL */ "create or replace table imdb as select * from read_sheet(:file, sheet = :sheet,analyze_rows=1000000)")
					.parameter("file", outputFileContext)
					.parameter("sheet", "IMDB")
					.execute();
			final Collection<Movie> movies =
					db.sql(/* language=SQL */ "select * from imdb").executeQueryAll(Movie.MAPPER);
			assertThat(movies).isNotEmpty().hasSize(3725);
		} finally {
			outputFileContext.cleanUp();
		}
	}
}
