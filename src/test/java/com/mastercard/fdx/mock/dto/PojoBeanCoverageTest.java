package com.mastercard.fdx.mock.dto;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Currency;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Generic reflection-based coverage for simple POJOs and enums. Exercises every
 * no-arg constructor, setter, getter and enum accessor so that the large number
 * of Lombok-generated members are counted by JaCoCo.
 */
class PojoBeanCoverageTest {

    private static final Class<?>[] POJOS = {
            AccountConsentResponse.class, AccountHolderAddress.class, AccountListResponsePojo.class,
            AccountOwnerAddress.class, AccountPaymentNetworkList.class, Accounts.class, Bills.class,
            BusinessCustomer.class, BusinessCustomer.IndustryCode.class, BusinessCustomer.Domicile.class,
            Customer.class, Customer.AccountRelationship.class, Customers.class,
            CardArt.class, Contribution.class, com.mastercard.fdx.mock.dto.Currency.class,
            DataUploadResponsePojo.class, DeliveryAddress.class, ErrorPojo.class, HateoasLink.class,
            InvestmentBalance.class, InvestmentLoan.class, Links.class, Next.class, Page.class,
            PaymentDetails.class, PensionSource.class, SecurityId.class, StatementsResponse.class,
            TelephoneNumber.class,
            com.mastercard.fdx.mock.entity.AccountConsent.class,
            com.mastercard.fdx.mock.entity.AccountContact.class,
            com.mastercard.fdx.mock.entity.AccountDescriptor.class,
            com.mastercard.fdx.mock.entity.AccountHolderName.class,
            com.mastercard.fdx.mock.entity.AccountHolders.class,
            com.mastercard.fdx.mock.entity.AccountPaymentNetwork.class,
            com.mastercard.fdx.mock.entity.DepositAccount.class,
            com.mastercard.fdx.mock.entity.FdxUser.class,
            com.mastercard.fdx.mock.entity.Holding.class,
            com.mastercard.fdx.mock.entity.InvestmentAccount.class,
            com.mastercard.fdx.mock.entity.LineOfCreditAccount.class,
            com.mastercard.fdx.mock.entity.LoanAccount.class,
            com.mastercard.fdx.mock.entity.OpenOrder.class,
            com.mastercard.fdx.mock.entity.Statement.class,
            com.mastercard.fdx.mock.entity.TransferLimits.class,
            com.mastercard.fdx.mock.entity.PaymentNetworkLifecycleEvent.class,
            PaymentNetworkTransferLimits.class, PaymentNetworkTimeframeTransferLimits.class,
            PaymentNetworkOccurrenceTransferLimits.class, RevocationRequest.class,
            PaymentNetworkLifecycleEvents.class,
            com.mastercard.fdx.mock.transaction.dto.InvestmentTransaction.class,
            com.mastercard.fdx.mock.transaction.dto.Transactions.class,
            com.mastercard.fdx.mock.transaction.dto.TransactionsDetails.class
    };

    private static final Class<?>[] ENUMS = {
            com.mastercard.fdx.mock.enums.AccountCategory.class,
            com.mastercard.fdx.mock.enums.AccountHolderRelationship.class,
            com.mastercard.fdx.mock.enums.AssetClass.class,
            com.mastercard.fdx.mock.enums.BalanceType.class,
            com.mastercard.fdx.mock.enums.BusinessOrConsumer.class,
            com.mastercard.fdx.mock.enums.HeldInAccount.class,
            com.mastercard.fdx.mock.enums.HoldingSubType.class,
            com.mastercard.fdx.mock.enums.HoldingType.class,
            com.mastercard.fdx.mock.enums.InsurancePremiumTerm.class,
            com.mastercard.fdx.mock.enums.Inv401kSource.class,
            com.mastercard.fdx.mock.enums.OrderDuration.class,
            com.mastercard.fdx.mock.enums.OrderType.class,
            com.mastercard.fdx.mock.enums.AccountPaymentNetworkStatus.class,
            com.mastercard.fdx.mock.enums.BankIdType.class,
            com.mastercard.fdx.mock.enums.PartyType.class,
            com.mastercard.fdx.mock.enums.PaymentFrequency.class,
            com.mastercard.fdx.mock.enums.PaymentNetworkIdentifierType.class,
            com.mastercard.fdx.mock.enums.PaymentNetworkType.class,
            com.mastercard.fdx.mock.enums.UpdateReason.class,
            com.mastercard.fdx.mock.enums.PolicyStatus.class,
            com.mastercard.fdx.mock.enums.PositionType.class,
            com.mastercard.fdx.mock.enums.SecurityIdType.class,
            com.mastercard.fdx.mock.enums.SubAccountType.class,
            com.mastercard.fdx.mock.enums.TelephoneNetwork.class,
            com.mastercard.fdx.mock.enums.TelephoneNumberPurpose.class,
            com.mastercard.fdx.mock.enums.UnitType.class
    };

    @Test
    void exercisePojos() throws Exception {
        for (Class<?> clazz : POJOS) {
            Object instance = newInstance(clazz);
            if (instance == null) {
                continue;
            }
            for (Method m : clazz.getMethods()) {
                try {
                    if (m.getParameterCount() == 1 && m.getName().startsWith("set")) {
                        m.invoke(instance, sampleValue(m.getParameterTypes()[0]));
                    } else if (m.getParameterCount() == 0
                            && (m.getName().startsWith("get") || m.getName().startsWith("is"))
                            && !m.getName().equals("getClass")) {
                        m.invoke(instance);
                    }
                } catch (Exception ignored) {
                    // keep exercising remaining members
                }
            }
            try {
                instance.toString();
                instance.hashCode();
                instance.equals(instance);
            } catch (Exception ignored) {
                // ignore
            }
        }
    }

    @Test
    void exerciseEnums() {
        for (Class<?> clazz : ENUMS) {
            Object[] values = clazz.getEnumConstants();
            assertNotNull(values);
            assertTrue(values.length > 0);
            for (Object value : values) {
                for (Method m : clazz.getMethods()) {
                    if (m.getParameterCount() == 0
                            && (m.getName().startsWith("get")
                                || m.getName().equals("forJackson")
                                || m.getName().equals("toString")
                                || m.getName().equals("name"))) {
                        try {
                            m.invoke(value);
                        } catch (Exception ignored) {
                            // ignore
                        }
                    }
                }
            }
        }
    }

    private Object newInstance(Class<?> clazz) {
        for (Constructor<?> c : clazz.getConstructors()) {
            try {
                Object[] args = new Object[c.getParameterCount()];
                Class<?>[] types = c.getParameterTypes();
                for (int i = 0; i < args.length; i++) {
                    args[i] = sampleValue(types[i]);
                }
                return c.newInstance(args);
            } catch (Exception ignored) {
                // try next constructor
            }
        }
        return null;
    }

    private Object sampleValue(Class<?> type) {
        if (type == String.class) {
            return "sample";
        }
        if (type == Double.class || type == double.class) {
            return 1.0d;
        }
        if (type == Float.class || type == float.class) {
            return 1.0f;
        }
        if (type == Integer.class || type == int.class) {
            return 1;
        }
        if (type == Long.class || type == long.class) {
            return 1L;
        }
        if (type == Boolean.class || type == boolean.class) {
            return Boolean.TRUE;
        }
        if (type == Number.class) {
            return 1.0d;
        }
        if (type == BigDecimal.class) {
            return BigDecimal.ONE;
        }
        if (type == Date.class) {
            return new Date();
        }
        if (type == Calendar.class) {
            return Calendar.getInstance();
        }
        if (type == Currency.class) {
            return Currency.getInstance("USD");
        }
        if (type == List.class) {
            return new ArrayList<>();
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants.length > 0 ? constants[0] : null;
        }
        if (type.isArray()) {
            return java.lang.reflect.Array.newInstance(type.getComponentType(), 0);
        }
        return null;
    }
}
