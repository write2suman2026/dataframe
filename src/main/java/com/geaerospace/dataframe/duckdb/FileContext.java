package com.geaerospace.dataframe.duckdb;

import java.nio.file.Path;

public interface FileContext {

	Path path();

	default String stringify() {
		return path().toAbsolutePath().toString();
	}

	boolean cleanUp();
}
