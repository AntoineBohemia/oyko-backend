package com.oyko.patrimony.converter;

import com.oyko.patrimony.data.model.LiabilityModel;
import com.oyko.patrimony.domain.entity.Liability;
import com.oyko.patrimony.domain.entity.LiabilityType;
import org.springframework.stereotype.Component;

@Component
public class LiabilityConverter {

    public Liability toDomain(LiabilityModel model) {
        return new Liability(
            model.getId(),
            model.getUserId(),
            model.getName(),
            LiabilityType.valueOf(model.getLiabilityType()),
            model.getLender(),
            model.getInitialAmountCents(),
            model.getCurrentAmountCents(),
            model.getInterestRateBasisPoints(),
            model.getMonthlyPaymentCents(),
            model.getStartDate(),
            model.getEndDate(),
            model.getDayOfMonth(),
            model.isActive(),
            model.getNotes(),
            model.getCreatedAt()
        );
    }
}
