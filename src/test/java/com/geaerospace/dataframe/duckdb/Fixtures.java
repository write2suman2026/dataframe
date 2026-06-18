package com.geaerospace.dataframe.duckdb;

import java.time.LocalDateTime;

public interface Fixtures {

	FileContext SPREADSHEET_EXCEL_FILE = new LocalFileContext("src/test/resources/spreadsheet.xlsx");
	FileContext KV_PARQUET_FILE = new LocalFileContext("src/test/resources/kv.parquet");
	FileContext MOVIES_PARQUET_FILE = new LocalFileContext("src/test/resources/movies.parquet");
	FileContext FLIGHTS_1K_CSV_FILE = new LocalFileContext("src/test/resources/flights-1k.csv");

	record Movie(
			String title,
			LocalDateTime releaseDate,
			String colorOrMono,
			String genre,
			String language,
			String country,
			String rating,
			String leadActor,
			String director,
			float score,
			int totalReviews,
			int duration,
			long grossRevenue,
			long budget) {

		static final DuckDbResultMapper<Movie> MAPPER = r -> new Movie(
				r.stringValue(1),
				r.dateTimeValue(2),
				r.stringValue(3),
				r.stringValue(4),
				r.stringValue(5),
				r.stringValue(6),
				r.stringValue(7),
				r.stringValue(8),
				r.stringValue(9),
				r.floatValue(10),
				r.intValue(11),
				r.intValue(12),
				r.longValue(13),
				r.longValue(14));
	}
}
