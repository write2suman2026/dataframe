# Dataframe

A dataframe utility for SIM, powered by DuckDB. Works with all formats supported by DuckDB

## Get started

In your `pom.xml`, add the following dependency.

```xml
<dependency>
  <groupId>com.geaerospace</groupId>
  <artifactId>sim-dataframe</artifactId>
  <version>${sim-dataframe.version}</version>
</dependency>
```

> #### Compatibility with Docker images
> DuckDB, and many of its extensions, relies on `glibc`. This makes it incompatible with Alpine Linux which ships with `musl` instead of `glibc`. You may have to switch to a different system (such as Ubuntu) to use this library.

### Downloading DuckDB extensions at build time

By default, DuckDB automatically downloads necessary extensions at runtime on its first usage. However, you may want to avoid runtime downloads by packing the extensions at build time.

> The default location where extensions are downloaded is `~/.duckdb`. You can customize this using the following SQL statement.
>
> ```sql
> SET extension_directory = '/app/.duckdb'
> ```

There are many ways to do this, some of which are listed below for your reference.

- [Installing Extensions (DuckDB docs)](https://duckdb.org/docs/stable/extensions/installing_extensions.html)
- [Advanced Installation methods](https://duckdb.org/docs/stable/extensions/advanced_installation_methods)
- Using the following Java script:
  
  ```java
  void main() {
    try (final var connection = DriverManager.getConnection("jdbc:duckdb:");
      final var statement = connection.createStatement()) {
      statement.execute("install rusty_sheet from community");
      var rs = statement.executeQuery("select install_path from duckdb_extensions() where extension_name = 'rusty_sheet'");
      rs.next();
      var installPath = rs.getString(1);
      System.out.println(installPath);
    } catch (Exception e) {
      throw new RuntimeException("Failed to install rusty sheet extension", e);
    }
  }
  ```

  Run this with `java --enable-preview --source 21 -m java.sql -cp duckdb_jdbc.jar ExtensionDownloader.java`

  You'll need DuckDB JDBC driver on classpath for this to work.


## Usage

SIM Dataframe provides a DSL on top of SQL to interact with DuckDB.

### Reading a value from Parquet file

```java
try (var db = new DuckDb(dataSource)) {
  final var result = db
    .sql("select #2 from read_parquet('kv.parquet') where #1 = 123")
    .executeQuery(r -> r.stringValue(1));
  System.out.println(result);
}
```

> You can read [other formats](https://duckdb.org/docs/stable/data/overview) supported by DuckDB.

### Reading a value from Excel file

```java
try (var db = new DuckDb(dataSource)) {
  final var txnId = db
    .sql("select #2 from read_sheet('ETI.xlsx', sheet = 'Summary', range = 'D1:D1',analyze_rows=1000000) where #1 = 'Transaction ID:'")
    .executeQuery(r -> r.longValue(1));
  System.out.println(txnId);
}
```

> #### Use functions to read files
> 
> Although you can simply pass the file location and DuckDB can infer the appropriate extension to use, it is strongly recommended to explicitly use the specific functions, such as `read_parquet`, `read_xlsx`, and so on.

### Using named parameters in SQL

You can use named parameters in the statements.

```java
try (var db = new DuckDb(dataSource)) {
  var fileContext = new LocalFileContext("ETI.xlsx");
  final var txnId = db
    .sql("select #2 from read_sheet(:file, sheet = :sheet, range = :range,analyze_rows=1000000) where #1 = :filter")
    .parameter("file", fileContext)
    .parameter("sheet", "Summary")
    .parameter("range", "D1:D1")
    .parameter("filter", "Transaction ID:")
    .executeQuery(r -> r.longValue(1));
  System.out.println(txnId);
}
```

> #### `FileContext`
> 
> Although, you can pass the path of a file directly, `FileContext` provides a useful abstraction to handle more than local files, for example, an `S3TempFileContext` can accept the S3 URL and return the path for use transparently. Similarly, an `InMemoryFileContext` can accept a byte array and return the path for use in SQL statements. The implementations of `FileContext` can take care of downloading the file and cleaning it up later.
>
> For now, SIM Dataframe ships with a `LocalFileContext` to work with local files.

### Reading entire sheet

```java
record Engine(
    String esn,
    LocalDateTime deliveryDate,
    boolean inContract,
    int asvn,
    float ecsn,
    double ecsv,
    long etsn) {

  static final DuckDbResultMapper<Engine> MAPPER = r -> new Engine(
    r.stringValue(1),
    r.dateTimeValue(2),
    r.booleanValue(7),
    r.intValue(8),
    r.floatValue(10),
    r.doubleValue(11),
    r.longValue(12)
  );
}

var fileContext = new LocalFileContext("ETI.xlsx");

try (var db = new DuckDb(dataSource)) {
  db
    .sql("create table engine as select * from read_sheet(:file, sheet = :sheet, header = true,analyze_rows=1000000)")
    .parameter("file", fileContext)
    .parameter("sheet", "Engine")
    .execute();
  final Collection<Engine> engines = db
    .sql("select * from engine")
    .executeQueryAll(Engine.MAPPER);
  engines.forEach(System.out::println);
} finally {
  fileContext.cleanUp();
}
```

> #### Performance tip
> 
> If you're reading multiple times from a dataset, or reading a large dataset, it is recommended to create a table from the dataset and work with the table subsequently to improve the performance.

More usage examples are available under [tests](./src/test/java/com/geaerospace/dataframe/duckdb).

## Platform management

The artifacts are published through Codebuild managed by a Cloudformation stack.

### Creating the stack

You can provision a new codebuild with the following command.

```sh
aws cloudformation create-stack --stack-name av-csa-ng-sim-dataframe-stack --template-body file://platform/codebuild/stack.yml --role-arn arn:aws:iam::395527390279:role/av-csa-ng-cloudformation-role --region us-east-1
```

### Configuring the webhook on CodeBuild

The following command configures the webhook on CodeBuild.

```sh
aws codebuild create-webhook --cli-input-yaml file://platform/codebuild/create-webhook.yml --region us-east-1
```

### Updating the stack

- To update the configurations, edit the corresponding [stack](./platform/codebuild/stack.yml) file.
- To update the stack lifecycle and configurations, changes go into the [codebuild template](https://github.com/ge-aero/ngtm-sim-infra-operations/blob/dev/platform/codebuild/template/sim-codebuild-v4-event-based.yaml).

After your changes are merged, you can update the pipeline.

```sh
aws cloudformation update-stack --stack-name av-csa-ng-sim-dataframe-stack --template-body file://platform/codebuild/stack.yml --role-arn arn:aws:iam::395527390279:role/av-csa-ng-cloudformation-role --region us-east-1
```