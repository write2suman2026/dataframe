package com.geaerospace.dataframe.duckdb;

import static org.assertj.core.api.Assertions.*;

import java.sql.*;
import java.util.Map;
import java.util.function.Consumer;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;

class DuckDbTest {

	static DataSource dataSource;

	@BeforeAll
	static void setupDataSource() throws Exception {
		// Use DuckDB in-memory database
		Class.forName("org.duckdb.DuckDBDriver");
		dataSource = DuckDbDataSource.INSTANCE.dataSource(); // use singleton
	}

	@Test
	void testConstructorWithConnection() throws Exception {
		try (Connection conn = dataSource.getConnection();
				DuckDb db = new DuckDb(conn)) {
			assertThat(db).isNotNull();
		}
	}

	@Test
	void testConstructorWithDataSource() {
		try (DuckDb db = new DuckDb(dataSource)) {
			assertThat(db).isNotNull();
		}
	}

	@Test
	void testConstructorWithDataSourceAndConsumer() {
		Consumer<Connection> consumer = DuckDb.CORE_MACRO_INITIALIZER;
		try (DuckDb db = new DuckDb(dataSource, consumer)) {
			assertThat(db).isNotNull();
		}
	}

	@Test
	void testSqlAndExecute() {
		try (DuckDb db = new DuckDb(dataSource)) {
			db.sql("DROP TABLE IF EXISTS test_table").execute();
			db.sql("CREATE TABLE test_table(id INTEGER, name VARCHAR)").execute();
			db.sql("INSERT INTO test_table VALUES (:id, :name)")
					.parameter("id", 1)
					.parameter("name", "Alice")
					.execute();
			var result = db.sql("SELECT * FROM test_table")
					.executeQueryAll(rs -> Map.of(
							"id", rs.intValue(1),
							"name", rs.stringValue(2)));
			assertThat(result).hasSize(1);
			assertThat(result.iterator().next()).containsEntry("name", "Alice");
		}
	}

	@Test
	void testParameterWithCollection() {
		try (DuckDb db = new DuckDb(dataSource)) {
			db.sql("DROP TABLE IF EXISTS test_table").execute();
			db.sql("CREATE TABLE test_table(id INTEGER)").execute();
			db.sql("INSERT INTO test_table VALUES (1), (2), (3)").execute();
			var stmt = db.sql("SELECT * FROM test_table WHERE id IN (:id1, :id2)");
			stmt.parameter("id1", 1);
			stmt.parameter("id2", 3);
			var result = stmt.executeQueryAll(rs -> rs.intValue(1));
			assertThat(result).containsExactlyInAnyOrder(1, 3);
		}
	}

	@Test
	void testClose() {
		DuckDb db = new DuckDb(dataSource);
		db.close();
		assertThatCode(db::close).doesNotThrowAnyException();
	}
}
