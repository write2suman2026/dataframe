package com.geaerospace.dataframe.duckdb;

import com.geaerospace.dataframe.duckdb.internal.ParametrizedSqlParser;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.sql.DataSource;

public final class DuckDb implements AutoCloseable {

	private final Connection connection;
	private ParametrizedStatement statement;

	/**
	 * Initializes core DuckDB SQL macros on the provided {@link Connection}.
	 * <p>
	 * This consumer defines and registers a set of reusable SQL macros for the session.
	 * Each macro is added as a separate SQL statement and executed in a batch for efficiency.
	 * </p>
	 *
	 * <p>Macros initialized by default:</p>
	 * <ul>
	 *   <li><b>cast_to_date(date_value):</b> Converts a date or Excel serial number to MM/DD/YYYY format.</li>
	 *   <li><b>cast_to_boolean(numeric_value):</b> Returns 'TRUE' if the value is '1', else 'FALSE'.</li>
	 * </ul>
	 *
	 * <p>
	 * To add more macros, append their SQL definitions to the <code>macroSqls</code> array.
	 * This method should be called once per connection to ensure all required macros are available.
	 * </p>
	 *
	 */
	public static Consumer<Connection> CORE_MACRO_INITIALIZER = connection -> {
		String[] macroSqls = {
			/* language=SQL */
			"""
			CREATE OR REPLACE MACRO cast_to_date(date_value) AS (
				STRFTIME(COALESCE(
					DATE '1899-12-30' + TRY_CAST(date_value AS INT),
					CAST(strptime(date_value, '%m/%d/%Y') AS DATE)
				), '%m/%d/%Y')
			)
			""",
			/* language=SQL */
			"""
			CREATE OR REPLACE MACRO cast_to_boolean(numeric_value) AS (
				CASE
				WHEN typeof(numeric_value) = 'BOOLEAN' THEN numeric_value
				WHEN numeric_value = '1' THEN 'TRUE'
				ELSE 'FALSE'
				END
			)
			"""
			// Add more macro SQL strings here as needed
		};
		try (Statement stmt = connection.createStatement()) {
			for (String sql : macroSqls) {
				stmt.addBatch(sql);
			}
			stmt.executeBatch();
		} catch (Exception e) {
			throw new DuckDbException(e);
		}
	};

	public DuckDb(Connection connection) {
		this.connection = connection;
	}

	public DuckDb(Supplier<Connection> connectionSupplier) {
		this(connectionSupplier.get());
	}

	public DuckDb(DataSource dataSource) {
		this(() -> {
			try {
				return dataSource.getConnection();
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		});
	}

	/**
	 * Initializes a DuckDb instance with a {@link DataSource} and an optional connection consumer.
	 * <p>
	 * The provided {@code connectionConsumer} allows users to perform custom initialization logic
	 * on the connection, such as registering macros (e.g., {@link #CORE_MACRO_INITIALIZER}) or any
	 * other setup required for their use case.
	 * </p>
	 *
	 * @param dataSource the {@link DataSource} to obtain connections from
	 * @param connectionConsumer an optional {@link Consumer} to initialize the connection
	 * @throws DuckDbException if a connection cannot be obtained or initialization fails
	 */
	public DuckDb(DataSource dataSource, Consumer<Connection> connectionConsumer) {
		this(() -> {
			try {
				final Connection conn = dataSource.getConnection();
				connectionConsumer.accept(conn);
				return conn;
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		});
	}

	public ParametrizedStatement sql(String sql) {
		this.statement = new ParametrizedStatement(connection, sql);
		return statement;
	}

	public static final class ParametrizedStatement implements AutoCloseable {

		private final PreparedStatement statement;
		private final Map<String, List<Integer>> indicesByParameterName;

		ParametrizedStatement(final Connection connection, final String rawSql) {
			final var parser = new ParametrizedSqlParser(rawSql);
			final String parsedSql = parser.parsedSql();
			indicesByParameterName = parser.indicesByParameterName();
			try {
				statement = connection.prepareStatement(parsedSql);
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}

		public static ParametrizedStatement builder(final Connection connection, final String rawSql) {
			return new ParametrizedStatement(connection, rawSql);
		}

		private List<Integer> findIndicesByParameterName(final String parameterName) {
			if (indicesByParameterName.isEmpty()) {
				throw new IllegalArgumentException("No parameters in the query");
			}

			final List<Integer> indices = indicesByParameterName.get(parameterName);
			if (Objects.isNull(indices)) {
				throw new IllegalArgumentException("Parameter not found: " + parameterName);
			}

			return indices;
		}

		public ParametrizedStatement parameter(String name, Object value) {
			for (Integer index : findIndicesByParameterName(name)) {
				try {
					statement.setObject(index, value);
				} catch (SQLException e) {
					throw new DuckDbException(e);
				}
			}
			return this;
		}

		public ParametrizedStatement parameter(String name, Object value, int targetSqlType) {
			for (Integer index : findIndicesByParameterName(name)) {
				try {
					statement.setObject(index, value, targetSqlType);
				} catch (SQLException e) {
					throw new DuckDbException(e);
				}
			}
			return this;
		}

		public ParametrizedStatement parameter(String name, Collection<?> values, String type) {
			try {
				final Array array = this.statement.getConnection().createArrayOf(type, values.toArray());
				for (Integer index : findIndicesByParameterName(name)) {
					statement.setObject(index, array);
				}
				return this;
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}

		public ParametrizedStatement parameter(String name, FileContext value) {
			for (Integer index : findIndicesByParameterName(name)) {
				try {
					statement.setObject(index, value.stringify());
				} catch (SQLException e) {
					throw new DuckDbException(e);
				}
			}
			return this;
		}

		public <S> S executeQuery(DuckDbResultMapper<S> mapper) {
			try {
				final var rs = new DuckDbResult(statement.executeQuery());
				return mapper.mapResult(rs.first());
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}

		public <S> Collection<S> executeQueryAll(DuckDbResultMapper<S> mapper) {
			try {
				final var rs = new DuckDbResult(statement.executeQuery());
				final var collection = new ArrayList<S>();
				while (rs.next()) {
					collection.add(mapper.mapResult(rs));
				}
				return collection;
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}

		public boolean execute() {
			try {
				return statement.execute();
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}

		@Override
		public void close() {
			try {
				statement.close();
			} catch (SQLException e) {
				throw new DuckDbException(e);
			}
		}
	}

	@Override
	public void close() {
		try {
			connection.close();
			if (Objects.nonNull(statement)) {
				statement.close();
			}
		} catch (Exception e) {
			throw new DuckDbException(e);
		}
	}
}
