package com.geaerospace.dataframe.duckdb;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public record LocalFileContext(Path path) implements FileContext {

	public LocalFileContext(String path) {
		this(Paths.get(path));
	}

	@Override
	public boolean cleanUp() {
		try {
			return Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new FileContextException(e);
		}
	}
}
