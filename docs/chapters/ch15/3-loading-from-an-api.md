---
chapter: 15
lesson: 3
---

# Loading from an API

## The parts of an API call

| Part | What it is | Here |
|---|---|---|
| address and method | a URL for a thing, and a verb: GET reads | `GET /api/v1/products` |
| query parameters | options in the URL | `page`, `page_size`, `updated_since` |
| headers | who you are, what you send | `Authorization: Bearer <token>` |
| status code | 2xx: fine, 4xx: your mistake, 5xx: their problem | 200, 401, 429, 503 |
| body | the answer, usually JSON | page, number of pages, total, data |

API ingestion. A REST API exposes things at URLs, and you use HTTP verbs on them: for ingestion, almost always GET. Options go in query parameters: our page number, page size, and an updated since filter. Headers carry metadata, including your credentials. The status code says what happened: two hundreds mean success, four hundreds mean your request was wrong, five hundreds mean the server had a problem. And the body is usually JSON.

## How do they know it is you?

| Method | How it works | Store the secret in |
|---|---|---|
| API key / bearer token | send a token in a header on every call | a secret store → env variable |
| OAuth 2.0 client credentials | exchange an id + secret for a short-lived access token | secret store; refresh tokens in code |
| Username + password (JDBC) | the database checks them on connect | secret store; least-privilege, read-only user |
| Managed identity / IAM role | the platform proves who your job is; no secret at all | nothing to store: preferred in the cloud |

How do sources know it’s you? Our API uses a bearer token, sent in a header with every call. Many APIs use OAuth 2: you exchange a client id and secret for a short lived access token. Databases check a user name and password; give the ingestion user read only access to just what it needs. And in the cloud, prefer managed identities, where the platform vouches for your job and there’s no secret to leak at all. We’ll use one in the Azure chapters. Whatever the method: never in code, never in git.

## An API that misbehaves on purpose

{{code 15/ingestion/src/main/scala/ingest/MockApi.scala 32-43}}

To see all of this without a real company’s API, `MockApi` runs a small one locally, built on the HTTP server that comes with Java. It behaves like real APIs do. No valid bearer token: 401. Every fourth request is rate limited: 429, with a Retry After header of one second. And the first request for page 7 fails with 503, service unavailable. Otherwise, it returns one page of products, with the total number of pages and records, which we’ll use to reconcile.

{{output 15-024}}

With curl, no token: 401. With the token from the environment, it gives page 2, with two products per page: page 2 of 617, 1,234 products in total, and the data array.

## What should you try again?

{{sim retry}}

Which failures to retry? Client errors, four hundreds, mean your request is wrong: a bad token, a missing page. Retrying can’t fix them, so fail at once, with a clear message. 429 means slow down: wait as long as Retry After says. Server errors and network problems are often temporary: retry with exponential backoff, waiting longer each time, and give up after a few attempts. Only retry calls that are safe to repeat, like GET.

## A client that waits politely

{{code 15/ingestion/src/main/scala/ingest/ApiClient.scala 12-42}}

`ApiClient.GET`. A 200 returns the body. A 429 sleeps for Retry After seconds, and tries again. After a 5xx error, it waits longer each time: 500 milliseconds, then one second, then two. Anything else, or too many attempts, throws an error with the status and the URL.

## Continue after a crash

{{code 15/ingestion/src/main/scala/ingest/ApiClient.scala 43-52}}

`landAll` pages through the API. It starts from a state file, if one exists, so after a crash it resumes after the last page it landed. Each page is written as a raw JSON file, and only then is the state file updated. If the program dies between the two, the page is fetched again: never skipped. Writing order is what makes it safe.

{{output 15-028}}

`ApiDemo`. A wrong token gives 401: one attempt, no retry. Then all pages, with a crash simulated after five pages. On the way, two 429 answers: each time, the client waited a second and carried on. Five pages landed, and the state file says five. Run again: it resumes after page five. More rate limits, and on page 7 a 503 on the second attempt, so the backoff was one second. Eight more pages: 13 in total, 1,234 products.

{{output 15-029}}

And the API server’s own log, the other side of those calls: curl’s two calls, then the 401, and a 429 at every fourth request, each followed by a successful retry, and page 7: a 429, then the 503, then success. Every page was eventually fetched exactly once successfully.
