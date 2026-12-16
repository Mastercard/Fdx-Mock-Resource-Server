
# FDX Mock Resource Server

#### Mastercard Developer Hub for FDX APIs documentation: https://developer.mastercard.com/fdx-dev-hub/documentation

## Description
The Resource Server provides mock financial data through the existing account-resource endpoints, aligned with the FDX v6.5 response and query contracts. It supports deposit, loan, line-of-credit and investment accounts. This is a development mock, not a complete implementation or certification of every v6.5 endpoint or optional field.

> ### ⚠️ Disclaimer / Scope
> This project is a **reference / sandbox mock — not a production service** — and must not be deployed as-is.
> - It serves **static mock data** from bundled JSON files; it is not backed by real financial systems.
> - The default profile uses an **in-memory H2 database** (`ddl-auto=create`); data is recreated on each start and not persisted.
> - It **trusts the mock Authorization Server** referenced by `mock.auth.server.url` for token validation.
> - It demonstrates FDX-aligned contracts; it is not hardened for security, scale or regulatory compliance.

#### FDX Authorization Server: https://github.com/Mastercard/Fdx-Mock-Auth-Server

## Features

* **Standardized Endpoints:** The existing account-resource endpoints use the FDX v6.5 contract under the `/fdx/v6` major-version base path.
* **Secure Access:** Access to sensitive financial data is secured through authentication and authorization mechanisms, providing controlled access to authorized users only.
* **Comprehensive Data:** Retrieve various types of financial data including account lists, account details, transaction details, payment network information, and contact details for account holders.
* **Pagination & Filtering:** Account, transaction and statement endpoints support FDX-style pagination and date filtering over the bundled mock data.

## List of Endpoints
1. **Get All Account List**: `/accounts` - Returns all accounts of the consented user.
2. **Account Details**: `/accounts/{account_id}` - Returns detailed account information for a specific account ID.
3. **Transaction Details**: `/accounts/{account_id}/transactions` - Returns transaction details for a specific account ID.
4. **Payment Network Details**: `/accounts/{account_id}/payment-networks` - Returns payment network information for a specific account ID.
   * `GET /accounts/{account_id}/payment-networks/{paymentNetworkId}` - Returns every payment network (one per network type) issued for that payment network identifier.
   * `PUT /accounts/{account_id}/payment-networks/{paymentNetworkId}/revocation` - Revokes the identifier across all its network types (204).
   * `GET /accounts/{account_id}/payment-networks/{paymentNetworkId}/revocation` - Returns the identifier's lifecycle (revocation) events.
5. **Contact Details**: `/accounts/{account_id}/contact` - Returns account holder information for a specific account ID.
6. **Get All Statements**: `/accounts/{account_id}/statements` - Returns account statements information for a specific account ID.
7. **Statements Details**: `/accounts/{account_id}/statements/{statement_id}` - Returns account statements information for a specific statement ID.
8. **Customers**: `/customers` - Returns the customers (account holders) of the accounts bound to the access token, grouped by `customerId`, each with its `accounts[]` relationships. Supports `offset`/`pageKey`/`limit` pagination.
9. **Current Customer**: `/customers/current` - Returns the customer represented by the logged-in user (token `sub`). Seeded mapping: `fdxuser`/`fdxotpuser` → `customer0000002`, `fdxuser1` → `customer0000006`, `fdxuser2` → `customer0000009`; `fdxuser3` has none.
10. **Customer by ID**: `/customers/{customerId}` - Returns one customer; customers that are not holders of a consented account return **404 / code "601"** (Customer not found).

## FDX v6.5 account-resource contract

Every public request needs `Authorization: Bearer <access-token>` and a UUID
`x-fapi-interaction-id` (returned in the response). Internal `/consent` APIs retain
their consent-UI account descriptors; they are not public FDX account search APIs.

* `/accounts`: `accountIds` is a comma-separated filter intersected with the token's
  consented accounts. `resultType` is exactly `lightweight` (default) or `details`.
  Lightweight returns descriptor fields only, including account numbers and currency
  when available; details returns the full stored account subtype, matching the
  corresponding single-account response, including holdings on investment accounts.
* Accounts, transactions, statements and legacy payment-network pagination default
  to **10** records, minimum **1**, maximum **100** (larger limits are capped).
  `page.totalElements` counts the filtered results. Follow `links.next.href` or
  return `page.nextPageKey` with the same filters. Keys are opaque, not stable
  snapshots across data mutations. Results have deterministic ordering for the
  unchanged mock data. An exhausted cursor returns an empty page.
  Deprecated `offset` remains accepted as a nonnegative decimal offset; do not
  combine it with `pageKey`. Empty/malformed cursors and nonpositive limits are 400.
* On `/accounts`, `startDate`, `endDate`, `startTime`, and `endTime` are deprecated
  in v6.5 along with embedded transaction retrieval. They are still accepted and
  validated like the transaction date filters (**702**/**703**), but do not change the
  account results; retrieve transactions from the related endpoint instead.
* Transactions and statements support inclusive UTC `startDate`/`endDate` filters.
  Supply both or neither; neither returns all stored mock history, subject to pagination.
  `startTime`/`endTime` are supported as date-only aliases, as their v6.5 schemas
  reference `DateString`; actual time-of-day filtering is reserved for a future
  major release. Use exactly `YYYY-MM-DD`, not timestamps, and do not mix the two
  parameter pairs. Next links normalize aliases to `startDate`/`endDate`.
  Invalid dates return **400 / code "702"**; incomplete, mixed or reversed ranges
  return **400 / code "703"**. No matches returns a successful empty collection.
* Payment networks support `bankIdType`, comma-separated `paymentNetworkTypes`,
  and `identifierTypes` (`ACCOUNT_NUMBER`, `IBAN`, `TOKENIZED_ACCOUNT_NUMBER`).
  When `bankIdType` is omitted the response defaults to domestic bank IDs
  (`US_ABA_NUMBER` / `CA_ROUTING_NUMBER`); request `bankIdType=BIC` for SWIFT/IBAN
  networks. **422** is returned only when the requested `bankIdType` or
  `identifierTypes` are not compatible with one or more requested
  `paymentNetworkTypes`. Seed account `10001` includes an account-number ACH
  network, a tokenized identifier (`10001-tok`) issued on both US_ACH and US_RTP
  with incoming and outgoing transfer limits, and a SWIFT_WIRE BIC/IBAN network
  (`10001-swift`). Its deprecated pagination
  accepts integer `pageKey` values (and older mock opaque keys for compatibility),
  and emits integer keys. Internal account IDs are not payment-network response fields.
* `PUT .../payment-networks/{paymentNetworkId}/revocation` takes an FDX
  `RevocationRequest` (`reason` and `initiator` required; `otherReason` required when
  `reason` is `OTHER`). It returns **204**, **400 / "401"** for invalid input,
  **404 / "1107"** for an unknown identifier and **409 / "409"** when already revoked.
  Revoked networks keep being listed with `status: REVOKED`.
* Statements expose a HATEOAS link with `action: GET` and `types: ["application/pdf"]`.
  Follow it with `Accept: application/pdf` (or a compatible wildcard). Downloads
  have `Content-Type: application/pdf`; incompatible Accept types (including
  `q=0` exclusions) return **406 / code "1203"** (Content Type not Supported).
  Statement lookups are scoped to the account. Missing account or unconsented account
  is **404 / "701"**; missing statement ID is **404 / "1104"**; processing is **400 / "1300"**.
* Errors use `{ "code": "<string>", "message": "<description>" }`, not embedded
  `errorCode`/`errorMessage` fields. Header errors remain 400 and authentication
  errors remain 401. Dates serialize as `YYYY-MM-DD`, timestamps as UTC ISO 8601 strings.

Examples (using the headers above):

```http
GET /fdx/v6/accounts?accountIds=10001,20001&resultType=details&limit=1
GET /fdx/v6/accounts/10001/transactions?startDate=2019-02-26&endDate=2019-02-26&limit=1
GET /fdx/v6/accounts/10001/payment-networks?bankIdType=US_ABA_NUMBER&paymentNetworkTypes=US_ACH
GET /fdx/v6/accounts/10001/statements
GET /fdx/v6/accounts/10001/statements/40004
Accept: application/pdf
```

Representative first-page account response:

```json
{
  "page": {"totalElements": 2, "nextOffset": "1", "nextPageKey": "MQ"},
  "links": {"next": {"href": "/fdx/v6/accounts?accountIds=10001%2C20001&resultType=details&pageKey=MQ&limit=1"}},
  "accounts": [{
    "accountCategory": "DEPOSIT_ACCOUNT", "accountId": "10001",
    "accountType": "CHECKING", "status": "OPEN",
    "balanceAsOf": "2020-12-07T06:06:15.649Z",
    "currentBalance": 4984.46, "availableBalance": 4984.46
  }]
}
```

The checked-in account/transaction fixtures illustrate supported fields; optional
data not modeled or populated by this mock is not synthesized. No new v6.5
account categories, production date-retention policy or mutation-safe pagination
snapshot mechanism is implied.

## Migrating from FDX 6.4 to v6.5

If you are updating a client from the 6.4 mock, these are the changes to make:

1. **Base path** — call the account-resource endpoints under `/fdx/v6/...` (unchanged major-version base).
2. **Mandatory header** — send a UUID `x-fapi-interaction-id` on every `/fdx/v6/**` request. It is validated (invalid/missing → `400 INVALID_INTERACTION_ID`) and echoed back in the response for tracing.
3. **Consent-bound token** — use an access token that carries `fdxConsentId` and `account_id` (minted by the auth server's consent flow). The server independently re-checks the consent is `ACTIVE` on every call; a revoked/expired consent now returns `401 "A valid active consent is required"`.
4. **Pagination** — switch from `page.total` to **`page.totalElements`**; paginate with `limit` + the opaque `pageKey`/`nextPageKey` (or follow `links.next.href`). `limit` defaults to 10, max 100. `pageKey` and `offset` are mutually exclusive.
5. **Dates** — on `/accounts`, `startDate`/`endDate`/`startTime`/`endTime` are **deprecated** and no longer filter the account list. On transactions/statements, use inclusive UTC `startDate`+`endDate` (both-or-neither; a lone bound → `400 703`). `startTime`/`endTime` are accepted as date-only aliases.
6. **Error shape** — errors are FDX `{ "code", "message", "debugMessage" }` objects (no embedded `errorCode`/`errorMessage`). "Not found" is now `404` (e.g. `701` account, `1104` statement), not `400`.
7. **Field/enum renames** — `state` → `region`, `zip` is write-only, `advancesAprl` → `advancesApr`, `totalDoubleOfPayments` → `totalNumberOfPayments`.
8. **Scope-based field visibility** — responses are redacted to the granted scopes (e.g. contact/SSN/holdings are withheld without the matching scope), per account.

See the `postman/` collection + environment for ready-to-run v6.5 requests covering both happy-path and negative (400/401/403/404/422) scenarios.

## Prerequisites
1. An IDE that supports Java 17 or above (e.g., Eclipse, IntelliJ IDEA, Spring Tool Suite).
2. Java installed on your local system.
3. [Postman](https://www.postman.com/downloads/) installed on your local system.
4. Docker: [Install Docker](https://www.docker.com/products/docker-desktop/) (Required only for running in docker)

## Installation Instructions
1. Download the project from GitHub.
2. Import the project as an existing Maven project in your IDE.
3. Run the application as a Java Application.
4. Once the project is running, download the Postman collection from the resource/postman folder.
5. Import the downloaded Postman collection into Postman.
6. You can now use the imported collection to send requests to the API endpoints and observe the responses.

## Usage
### Public data authorization

Public `/fdx/v6` requests require a signed customer JWT with expiry, subject,
audience, `fdxConsentId` and account binding. Both the token scope and current
persisted consent grant must authorize data access. Supported route policy:

| Data | Required scope |
| --- | --- |
| Lightweight account search or basic single-account descriptor | `fdx:accountbasic:read` or `fdx:accountdetailed:read` |
| Account search `resultType=details` | `fdx:accountdetailed:read` |
| Contact | `fdx:customercontact:read` or `fdx:customerpersonal:read`; response fields are restricted to granted clusters |
| Payment networks (list, by identifier, revocation) | `fdx:paymentsupport:read` or deprecated `fdx:accountpayments:read` |
| Transactions | `fdx:transactions:read` |
| Statement list or PDF | `fdx:statements:read` |
| Customers (`/customers`, `/customers/current`, `/customers/{customerId}`) | `fdx:customercontact:read` or `fdx:customerpersonal:read`; fields are redacted with the same rules as contact holders |

Single-account responses are projected to basic descriptors without detailed
scope; investment holdings/open orders require `fdx:investments:read`.
Contact personal/contact/identity fields are filtered by their corresponding
granted scopes: account- and holder-level `emails`/`addresses`/`telephones`
require `fdx:customercontact:read`; holder `name`, dates and `businessCustomer`
require `fdx:customerpersonal:read`; `taxId`/`taxIdCountry`/`governmentId` and
`businessCustomer.registeredId` require `fdx:socialsecurity:read`.
Insufficient scopes return 403; a management-only token or
missing consent binding returns 401, rather than silently bypassing consent.

**Per-account authorization.** A single customer token may be bound to several
consented accounts, and each account can have its own set of granted data
clusters. Authorization is evaluated **per account**: a request to
`/accounts/{accountId}/...` is permitted only if that specific account's consent
grants the required scope. A scope consented for one account does **not**
authorize the same data on a different account — a token cannot read Account B's
statements using Account A's `fdx:statements:read` grant (such cross-account
requests return 403). The `/accounts` list endpoint authorizes against the union
of the token's consented accounts and returns only the accounts the consent
covers.

Every public request calls the trusted configured `mock.auth.server.url`
consent GET endpoint using the original bearer (no new service secret).
Non-active/expired consent, ownership rejection, or auth service/network failure
fails closed with 401. The check is uncached, with 3-second connect/read
timeouts; revocation therefore denies the next data request even while the
issued JWT itself has not expired. Internal UI `/consent` and `/user` routes
retain their separate existing authentication. This is a mock policy, not
proof of complete FAPI compliance, distributed race-free revocation or all
FDX optional-field/data-cluster implementations.

1. To run the APIs in the Resource server, you need an authorization token from the [FDX Authorization server](https://github.com/Mastercard/Fdx-Mock-Auth-Server) project. Refer to the [README file](https://github.com/Mastercard/Fdx-Mock-Auth-Server/blob/main/README.md) of the `Fdx-Mock-Auth-Server` project for details.
2. Update the authorization token in the environment variable `authorize_token`.
3. Once the valid token is updated in the environment variable, you can hit the API endpoints to get the responses.

## Instructions for Building a Docker Image
1. Uncomment the following properties from [application.properties](https://github.com/Mastercard/Fdx-Mock-Resource-Server/blob/main/src/main/resources/application.properties) so that the resource server can interact with the [FDX Authorization server](https://github.com/Mastercard/Fdx-Mock-Auth-Server) running in the docker container.
    1. mock.auth.issuer.url=http://localhost:8080
    2. mock.auth.server.url=http://fdx.mock.auth.server:8080
2. Navigate into the project's root directory which contains the [Dockerfile](https://github.com/Mastercard/Fdx-Mock-Resource-Server/blob/main/Dockerfile) & build the Docker image using the Docker build command. 
    1. "docker build -t fdx-mock-resource-server ."
3. Verify that the Docker image was successfully created. You should see <image-name> listed in the output.
4. Since both servers will be running on Docker containers, their hosts will be localhost.
   Each Docker container runs in its own isolated network namespace. The localhost within docker1 refers to docker1 itself, not to docker2. They will not be able to interact with each other.
5. To establish communication between Docker containers (docker1 and docker2) using Docker's port mapping (publishing ports).
   Create a user-defined bridge network, make sure both containers are connected to the same network, and that they can resolve each other's container names.
6. Commands to create a custom network and run the containers are :
    1. `docker network create my-network`
    2. `docker run -d --network=my-network -p 8080:8080 --name fdx.mock.auth.server fdx-mock-auth-server`
    3. `docker run -d --network=my-network -p 9090:9090 --name fdx.mock.resource.server fdx-mock-resource-server`

## License
Copyright (c) 2024-2026 Mastercard

Licensed under the [Apache License, Version 2.0](LICENSE.md). You may not use this project except in compliance with the License. Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.

See [NOTICE.md](NOTICE.md) for attribution details.

## Contact Information
For any queries, please post a comment on GitHub. We will look into it and get back to you.
