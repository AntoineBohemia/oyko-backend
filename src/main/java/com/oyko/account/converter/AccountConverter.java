package com.oyko.account.converter;

import com.oyko.account.data.model.AccountModel;
import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.entity.AccountType;
import org.springframework.stereotype.Component;

@Component
public class AccountConverter {

    public Account toDomain(AccountModel model) {
        return new Account(
            model.getId(),
            model.getUserId(),
            model.getName(),
            model.getBankName(),
            AccountType.valueOf(model.getAccountType()),
            model.getIban(),
            model.getBalanceCents(),
            model.isManual(),
            model.isActive(),
            model.getCreatedAt()
        );
    }
}
