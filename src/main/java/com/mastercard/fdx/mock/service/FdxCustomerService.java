package com.mastercard.fdx.mock.service;

import com.mastercard.fdx.mock.dto.Customer;
import com.mastercard.fdx.mock.dto.Customers;
import com.mastercard.fdx.mock.dto.HateoasLink;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.entity.AccountHolders;
import com.mastercard.fdx.mock.entity.FdxUser;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import com.mastercard.fdx.mock.repository.ContactRepository;
import com.mastercard.fdx.mock.repository.FdxUserRepository;
import com.mastercard.fdx.mock.utilities.FdxPagination;
import com.mastercard.fdx.mock.utilities.JwtDecoderUtils;
import org.json.JSONArray;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * FDX v6.5 Customer API. Customers are the account holders of the accounts bound to the access token, grouped by
 * {@code customerId}; accounts outside the token's consent are never used, so neither are their holders.
 */
@Service
public class FdxCustomerService {

	private static final String ACCOUNTS_PATH = "/fdx/v6/accounts/";

	private final ContactRepository contactRepository;
	private final FdxUserRepository fdxUserRepository;

	public FdxCustomerService(ContactRepository contactRepository, FdxUserRepository fdxUserRepository) {
		this.contactRepository = contactRepository;
		this.fdxUserRepository = fdxUserRepository;
	}

	public Customers getCustomers(String authorization, String pageKey, String offset, Integer limit) {
		FdxPagination pagination = FdxPagination.from(pageKey, offset, limit);
		List<Customer> all = new ArrayList<>(consentedCustomers(authorization).values());
		FdxPagination.Result<Customer> page = pagination.apply(all, "/fdx/v6/customers", Map.of());
		Customers customers = new Customers();
		customers.setPage(page.page());
		customers.setLinks(page.links());
		customers.setCustomers(page.items());
		return customers;
	}

	public Customer getCustomer(String authorization, String customerId) {
		Customer customer = consentedCustomers(authorization).get(customerId);
		if (customer == null) {
			throw customerNotFound();
		}
		return customer;
	}

	public Customer getCurrentCustomer(String authorization) {
		String userId = JwtDecoderUtils.getSubjectFromToken(authorization);
		FdxUser user = userId == null ? null : fdxUserRepository.findByUserId(userId);
		if (user == null || user.getCustomerId() == null) {
			throw customerNotFound();
		}
		return getCustomer(authorization, user.getCustomerId());
	}

	private Map<String, Customer> consentedCustomers(String authorization) {
		TreeSet<String> accountIds = new TreeSet<>();
		JSONArray claim = JwtDecoderUtils.getAccountIdsFromToken(authorization);
		if (claim != null) {
			for (int i = 0; i < claim.length(); i++) {
				accountIds.add(claim.get(i).toString());
			}
		}
		Map<String, Customer> customers = new LinkedHashMap<>();
		for (String accountId : accountIds) {
			AccountContact contact = contactRepository.findByAccountId(accountId);
			if (contact == null || contact.getHolders() == null) {
				continue;
			}
			for (AccountHolders holder : contact.getHolders()) {
				if (holder.getCustomerId() == null) {
					continue;
				}
				Customer customer = customers.computeIfAbsent(holder.getCustomerId(), id -> {
					Customer created = new Customer();
					created.setCustomerId(id);
					return created;
				});
				merge(customer, holder);
				customer.getAccounts().add(new Customer.AccountRelationship(accountId,
						List.of(new HateoasLink(ACCOUNTS_PATH + accountId, "GET", "account", null)),
						holder.getRelationship()));
			}
		}
		List<Customer> sorted = new ArrayList<>(customers.values());
		sorted.sort(Comparator.comparing(Customer::getCustomerId));
		Map<String, Customer> ordered = new LinkedHashMap<>();
		sorted.forEach(customer -> ordered.put(customer.getCustomerId(), customer));
		return ordered;
	}

	/** A customer may appear on several accounts; the first non-empty value of each field wins. */
	private static void merge(Customer customer, AccountHolders holder) {
		fill(customer::getType, customer::setType, holder.getType());
		fill(customer::getName, customer::setName, holder.getCustomerName());
		fill(customer::getBusinessCustomer, customer::setBusinessCustomer, holder.getBusinessCustomer());
		fill(customer::getCustomerStartDate, customer::setCustomerStartDate, holder.getCustomerStartDate());
		fill(customer::getLastActivityDate, customer::setLastActivityDate, holder.getLastActivityDate());
		fill(customer::getDateOfBirth, customer::setDateOfBirth, holder.getDateOfBirth());
		fill(customer::getTaxId, customer::setTaxId, holder.getTaxId());
		fill(customer::getTaxIdCountry, customer::setTaxIdCountry, holder.getTaxIdCountry());
		fill(customer::getGovernmentId, customer::setGovernmentId, holder.getGovernmentId());
		fill(customer::getEmails, customer::setEmails, emptyToNull(holder.getEmails()));
		fill(customer::getAddresses, customer::setAddresses, emptyToNull(holder.getAddresses()));
		fill(customer::getTelephones, customer::setTelephones, emptyToNull(holder.getTelephones()));
	}

	private static <T> void fill(Supplier<T> current, Consumer<T> setter, T value) {
		if (current.get() == null && value != null) {
			setter.accept(value);
		}
	}

	private static <T> List<T> emptyToNull(List<T> values) {
		return values == null || values.isEmpty() ? null : values;
	}

	private static FdxResourceException customerNotFound() {
		return new FdxResourceException(HttpStatus.NOT_FOUND, "601", "Customer not found");
	}
}
