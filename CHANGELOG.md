# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).


## [2.0.0] - 2025-12-15

### Added
- Added 'Rusty sheet' extension for reading the Excel files, 
- instead of using old 'Excel' extension

## [1.2.0] - 2025-08-19

### Added

- Version check to avoid artifact override on Artifactory
- `UniqueTableName` utility for generating unique table names

### Changed

- Upgrade DuckDB from `1.2.0` to `1.3.2.0`

### Fixed

- Code examples on usage

## [1.1.1] - 2025-07-01

### Added

- `CORE_MACRO_INITIALIZER` for DuckDB connections
- Support for passing a `Consumer<Connection>` with `DataSource` to customize connection initialization (e.g., macro registration)

## [1.1.0] - 2025-03-24

### Added

- New methods in `DuckDbResult` that accept a `Supplier` to return an alternative value instead of throwing an exception

## [1.0.0] - 2025-03-19

### Added

- DSL for working with DuckDB JDBC driver
- Named parameter support for SQL statements
- `FileContext` to generalize working with files, and byte arrays

### Fixed

- Date parsing with DuckDB core
