# REST Assured Migration Proposal: SyncSphere Solutions

Prepared By: Mariam Adel
Reviewed By: Aisha Khan, QA Engineering Lead

This proposal covers three things: why we are moving the API test suite from Postman to REST Assured, what the BDD style looks like for anyone reading it for the first time, and how a single request is configured in Java. It ends with a mapping between the Postman terms we already use and their REST Assured equivalents, so the team can read the new code without translating it in their heads.

## 1. Tool Comparison (Postman vs. REST Assured)

Two terms come first, because the rest of this section depends on them.

- A Postman workspace is the shared container that holds our collections, environments, mock servers and API definitions. It decides where a collection lives and who on the team can see or edit it. It is a place where tests are organized, not a place where they run.
- Global variables are values defined once for a whole workspace and made available to every collection, request and environment inside it. A base URL or an auth token is the usual example. They are stored in Postman itself and resolved by name at run time, which means the value a test picks up depends on the workspace it was opened in, and none of it lives in our repository.

With those defined, here are the two differences that decide how the tests behave in a pipeline.

1. Where the tests run, and what has to be installed to start them.
   In Postman the collection is a document, and something outside Postman has to execute it. In a pipeline that means adding Newman or the Postman CLI as an extra step, exporting the collection and an environment file, and keeping that export in sync with whatever a teammate last changed in the app. REST Assured is a library inside the Maven project, so the tests are compiled and run by the same build that compiles the application. A single `mvn test` runs them on the same machine and the same Java version as the rest of the build, with no export step in between and nothing extra to install.

2. What sits in version control, and what a reviewer can actually review.
   A Postman collection is a JSON file edited through a graphical interface. Diffs are large and hard to read, merges go wrong quietly, and the environment values the tests depend on are not in the repository at all. REST Assured tests are ordinary `.java` files. They are reviewed in a pull request line by line, they compile before they run so a typo becomes a build failure instead of a failed request at two in the morning, and everything a test needs is either in the code or in a properties file that is versioned with it.

One more difference is worth knowing even though it is not strictly about the pipeline. A Postman test is a JavaScript snippet typed into a Tests tab and executed inside Postman's sandbox, while a REST Assured test is Java, so it can call any helper the team has already written.

## 2. BDD Syntax Guide (Given/When/Then)

BDD stands for Behavior Driven Development. It is a way of writing tests so that each one describes the behaviour being checked in the order a person would say it out loud: the starting conditions, the action taken, and the result expected. Read together, the method name and the body should describe the system rather than list HTTP calls.

REST Assured borrows those three words as keywords in the chain, and each one has a fixed job.

- Given: the setup. Everything the request needs before it is sent belongs here: the base URI, headers, query parameters, the request body, authentication. Nothing leaves the machine while we are still inside given.
- When: the action. This is the one line that sends the request, usually `post`, `get`, `put` or `delete` with a resource path. There is exactly one of these per test.
- Then: the result. The response comes back here, and this is where the checks belong: status code, a field in the body, a header. In the proof of concept that accompanies this proposal the then block is deliberately empty, because the goal at this stage is only to show that the request can be built and sent.

## 3. Structural Differences (BDD vs Non-BDD)

REST Assured can express the same request in two styles, and both are valid Java. Ours will use the BDD style, so it is worth being explicit about how the two differ.

1. One chain against several statements.
   The BDD style is a single fluent chain, `given().when().post().then()`, where `when()` and `then()` act as separators that mark the move from setup to action to check. The non-BDD style builds a `RequestSpecification` object across several statements, stores it in a variable, and then calls `post` on that variable. The request is the same, but the reader follows a chain instead of tracking a variable.

2. Where the assertions live.
   In the BDD style the check sits inside the same chain, after `then()`, for example `.statusCode(201)` or `.body("id", notNullValue())`. In the non-BDD style the call returns a `Response` object that is kept in a variable, and the checks are written afterwards as ordinary JUnit assertions on `response.getStatusCode()`, or with Hamcrest matchers. The assertion is either part of the sentence or a separate paragraph that follows it.

3. What a reader needs to know to follow the test.
   The BDD style uses the Gherkin words, so a product owner or a junior tester can follow given, when, then and still understand what the test does. The non-BDD style only has method names, so reading it requires knowing the library. This is why we are standardizing on the BDD style for the migration.

REST Assured is described as a Java DSL, which stands for Domain Specific Language. It is not a separate language and it does not generate code. It is an ordinary Java library whose classes and methods were designed for one narrow domain, describing and checking HTTP requests. The methods are named as verbs a tester would use, `given`, `when`, `post`, `then`, `statusCode`, and each one returns an object the next call can chain onto, so the code reads close to English while remaining plain Java. That is what makes it a DSL embedded in Java: the vocabulary is small and specific to API testing, and as soon as a test needs something the vocabulary does not cover, we drop back into normal Java.

## 4. Terminology Mapping & Conclusion

Almost everything we do in Postman has a direct equivalent in the new framework. The mapping below is the one I will use when we port the first collections.

| Postman | REST Assured |
| --- | --- |
| Collection | A test class or test suite under `src/test/java` |
| A single request | `given().when().post("/path")` |
| Environment | A properties file or a config class per environment |
| Global variable | A constant or a base URI set once in a shared specification |
| Headers tab | `.header()` or `.contentType()` |
| Params tab (query) | `.queryParam("name", "value")` |
| Raw body | `.body(new File("..."))`, or a POJO serialized to JSON |
| Tests tab snippet | Assertions placed after `then()` |
| Pre-request script | Code inside `given()`, or a `@Before` method |
| Collection Runner | `mvn test` |
| Newman in the pipeline | Maven Surefire inside the same build |

Conclusion.

The built-in JavaScript snippets in Postman are convenient for the checks Postman anticipated: compare a value, check a status code, save a variable for the next request. Past that point they become a constraint. Those snippets run inside Postman's sandbox, which exposes a fixed set of libraries, so anything that needs a database driver, a parser the sandbox does not ship, a shared helper, or a call into our own service code has to be worked around inside the collection. The logic lives as strings inside a JSON document, so it is not compiled, not type checked, not refactored by the IDE, and not covered by unit tests. Copying the same helper into twenty requests is the normal outcome, and a mistake in it is found at run time, on whichever request happens to hit it first.

Custom Java methods remove those limits. A helper written once as a Java method is called from every test, it is compiled so mistakes surface during the build, it can use any library Maven can pull in, it can be debugged in IntelliJ with a breakpoint and a stack trace, and it can have its own unit tests. When the registration flow changes, we edit one method instead of searching through snippets scattered across a collection. That is the practical reason for the migration: our test logic becomes something we can build on instead of something we retype.
