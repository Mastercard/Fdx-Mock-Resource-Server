package com.mastercard.fdx.mock.enums;

/** FDX v6.5 {@code TelephoneNumberPurpose}. */
public enum TelephoneNumberPurpose {
	BOTH,
	BUSINESS,
	/**
	 * Deprecated in FDX v6.3; use a purpose plus {@link TelephoneNetwork#CELLULAR} instead. Kept only so legacy
	 * input still deserializes; the seed data and responses no longer use it.
	 */
	@Deprecated
	CELL,
	FAX,
	HOME,
	PERSONAL
}
