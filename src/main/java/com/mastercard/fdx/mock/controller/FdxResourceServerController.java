package com.mastercard.fdx.mock.controller;

import com.mastercard.fdx.mock.exception.ApiException;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.entity.AccountDescriptor;
import com.mastercard.fdx.mock.dto.AccountPaymentNetworkList;
import com.mastercard.fdx.mock.dto.Accounts;
import com.mastercard.fdx.mock.dto.PaymentNetworkLifecycleEvents;
import com.mastercard.fdx.mock.dto.StatementsResponse;
import com.mastercard.fdx.mock.service.FdxResourceService;
import com.mastercard.fdx.mock.transaction.dto.Transactions;
import com.mastercard.fdx.mock.utilities.FdxDates;
import com.mastercard.fdx.mock.dto.Customer;
import com.mastercard.fdx.mock.dto.Customers;
import com.mastercard.fdx.mock.service.FdxCustomerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/fdx/v6")
public class FdxResourceServerController {

    @Autowired
    FdxResourceService fdxResourceService;

    @Autowired
    FdxCustomerService fdxCustomerService;

    @GetMapping("/customers")
    public ResponseEntity<Customers> getCustomers(@RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String pageKey,
            @RequestParam(required = false) String offset,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(fdxCustomerService.getCustomers(authorization, pageKey, offset, limit));
    }

    @GetMapping("/customers/current")
    public ResponseEntity<Customer> getCurrentCustomer(@RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(fdxCustomerService.getCurrentCustomer(authorization));
    }

    @GetMapping("/customers/{customerId}")
    public ResponseEntity<Customer> getCustomer(@RequestHeader("Authorization") String authorization,
            @PathVariable String customerId) {
        return ResponseEntity.ok(fdxCustomerService.getCustomer(authorization, customerId));
    }

    @GetMapping("/accounts")
    public Accounts getAccountsList(@RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) List<String> accountIds,
            @RequestParam(required = false) String resultType,
            @RequestParam(required = false) String pageKey,
            @RequestParam(required = false) String offset,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) List<String> startTime,
            @RequestParam(required = false) List<String> endTime) {
        FdxDates.validateAccountDates(startDate, endDate, startTime, endTime);
        return fdxResourceService.getAccountsList(authorization, accountIds, resultType, pageKey, offset, limit);
    }

    @GetMapping("/accounts/{accountId}")
    public ResponseEntity<AccountDescriptor> getAccountsDetails(@RequestHeader("Authorization") String authorization,
            @PathVariable String accountId) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        return fdxResourceService.getAccountsDetails(accountId);
    }

    @GetMapping("/accounts/{accountId}/contact")
    public ResponseEntity<AccountContact> getContactsDetails(@RequestHeader("Authorization") String authorization,
            @PathVariable String accountId) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        return ResponseEntity.ok(fdxResourceService.getContactsDetails(accountId));
    }

    @GetMapping("/accounts/{accountId}/transactions")
    public ResponseEntity<Transactions> getTransactions(@RequestHeader("Authorization") String authorization,
            @PathVariable String accountId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String pageKey,
            @RequestParam(required = false) String offset,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        String[] dates = FdxDates.resolve(startDate, endDate, startTime, endTime);
        return ResponseEntity.ok(fdxResourceService.getTransactions(accountId, dates[0], dates[1],
                pageKey, offset, limit));
    }

    @GetMapping("/accounts/{accountId}/payment-networks")
    public ResponseEntity<AccountPaymentNetworkList> getPaymentNetworksDetails(
            @RequestHeader("Authorization") String authorization, @PathVariable String accountId,
            @RequestParam(required = false) String pageKey,
            @RequestParam(required = false) String offset,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String bankIdType,
            @RequestParam(required = false) List<String> paymentNetworkTypes,
            @RequestParam(required = false) List<String> identifierTypes) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        return ResponseEntity.ok(fdxResourceService.getPaymentNetworksDetails(accountId, pageKey, offset,
                limit, bankIdType, paymentNetworkTypes, identifierTypes));
    }

    @GetMapping("/accounts/{accountId}/payment-networks/{paymentNetworkId}")
    public ResponseEntity<AccountPaymentNetworkList> getPaymentNetwork(
            @RequestHeader("Authorization") String authorization, @PathVariable String accountId,
            @PathVariable String paymentNetworkId) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        return ResponseEntity.ok(fdxResourceService.getPaymentNetwork(accountId, paymentNetworkId));
    }

    @PutMapping("/accounts/{accountId}/payment-networks/{paymentNetworkId}/revocation")
    public ResponseEntity<Void> revokePaymentNetwork(
            @RequestHeader("Authorization") String authorization, @PathVariable String accountId,
            @PathVariable String paymentNetworkId, @RequestBody(required = false) String body) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        fdxResourceService.revokePaymentNetwork(accountId, paymentNetworkId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/accounts/{accountId}/payment-networks/{paymentNetworkId}/revocation")
    public ResponseEntity<PaymentNetworkLifecycleEvents> getPaymentNetworkLifecycleEvents(
            @RequestHeader("Authorization") String authorization, @PathVariable String accountId,
            @PathVariable String paymentNetworkId) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        return ResponseEntity.ok(fdxResourceService.getPaymentNetworkLifecycleEvents(accountId, paymentNetworkId));
    }

    @GetMapping("/accounts/{accountId}/statements")
    public ResponseEntity<StatementsResponse> getStatements(@RequestHeader("Authorization") String authorization,
            @PathVariable String accountId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String pageKey,
            @RequestParam(required = false) String offset,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        String[] dates = FdxDates.resolve(startDate, endDate, startTime, endTime);
        return fdxResourceService.getStatements(accountId, dates[0], dates[1], pageKey, offset, limit);
    }

    @GetMapping("/accounts/{accountId}/statements/{statementId}")
    public ResponseEntity<Object> getStatementsByStatementId(@RequestHeader("Authorization") String authorization,
            @PathVariable String accountId, @PathVariable String statementId,
            @RequestHeader(value = "Accept", required = false) String accept) throws ApiException {
        fdxResourceService.validateTokenWithRequestAccountId(authorization, accountId);
        if (accept != null) {
            List<MediaType> media;
            try {
                media = MediaType.parseMediaTypes(accept);
            } catch (IllegalArgumentException ex) {
                throw new InvalidFdxQueryException("400", "Invalid Accept header");
            }
            // A more specific exclusion takes precedence over a wildcard.
            int specificity = -1;
            double quality = 0;
            for (MediaType type : media) {
                if (type.isCompatibleWith(MediaType.APPLICATION_PDF)) {
                    int rank = type.isWildcardType() ? 0 : type.isWildcardSubtype() ? 1 : 2;
                    if (rank > specificity) {
                        specificity = rank;
                        quality = type.getQualityValue();
                    } else if (rank == specificity) {
                        quality = Math.max(quality, type.getQualityValue());
                    }
                }
            }
            if (quality == 0) {
                throw new FdxResourceException(HttpStatus.NOT_ACCEPTABLE, "1203",
                        "Content Type not Supported; only application/pdf is available for this statement");
            }
        }
        return fdxResourceService.getStatementsByStatementId(accountId, statementId);
    }
}
