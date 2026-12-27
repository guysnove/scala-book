---
chapter: 7
lesson: 1
---

# Projects, sbt and dependencies

## Professional project organization

### How the project is organized

{{diagram 07-004}}

The project is organized by responsibility. `core` holds the business logic: model, parsing, rules, processing and summaries. It’s pure: no files, no logging, no configuration. That makes it easy to test, and reusable. `app` holds the edges: reading configuration and files, logging, writing reports, and Main. `app` depends on core, never the other way round. The build definition and plugins sit at the top. Sample input data, the continuous integration scripts, and documentation: a README saying how to build and run it, and a code review checklist. A new team member should be productive within an hour.

## sbt in depth

### One build, two modules

{{code 07/txn-processor/build.sbt 1-31}}

`ThisBuild` settings apply to every module: the organization, an invented one, the Scala version, and the version number. SemanticDB, a compiler plugin that records what every name refers to; Scalafix needs it. The version is fixed to one that supports Scala 2.13.18. `commonSettings` is just a Scala value: a sequence of settings shared by both modules.

Compiler options to warn about deprecated features and unused imports, and `ScalaTest` for tests only: `% Test` means it never ships with the application. And a setting computed from the environment: when the variable CI is set, as on a build server, warnings become errors. Developers get warnings; the build server enforces them. The core module: a folder, the common settings, and a name.

### The app module

{{code 07/txn-processor/build.sbt 32-44}}

The app module `dependsOn` core: it can use core’s classes, and sbt builds core first. Its libraries: Typesafe Config for configuration files, scala logging and Logback for logging. `%%` adds the Scala version to the library name, for Scala libraries; a single `%` is for Java libraries. Run settings: fork, so the application runs in its own Java process; run from the project root, where the data folder is; and the main class. Assembly settings for packaging: the main class and the JAR’s name. And root aggregates both modules, so sbt test at the top tests everything.

{{output 07-007}}

sbt projects lists them: app, core, and root, the current one, marked with a star. Any command can target one module, like `core/test`, or all of them through `root`.

### Settings, tasks and scopes

|  | What it is | Examples |
|---|---|---|
| setting | a value, worked out once when the build loads | `scalaVersion`, `libraryDependencies`, `name` |
| task | work, done each time you ask | `compile`, `test`, `run`, `assembly`, `scalafmt` |
| scope | where a key applies: module / configuration / task | `app / Compile / mainClass`, `Test` |
| commands to explore | look around in any build | `projects`, `show app/libraryDependencies`, `inspect`, `~test` |

Three ideas explain sbt. A setting is a value, worked out once when the build loads. A task is work, done each time you ask for it. And keys have a scope: `app / Compile / mainClass` means “in the app module, when compiling, the main class”. The `~` in `~test` runs the task again every time you save a file.

## Dependencies and multi-module builds

### Plugins: tools for the build

{{code 07/txn-processor/project/plugins.sbt 1-5}}

Plugins add tasks to sbt itself, and live in `project/plugins.sbt`. Scalafmt for formatting, Scalafix for automated fixes, sbt assembly for packaging, and the dependency tree plugin, which shows where every library comes from. Plugins are tools for building; they’re not part of your application.

### What a version number promises

| In version `1.4.3` | Name | It changes when… |
|---|---|---|
| 1 | major | something may break |
| 4 | minor | there are new features, still compatible |
| 3 | patch | bugs are fixed, and nothing else |

Every dependency is three parts: organization, name, and version. Versions usually follow semantic versioning: three numbers. The first is the major version: when it changes, something may break. The minor version adds features, staying compatible. And the patch version only fixes bugs. Libraries depend on other libraries, called transitive dependencies. When two of them want different versions of the same library, only one can be on the class path, so sbt picks the newest, and the others are evicted.

That’s usually safe within the same major version. When it isn’t, the dependency tree tells you exactly who wanted what. Spark projects, with hundreds of transitive dependencies, depend on this skill.

{{output 07-011}}

First come app’s direct dependencies: the Scala library, ScalaTest (for tests only), Config, scala-logging and Logback. Then the tree. Logback brings Logback core, and SLF4J, the standard Java interface for logging. `app` depends on our own `core` module.

And look at the evictions. scala-logging was built against an older SLF4J, 1.7, and an older Scala reflect. Both were evicted by the newer versions that other libraries need. Here that’s fine, but now you know how to find it when it isn’t.

### Why two modules?

| One big module | `core` and `app` |
|---|---|
| business logic mixed with files and logging | `core` is pure, `app` is the edges |
| tests need real files and settings | the tests of `core` are fast and need no files |
| nothing can be used again on its own | `core` can be published and used elsewhere |
| any change rebuilds everything | the compiler enforces the direction: `core` can’t use `app` |

Why split the project? In one big module, business logic mixes with files and logging, tests need real files, and nothing is reusable. With core and app, the business logic is pure and tested in milliseconds. `core` could be published as a library and reused, for instance by a Spark job in Part 2, with the same rules. And the build enforces the direction: if anyone tries to use app from core, it won’t compile.

{{ask 07-014}}
