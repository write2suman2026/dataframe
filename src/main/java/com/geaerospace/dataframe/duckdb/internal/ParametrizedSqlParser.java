package com.geaerospace.dataframe.duckdb.internal;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * Parses parametrized SQL strings in SQL statements with wildcards
 */
public record ParametrizedSqlParser(String rawSql, Map<String, List<Integer>> indicesByParameterName) {

	public ParametrizedSqlParser(String rawSql) {
		this(rawSql, new HashMap<>());
	}

	public String parsedSql() {
		int length = rawSql.length();
		boolean inSingleQuote = false;
		boolean inDoubleQuote = false;
		boolean inSingleLineComment = false;
		boolean inMultiLineComment = false;
		boolean inDoubleColon = false;
		int index = 1;

		// using StringBuffer here since it is thread-safe
		final StringBuffer parsedSql = new StringBuffer(length);
		for (int i = 0; i < length; i++) {
			char c = rawSql.charAt(i);
			if (inSingleQuote) {
				if (c == '\'') {
					inSingleQuote = false;
				}
			} else if (inDoubleQuote) {
				if (c == '"') {
					inDoubleQuote = false;
				}
			} else if (inMultiLineComment) {
				if (c == '*' && rawSql.charAt(i + 1) == '/') {
					inMultiLineComment = false;
				}
			} else if (inDoubleColon) {
				if (!Character.isJavaIdentifierStart(c)) {
					inDoubleColon = false;
				}
			} else if (inSingleLineComment) {
				if (c == '\n') {
					inSingleLineComment = false;
				}
			} else {
				if (c == '\'') {
					inSingleQuote = true;
				} else if (c == '"') {
					inDoubleQuote = true;
				} else if (c == '/' && rawSql.charAt(i + 1) == '*') {
					inMultiLineComment = true;
				} else if (c == '-' && rawSql.charAt(i + 1) == '-') {
					inSingleLineComment = true;
				} else if (c == ':' && rawSql.charAt(i + 1) == ':') {
					inDoubleColon = true;
				} else if (c == ':' && i + 1 < length && Character.isJavaIdentifierStart(rawSql.charAt(i + 1))) {
					int j = i + 2;
					while (j < length && Character.isJavaIdentifierPart(rawSql.charAt(j))) {
						j++;
					}
					String name = rawSql.substring(i + 1, j);
					c = '?';
					i += name.length();

					List<Integer> indices = indicesByParameterName.computeIfAbsent(name, k -> new LinkedList<>());
					indices.add(index);

					index++;
				}
			}
			parsedSql.append(c);
		}

		return parsedSql.toString();
	}
}
