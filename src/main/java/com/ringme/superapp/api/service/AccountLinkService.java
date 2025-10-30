package com.ringme.superapp.api.service;

import com.ringme.superapp.api.dto.AccountLinkDto;
import com.ringme.superapp.api.dto.Response;

import java.util.List;

public interface AccountLinkService {
    List<AccountLinkDto> getAccountLinksByUsername();

    List<AccountLinkDto> getAccountLinksByLinkedUsername();

    Response changeAccountLinked(String linkedUsername);

    Response removeAccountLinkOfUsername(String linkedUsername);

    Response removeAccountLinkOfLinkedUsername(String username);

    Response getOtpToAddAccountLink(String linkedUsername);

    Response addAccountLink(String linkedUsername, String otp);
}
