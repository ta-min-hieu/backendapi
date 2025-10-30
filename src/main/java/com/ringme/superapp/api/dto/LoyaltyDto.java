package com.ringme.superapp.api.dto;

import lombok.Getter;
import lombok.Setter;

public class LoyaltyDto {
	@Getter
	@Setter
	public static class RedeemPoint {
		private Integer vtAccId;
		private String isdn;
		private Integer subId;
		private Integer custId;
		private String idNo;
		private String transferType;
		private Integer pointAmount;
		private String datatype;
		private Integer pointId;
		private String staffUser;
		private Integer isSendSms;
		private String userSystem = "ChangeBySuperapp";

		@Override
		public String toString() {
			StringBuffer buf = new StringBuffer();
			buf.append("isdn = ").append(isdn);
			buf.append(", pointAmount = ").append(pointAmount);
			buf.append(", transferType = ").append(transferType);
			buf.append(", pointId = ").append(pointId);
			buf.append(", datatype = ").append(datatype);
			buf.append(", staffUser = ").append(staffUser);
			return buf.toString();
		}

	}

	@Setter
	@Getter
	public static class ChangeProduct {
		private String phoneNumber;
		private String productCode;
		private String type;
		private String userSystem = "ChangeBySuperapp";

		@Override
		public String toString() {
			StringBuffer buf = new StringBuffer();
			buf.append("phoneNumber = ").append(phoneNumber);
			buf.append(", productCode = ").append(productCode);
			buf.append(", type = ").append(type);
			return buf.toString();
		}

	}
	@Setter
	@Getter
	public static class TopupBuyCard {
		private String phoneNumber;
		private String pinNo;

		@Override
		public String toString() {
			StringBuffer buf = new StringBuffer();
			buf.append("phoneNumber = ").append(phoneNumber);
			buf.append(", pinNo = ").append(pinNo);
			return buf.toString();
		}

	}
	@Setter
	@Getter
	public static class Phone {
		private String phoneNumber;

		@Override
		public String toString() {
			return phoneNumber;
		}

	}

	@Setter
	@Getter
    public static class BoughtVoucher {
		private String phoneNumber;
		private String voucherCode;
		private int quantity;

		@Override
		public String toString() {
			StringBuffer buf = new StringBuffer();
			buf.append("phoneNumber = ").append(phoneNumber);
			buf.append(", voucherCode = ").append(voucherCode);
			buf.append(", quantity = ").append(quantity);

			return buf.toString();
		}
    }
}
