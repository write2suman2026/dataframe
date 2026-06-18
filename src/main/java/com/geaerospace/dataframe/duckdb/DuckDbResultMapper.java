package com.geaerospace.dataframe.duckdb;

@FunctionalInterface
public interface DuckDbResultMapper<S> {

	S mapResult(DuckDbResult r);
}
