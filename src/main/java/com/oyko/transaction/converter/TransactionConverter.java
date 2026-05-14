package com.oyko.transaction.converter;

import com.oyko.transaction.data.model.TransactionModel;
import com.oyko.transaction.domain.entity.Transaction;
import com.oyko.transaction.domain.entity.TransactionType;
import org.springframework.stereotype.Component;

@Component
public class TransactionConverter {

    public Transaction toDomain(TransactionModel model) {
        return new Transaction(
            model.getId(),
            model.getAccountId(),
            model.getExternalId(),
            model.getAmountCents(),
            model.getTransactionDate(),
            model.getValueDate(),
            model.getLabel(),
            model.getCounterpartyName(),
            model.getCategoryId(),
            TransactionType.valueOf(model.getTransactionType()),
            model.isPending(),
            model.isRecurring(),
            model.getNotes(),
            model.getCreatedAt()
        );
    }
}
