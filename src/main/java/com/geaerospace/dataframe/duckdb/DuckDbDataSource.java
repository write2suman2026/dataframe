package com.geaerospace.dataframe.duckdb;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;

public enum DuckDbDataSource {
	INSTANCE;

	public static final String CONNECTION_URL = "jdbc:duckdb:";

	private final HikariDataSource dataSource;

	DuckDbDataSource() {
		dataSource = new HikariDataSource();
		dataSource.setJdbcUrl(CONNECTION_URL);
	}

	public DataSource dataSource() {
		return dataSource;
	}
}
