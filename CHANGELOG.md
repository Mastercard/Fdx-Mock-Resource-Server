# Changelog

## [Unreleased]
- Added a seeded `fdxotpuser` demo profile (mapped to the existing shared accounts) to support the auth server's local OTP login demo.
- Corrected the README license statement: the project is licensed under the Apache License, Version 2.0 (previously stated "does not have any specific licensing"). Added a `NOTICE.md` with the project copyright, Apache-2.0 `<licenses>`/`<organization>` metadata to `pom.xml`, and replaced the OpenAPI (Swagger) license "Mastercard Product" with Apache 2.0. Scoped the JaCoCo runtime agent (EPL-2.0) to `test` so it is no longer packaged into the application jar or Docker image.

### Account contact (`GET /accounts/{accountId}/contact`) aligned to FDX v6.5
- Telephones now support `network` (CELLULAR, LANDLINE, PAGER, SATELLITE, VOIP) and `primary`; `type` is validated against `TelephoneNumberPurpose`. Seed data no longer uses the deprecated `CELL` type (now `PERSONAL` + `network: CELLULAR`).
- Addresses now support `primary`; address `type` is limited to the v6.5 values BUSINESS, DELIVERY, HOME, MAILING (removed non-spec MAIN, STATEMENT, PREVIOUS).
- Holders: `type` (BUSINESS/CONSUMER) and `relationship` are validated against the v6.5 enums; added optional `businessCustomer` and holder-level `emails`, `addresses` and `telephones`.
- Scope redaction extended to the new holder fields (contact fields need `fdx:customercontact:read`, `businessCustomer` needs `fdx:customerpersonal:read`, `businessCustomer.registeredId` needs `fdx:socialsecurity:read`).
- Empty telephone fields are no longer serialized as `null`.

### Payment networks aligned to FDX v6.5
- New endpoints: `GET /accounts/{accountId}/payment-networks/{paymentNetworkId}`, `PUT .../{paymentNetworkId}/revocation` (revokes the identifier across all its network types; 204 / 400 "401" / 404 "1107" / 409) and `GET .../{paymentNetworkId}/revocation` (lifecycle events).
- Fixed: `identifierTypes=IBAN` was rejected as invalid.
- Added `bankInstitutionId`, `bankTransitId` and incoming transfer limits (`transferLimits.in`); `bankIdType`, `status`, `identifierType` and `type` are validated against the v6.5 enums.
- Unset optional fields (`supportsRequestForPayment`, limit occurrences, etc.) are omitted instead of being returned as `false` / `0`.
- Omitted `bankIdType` now defaults to domestic bank IDs; 422 is only returned when `bankIdType`/`identifierTypes` are incompatible with the requested `paymentNetworkTypes`.
- Scope check now covers the payment-network sub-resources (previously only the list path required `fdx:paymentsupport:read`).
- Replaced the misspelled `TransfetDataIn`/`TransfetDataOut`/`TransferDetails` mappings with the spec-named transfer-limit models.
- Seed: tokenized US_ACH + US_RTP identifier (`10001-tok`) and a SWIFT_WIRE BIC/IBAN network (`10001-swift`) on account 10001; Postman requests for the new endpoints.

### Build and review follow-ups (MR !5 / !6)
- JaCoCo now uses the on-the-fly `prepare-agent` for tests instead of offline instrumentation, so `mvn spring-boot:run` works again and no JaCoCo runtime is needed by the application (the `org.jacoco.agent` dependency is removed).
- Contact checks treat the optional telephone `network` as optional; removed the unused `AccountHolderAddressType` enum.

### Customer API (FDX v6.5)
- New endpoints `GET /fdx/v6/customers`, `GET /fdx/v6/customers/current` and `GET /fdx/v6/customers/{customerId}` (404 code `601` "Customer not found"). Customers are the holders of the accounts bound to the access token, grouped by `customerId`, with `accounts[]` relationships and links; only consented accounts are used.
- Require `fdx:customercontact:read` or `fdx:customerpersonal:read`; customer fields are redacted with the same contact / personal / social-security rules as contact holders, and fail closed when scopes are unresolved.
- Login users carry a seeded, read-only `customerId` (not settable through `POST /user`) that backs `/customers/current`; seed contact holders updated so each user's customer holds all of that user's accounts.
- Postman requests and checks for the new endpoints.

## [1.1.0] - October 2026
### FDX v6.5 alignment
- Account-resource endpoints served under the `/fdx/v6` major-version base path, aligned to the FDX v6.5 response and query contracts.
- FDX-style pagination and UTC date filtering for accounts, transactions and statements.
- FAPI request validation with a mandatory UUID `x-fapi-interaction-id` (echoed in responses) and FDX `Error` objects (`code` / `message` / `debugMessage`).
- Per-account consent-scope authorization, so a scope granted for one account does not authorize the same data on another account.
- Scope-based field redaction now fails closed: when the authorized scopes cannot be resolved for an `/fdx/v6` response, scope-gated fields (customer contact, social-security, investment holdings) are withheld rather than returned.
- Per-account field redaction on the accounts list, so each listed account's fields are filtered by that account's own consented scopes instead of a single union across all consented accounts.

## [1.0.0] - July 2024
- Launched the FDX Mock Resource Server API with the latest Financial Data Exchange (FDX) 6.0 standard.
