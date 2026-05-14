package com.oyko.recurring.converter;

import com.oyko.recurring.data.model.RecurringChargeModel;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.entity.RecurringCharge;
import org.springframework.stereotype.Component;

@Component
public class RecurringChargeConverter {

    public RecurringCharge toDomain(RecurringChargeModel model) {
        return new RecurringCharge(
            model.getId(),
            model.getUserId(),
            model.getName(),
            model.getDescription(),
            model.getAmountCents(),
            Frequency.valueOf(model.getFrequency()),
            model.getDayOfMonth(),
            model.getMonthOfYear(),
            model.getCategoryId(),
            model.getAccountId(),
            model.isActive(),
            model.getStartDate(),
            model.getEndDate(),
            model.getNextOccurrenceDate(),
            model.getNotes(),
            model.getCreatedAt()
        );
    }
}
