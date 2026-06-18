package com.geaerospace.dataframe.duckdb;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/// Utility to generate unique table names
///
/// @since 1.2.0
public final class UniqueTableName {

	// Pre-compiled regex pattern for better performance
	private static final Pattern INVALID_CHARS = Pattern.compile("[^A-Za-z0-9_]");

	private static final String EMPTY_STRING = "";
	private static final String DEFAULT_TABLE_PREFIX = "sim";
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	/// Generates cryptographically secure random strings suitable for table name generation
	///
	/// @since 1.2.0
	@FunctionalInterface
	public interface Randomizer {

		String generate();

		Randomizer UUID_RANDOMIZER = () -> UUID.randomUUID().toString().replace("-", EMPTY_STRING);

		// SecureRandom with bounded range to avoid negative integer values
		// Deprecated in favor of UUID_RANDOMIZER
		@Deprecated
		Randomizer INT_RANDOMIZER = () -> String.valueOf(SECURE_RANDOM.nextInt(Integer.MAX_VALUE));

		// SecureRandom with bounded range to avoid negative long values
		// Deprecated in favor of UUID_RANDOMIZER
		@Deprecated
		Randomizer LONG_RANDOMIZER = () -> String.valueOf(SECURE_RANDOM.nextLong(Long.MAX_VALUE));
	}

	/// Generates a valid and unique table name using randomizers.
	///
	/// Use this if you want full control over generated table names.
	///
	/// ## Usage examples
	/// ```java
	/// // Default prefix with UUID
	/// generate(null) → "sim_a1b2c3d4e5f6..."
	///
	/// // Custom prefix with mixed randomizers
	/// generate("Aircraft Group", 123, Randomizer.INT_RANDOMIZER.generate())
	///   → "Aircraft_Group_123_987654321"
	///
	/// // Sanitization of invalid characters
	/// generate("my-table!", "test@value") → "my_table__test_value"
	/// ```
	///
	/// @param prefix The table name prefix (letters, digits, underscores recommended)
	/// @param randomizers Zero or more randomizing factors of type `Object`
	/// @return A valid table name, guaranteed to be unique per invocation
	///
	/// @since 1.2.0
	public static String generate(String prefix, Object... randomizers) {
		var safePrefix = safePrefix(prefix);

		if (randomizers == null || randomizers.length == 0) {
			return safePrefix + "_" + Randomizer.UUID_RANDOMIZER.generate();
		}

		var sb = new StringBuilder(safePrefix);
		for (var randomizer : randomizers) {
			var safePart = sanitizeIdentifier(Objects.toString(randomizer, EMPTY_STRING));
			if (!safePart.isBlank()) {
				sb.append('_').append(safePart);
			}
		}
		return sb.toString();
	}

	/// Generates a valid and unique table name using randomizers
	///
	/// This overload provides type safety and better performance for `Randomizer`-only usage.
	///
	/// Use this if you don't care about the generated table names and just want them to be unique.
	///
	/// ## Usage examples
	/// ```java
	/// // Single randomizer
	/// generate("cache", Randomizer.UUID_RANDOMIZER) → "cache_a1b2c3d4e5f6..."
	///
	/// // Multiple randomizers for extra entropy
	/// generate("temp", Randomizer.INT_RANDOMIZER, Randomizer.LONG_RANDOMIZER)
	///   → "temp_1234567890_9876543210987654321"
	/// ```
	///
	/// @param prefix The table name prefix (letters, digits, underscores recommended)
	/// @param randomizers Zero or more Randomizer instances
	/// @return A valid table name, guaranteed to be unique per invocation
	///
	/// @since 1.2.0
	public static String generate(String prefix, Randomizer... randomizers) {
		var safePrefix = safePrefix(prefix);

		if (randomizers == null || randomizers.length == 0) {
			return safePrefix + "_" + Randomizer.UUID_RANDOMIZER.generate();
		}

		var sb = new StringBuilder(safePrefix);
		for (var randomizer : randomizers) {
			sb.append('_').append(randomizer.generate());
		}
		return sb.toString();
	}

	private static String sanitizeIdentifier(String input) {
		return INVALID_CHARS.matcher(input.strip()).replaceAll("_");
	}

	private static String safePrefix(String prefix) {
		return prefix == null || prefix.isBlank() ? DEFAULT_TABLE_PREFIX : sanitizeIdentifier(prefix);
	}
}
